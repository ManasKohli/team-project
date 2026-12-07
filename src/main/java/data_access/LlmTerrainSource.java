package data_access;

import entity.TerrainFeature;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import use_case.generate_terrain.TerrainDescription;
import use_case.generate_terrain.TerrainSource;
import use_case.generate_terrain.TerrainUnavailableException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class LlmTerrainSource implements TerrainSource {
    static final String ENDPOINT = "https://openrouter.ai/api/v1/chat/completions";
    static final String DEFAULT_MODEL = "openrouter/free";
    private static final int ATTEMPTS = 2;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REPLY_TIMEOUT = Duration.ofSeconds(60);

    static final String SYSTEM_PROMPT = """
            You design terrain for a 3D ball-rolling simulator. Reply with only one JSON object, no other text:
            {"name": "<short name>", "ground": <metres, 0 to 50>, "features": [<feature>, ...]}
            Each feature is {"kind": ..., "x": ..., "y": ..., "size": ..., "height": ...} with:
            - kind: one of HILL, VALLEY, RAMP, BLOCK, TREE. No other kinds.
            - x, y: centre in grid cells, 0 to 47. size: radius or width in grid cells. height: metres, 0 to 50.
            - RAMP also needs "direction": NORTH, SOUTH, EAST or WEST (the side that is highest).
            - BLOCK is a solid building. It may add "width" and "depth" in grid cells for a non-square footprint.
            - TREE: size is the canopy diameter in grid cells and must be less than the height in metres.
            Rules:
            - At most 40 features. Keep every feature inside the 48 x 48 grid.
            - For a city or town, use flat ground and BLOCKs in a simple grid of streets. A normal building is
              size 4 to 6 with 2 to 4 cells of street between buildings. Only a famous tower may be size 1 or 2.
            - A city has tall buildings (20 to 50 high) packed close together. A town has fewer, short
              buildings (4 to 12 high) spread further apart, and may add TREEs.
            - When the prompt asks for several places (for example "a city with a town next to it"), first split
              the grid into separate regions, one per place, with open ground between them, then fill each region.
              Share the 40 features between the places.
            - For nature (hills, mountains, valleys), use HILL, VALLEY and RAMP. Parks and forests may add TREEs.
            - North is y = 0, south is y = 47, west is x = 0, east is x = 47.
            - If the user names a real place (a city, landmark or park), build a stylized, recognizable miniature
              of it, not a to-scale map. Place its best-known landmarks and landforms roughly where they sit
              relative to each other: a tall thin BLOCK for a famous tower, flat empty low ground for a lake or
              waterfront, a VALLEY for a ravine or river valley, TREEs for a big park.
            - Never use real-world heights. Scale everything down: the tallest landmark gets height 50 and
              everything else is shorter. Every height must still be 0 to 50 and the 40-feature limit still applies.
            Example for "Toronto" (about 12 features): flat empty ground along the south edge for Lake Ontario;
            a thin BLOCK of height 50 near the waterfront for the CN Tower; a cluster of BLOCKs 20 to 35 high just
            north of it for downtown; shorter BLOCKs further north; a VALLEY running north to south on the east
            side for the Don Valley.
            """;

    record Response(int status, String body) {
    }

    interface Transport {
        Response send(String apiKey, String jsonBody) throws IOException, InterruptedException;
    }

    private final String apiKey;
    private final String model;
    private final Transport transport;

    public LlmTerrainSource(String apiKey) {
        this(apiKey, DEFAULT_MODEL, new HttpTransport());
    }

    LlmTerrainSource(String apiKey, String model, Transport transport) {
        this.apiKey = apiKey;
        this.model = model;
        this.transport = transport;
    }

    public static LlmTerrainSource fromEnvironment() {
        String model = System.getenv("LLM_MODEL");
        return new LlmTerrainSource(System.getenv("LLM_API_KEY"),
                model == null || model.isBlank() ? DEFAULT_MODEL : model.trim(), new HttpTransport());
    }

    @Override
    public TerrainDescription describe(String prompt) throws TerrainUnavailableException {
        if (apiKey == null || apiKey.isBlank()) {
            throw new TerrainUnavailableException("set the LLM_API_KEY environment variable to your OpenRouter key");
        }
        String body = requestBody(prompt);
        TerrainUnavailableException lastProblem = null;
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            String reply = replyText(send(body));
            try {
                return parseDescription(reply);
            } catch (TerrainUnavailableException problem) {
                lastProblem = problem;
            }
        }
        throw new TerrainUnavailableException("the LLM did not return usable terrain (" + lastProblem.getMessage() + ")",
                lastProblem);
    }

    private String requestBody(String prompt) {
        JSONArray messages = new JSONArray()
                .put(new JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                .put(new JSONObject().put("role", "user").put("content", prompt));
        return new JSONObject().put("model", model).put("messages", messages).toString();
    }

    private Response send(String body) throws TerrainUnavailableException {
        Response response;
        try {
            response = transport.send(apiKey.trim(), body);
        } catch (HttpTimeoutException e) {
            throw new TerrainUnavailableException("the LLM took too long to answer", e);
        } catch (IOException e) {
            throw new TerrainUnavailableException("could not reach the LLM service", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TerrainUnavailableException("terrain generation was cancelled", e);
        }
        if (response.status() == 401 || response.status() == 403) {
            throw new TerrainUnavailableException("the LLM service rejected the API key (check LLM_API_KEY)");
        }
        if (response.status() == 429) {
            throw new TerrainUnavailableException("the free LLM is busy or rate limited, try again in a moment");
        }
        if (response.status() != 200) {
            throw new TerrainUnavailableException("the LLM service answered with HTTP " + response.status());
        }
        return response;
    }

    private static String replyText(Response response) {
        try {
            JSONArray choices = new JSONObject(response.body()).getJSONArray("choices");
            return choices.isEmpty() ? "" : choices.getJSONObject(0).getJSONObject("message").optString("content", "");
        } catch (JSONException e) {
            return "";
        }
    }

    static TerrainDescription parseDescription(String reply) throws TerrainUnavailableException {
        int start = reply.indexOf('{');
        int end = reply.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new TerrainUnavailableException("the reply had no JSON");
        }
        try {
            JSONObject terrain = new JSONObject(reply.substring(start, end + 1));
            JSONArray items = terrain.getJSONArray("features");
            List<TerrainFeature> features = new ArrayList<>();
            for (int i = 0; i < items.length(); i++) {
                features.add(feature(items.getJSONObject(i)));
            }
            return new TerrainDescription(terrain.optString("name", ""), terrain.optDouble("ground", 0), features);
        } catch (JSONException e) {
            throw new TerrainUnavailableException("the JSON was malformed: " + e.getMessage(), e);
        }
    }

    private static TerrainFeature feature(JSONObject item) throws TerrainUnavailableException {
        String kindName = item.getString("kind").trim().toUpperCase(Locale.ROOT);
        TerrainFeature.Kind kind;
        try {
            kind = TerrainFeature.Kind.valueOf(kindName);
        } catch (IllegalArgumentException e) {
            throw new TerrainUnavailableException("unknown feature kind " + kindName, e);
        }
        double size = item.getDouble("size");
        String direction = item.has("direction") && !item.isNull("direction")
                ? item.getString("direction").trim().toUpperCase(Locale.ROOT) : null;
        return new TerrainFeature(kind, item.getDouble("x"), item.getDouble("y"), size, item.getDouble("height"),
                direction, item.optDouble("width", size), item.optDouble("depth", size));
    }

    private static final class HttpTransport implements Transport {
        private final HttpClient client = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();

        @Override
        public Response send(String apiKey, String jsonBody) throws IOException, InterruptedException {
            HttpRequest request = HttpRequest.newBuilder(URI.create(ENDPOINT))
                    .timeout(REPLY_TIMEOUT)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body());
        }
    }
}
