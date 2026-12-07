package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import entity.TerrainFeature;
import entity.TerrainFeature.Kind;
import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import use_case.generate_terrain.TerrainDescription;
import use_case.generate_terrain.TerrainUnavailableException;

class LlmTerrainSourceTest {
    private static final double DELTA = 1e-9;

    private static final String TOWN_JSON =
            """
            {
              "name": "Hilly town",
              "ground": 2,
              "features": [
                { "kind": "HILL",  "x": 12, "y": 30, "size": 8, "height": 20 },
                { "kind": "RAMP",  "x": 5,  "y": 5,  "size": 6, "height": 10, "direction": "EAST" },
                { "kind": "BLOCK", "x": 30, "y": 40, "size": 4, "height": 15, "width": 6, "depth": 3 },
                { "kind": "TREE",  "x": 20, "y": 40, "size": 2, "height": 8 }
              ]
            }\
            """;

    /** Replays canned replies and records what was sent. */
    private static final class FakeTransport implements LlmTerrainSource.Transport {
        private final Deque<Object> replies = new ArrayDeque<>();
        private final List<String> bodies = new ArrayList<>();
        private final List<String> keys = new ArrayList<>();

        FakeTransport reply(int status, String body) {
            replies.add(new LlmTerrainSource.Response(status, body));
            return this;
        }

        FakeTransport replyWithContent(String content) {
            var message = Map.of("role", "assistant", "content", content);
            return reply(200,
                    new Gson().toJson(Map.of("choices", List.of(Map.of("message", message)))));
        }

        FakeTransport fail(IOException error) {
            replies.add(error);
            return this;
        }

        @Override
        public LlmTerrainSource.Response send(String apiKey, String jsonBody) throws IOException {
            keys.add(apiKey);
            bodies.add(jsonBody);
            Object next = replies.remove();
            if (next instanceof IOException error) {
                throw error;
            }
            return (LlmTerrainSource.Response) next;
        }
    }

    private static LlmTerrainSource source(FakeTransport transport) {
        return new LlmTerrainSource("sk-or-test", "openrouter/free", transport);
    }

    @Test
    void sendsTheKeyModelRulesAndPrompt() throws Exception {
        FakeTransport transport = new FakeTransport().replyWithContent(TOWN_JSON);
        source(transport).describe("a small hilly town");

        assertEquals(List.of("sk-or-test"), transport.keys);
        JsonObject body = JsonParser.parseString(transport.bodies.get(0)).getAsJsonObject();
        assertEquals("openrouter/free", body.get("model").getAsString());
        JsonArray messages = body.getAsJsonArray("messages");
        assertEquals(2, messages.size());
        JsonObject system = messages.get(0).getAsJsonObject();
        JsonObject user = messages.get(1).getAsJsonObject();
        assertEquals("system", system.get("role").getAsString());
        assertTrue(system.get("content").getAsString().contains("TREE"),
                "system prompt lists the kinds");
        assertEquals("user", user.get("role").getAsString());
        assertEquals("a small hilly town", user.get("content").getAsString());
    }

    @Test
    void turnsTheReplyIntoTerrainDescription() throws Exception {
        TerrainDescription description =
                source(new FakeTransport().replyWithContent(TOWN_JSON)).describe("town");

        assertEquals("Hilly town", description.getName());
        assertEquals(2, description.getGround(), DELTA);
        List<TerrainFeature> features = description.getFeatures();
        assertEquals(4, features.size());

        TerrainFeature hill = features.get(0);
        assertEquals(Kind.HILL, hill.getKind());
        assertEquals(12, hill.getX(), DELTA);
        assertEquals(30, hill.getY(), DELTA);
        assertEquals(8, hill.getSize(), DELTA);
        assertEquals(20, hill.getHeight(), DELTA);
        assertNull(hill.getDirection());

        assertEquals("EAST", features.get(1).getDirection());

        TerrainFeature block = features.get(2);
        assertEquals(Kind.BLOCK, block.getKind());
        assertEquals(6, block.getWidth(), DELTA);
        assertEquals(3, block.getDepth(), DELTA);

        TerrainFeature tree = features.get(3);
        assertEquals(Kind.TREE, tree.getKind());
        assertEquals(2, tree.getWidth(), DELTA, "width defaults to size");
    }

    @Test
    void acceptsJsonWrappedInTextOrCodeFences() throws Exception {
        String wrapped = "Here is your terrain:\n```json\n" + TOWN_JSON + "\n```\nEnjoy!";
        assertEquals(4, source(new FakeTransport().replyWithContent(wrapped))
                .describe("town").getFeatures().size());
    }

    @Test
    void acceptsLowerCaseKindsAndDirections() throws Exception {
        String json =
                """
                {"name": "x", "ground": 0, "features": [
                  {"kind": "ramp", "x": 1, "y": 1, "size": 2, "height": 3, "direction": "north"}]}\
                """;
        TerrainFeature ramp = source(new FakeTransport().replyWithContent(json)).describe("x")
                .getFeatures().get(0);
        assertEquals(Kind.RAMP, ramp.getKind());
        assertEquals("NORTH", ramp.getDirection());
    }

    @Test
    void missingKeyFailsWithoutCallingTheService() {
        FakeTransport transport = new FakeTransport();
        for (String key : new String[] {null, "", "  "}) {
            TerrainUnavailableException error = assertThrows(TerrainUnavailableException.class,
                    () -> new LlmTerrainSource(key, "openrouter/free", transport)
                            .describe("hills"));
            assertTrue(error.getMessage().contains("LLM_API_KEY"), error.getMessage());
        }
        assertTrue(transport.bodies.isEmpty());
    }

    @Test
    void retriesOnceWhenTheReplyIsNotUsable() throws Exception {
        FakeTransport transport = new FakeTransport().replyWithContent("Sorry, I can't draw maps.")
                .replyWithContent(TOWN_JSON);
        assertEquals(4, source(transport).describe("town").getFeatures().size());
        assertEquals(2, transport.bodies.size());
    }

    @Test
    void givesUpAfterTwoUnusableReplies() {
        FakeTransport transport =
                new FakeTransport().replyWithContent("no json here").replyWithContent("{ broken");
        TerrainUnavailableException error = assertThrows(TerrainUnavailableException.class,
                () -> source(transport).describe("town"));
        assertTrue(error.getMessage().contains("usable"), error.getMessage());
        assertEquals(2, transport.bodies.size());
    }

    @Test
    void rejectsUnknownKindsAndMissingNumbers() {
        String unknownKind =
                """
                {"name": "x", "ground": 0, "features": [{"kind": "VOLCANO", "x": 1, "y": 1, "size": 2, "height": 3}]}\
                """;
        String missingHeight =
                """
                {"name": "x", "ground": 0, "features": [{"kind": "HILL", "x": 1, "y": 1, "size": 2}]}\
                """;
        String noFeatures =
                """
                {"name": "x", "ground": 0}\
                """;
        for (String reply : new String[] {unknownKind, missingHeight, noFeatures}) {
            FakeTransport transport =
                    new FakeTransport().replyWithContent(reply).replyWithContent(reply);
            assertThrows(TerrainUnavailableException.class,
                    () -> source(transport).describe("x"), reply);
        }
    }

    @Test
    void httpErrorsExplainWhatWentWrong() {
        assertTrue(failure(401).contains("key"), failure(401));
        assertTrue(failure(429).contains("busy"), failure(429));
        assertTrue(failure(500).contains("500"), failure(500));
    }

    @Test
    void httpErrorsAreNotRetried() {
        FakeTransport transport = new FakeTransport().reply(503, "{}");
        assertThrows(TerrainUnavailableException.class, () -> source(transport).describe("x"));
        assertEquals(1, transport.bodies.size());
    }

    @Test
    void replyWithNoChoicesFails() {
        FakeTransport transport =
                new FakeTransport().reply(200, "{\"choices\": []}").reply(200, "{\"choices\": []}");
        assertThrows(TerrainUnavailableException.class, () -> source(transport).describe("x"));
    }

    @Test
    void retriesMalformedOrIncompleteResponseEnvelopes() throws Exception {
        for (String body : List.of("{", "null", "{}", "{\"choices\":[null]}",
                "{\"choices\":[{\"message\":{}}]}")) {
            FakeTransport transport =
                    new FakeTransport().reply(200, body).replyWithContent(TOWN_JSON);
            assertEquals("Hilly town", source(transport).describe("town").getName(), body);
            assertEquals(2, transport.bodies.size());
        }
    }

    @Test
    void networkProblemsBecomeTerrainUnavailable() {
        TerrainUnavailableException timeout = assertThrows(TerrainUnavailableException.class,
                () -> source(new FakeTransport().fail(new HttpTimeoutException("slow")))
                        .describe("x"));
        assertTrue(timeout.getMessage().contains("too long"), timeout.getMessage());

        TerrainUnavailableException offline = assertThrows(TerrainUnavailableException.class,
                () -> source(new FakeTransport().fail(new IOException("no route"))).describe("x"));
        assertTrue(offline.getMessage().contains("reach"), offline.getMessage());
    }

    private static String failure(int status) {
        return assertThrows(TerrainUnavailableException.class,
                () -> source(new FakeTransport().reply(status, "{}")).describe("x")).getMessage();
    }
}
