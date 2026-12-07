package data_access;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.Strictness;
import entity.Ball;
import entity.ObjectPreset;
import entity.Obstacle;
import entity.Scene;
import entity.Terrain;
import entity.Vector3D;
import java.util.ArrayList;
import java.util.List;
import use_case.scene.SceneFileException;
import use_case.scene.SceneViewData.HeightGrid;

/** Maps version 1 scene files to and from domain objects. */
final class SceneFileJson {
    private static final int VERSION = 1;
    private static final Gson GSON =
            new GsonBuilder().setStrictness(Strictness.STRICT).setPrettyPrinting().create();

    private SceneFileJson() {}

    static String encode(Scene scene, HeightGrid grid) {
        JsonArray rows = new JsonArray(grid.getRows());
        for (int row = 0; row < grid.getRows(); row++) {
            JsonArray samples = new JsonArray(grid.getCols());
            for (int col = 0; col < grid.getCols(); col++) {
                samples.add(grid.getHeight(row, col));
            }
            rows.add(samples);
        }
        JsonArray obstacles = new JsonArray();
        for (Obstacle obstacle : scene.getTerrain().getObstacles()) {
            obstacles.add(encodeObstacle(obstacle));
        }
        JsonObject terrain = new JsonObject();
        terrain.addProperty("name", grid.getName());
        terrain.addProperty("cellSize", grid.getCellSize());
        terrain.add("heights", rows);
        terrain.add("obstacles", obstacles);

        JsonArray balls = new JsonArray();
        for (Ball ball : scene.getBalls()) {
            balls.add(encodeBall(ball));
        }
        JsonObject document = new JsonObject();
        document.addProperty("version", VERSION);
        document.add("terrain", terrain);
        document.add("balls", balls);
        document.addProperty("gravity", scene.getGravity());
        document.addProperty("simSpeed", scene.getSimSpeed());
        return GSON.toJson(document);
    }

    static Scene decode(String contents, FileSceneDataAccess.TerrainMapper mapper)
            throws SceneFileException {
        JsonObject document = GSON.fromJson(contents, JsonObject.class);
        if (document == null) {
            throw new JsonParseException("Expected a scene object");
        }
        if (readInt(document, "version") != VERSION) {
            throw new SceneFileException("This scene file version is not supported.");
        }
        JsonObject terrainData = member(document, "terrain").getAsJsonObject();
        JsonArray rows = member(terrainData, "heights").getAsJsonArray();
        double[][] heights = new double[rows.size()][];
        for (int row = 0; row < heights.length; row++) {
            JsonArray samples = rows.get(row).getAsJsonArray();
            heights[row] = new double[samples.size()];
            for (int col = 0; col < samples.size(); col++) {
                heights[row][col] = number(samples.get(col), "height").getAsDouble();
            }
        }
        HeightGrid grid = new HeightGrid(readString(terrainData, "name"),
                readDouble(terrainData, "cellSize"), heights);
        Terrain terrain = mapper.toTerrain(grid);
        if (terrainData.has("obstacles")) {
            List<Obstacle> obstacles = new ArrayList<>();
            for (JsonElement item : member(terrainData, "obstacles").getAsJsonArray()) {
                obstacles.add(decodeObstacle(item.getAsJsonObject()));
            }
            if (!obstacles.isEmpty()) {
                terrain = new Terrain(terrain.getName(), terrain.getCellSize(),
                        terrain.getHeights(), obstacles);
            }
        }
        Scene scene = new Scene(terrain);
        scene.setGravity(readDouble(document, "gravity"));
        scene.setSimSpeed(readDouble(document, "simSpeed"));
        for (JsonElement ball : member(document, "balls").getAsJsonArray()) {
            scene.addBall(decodeBall(ball.getAsJsonObject()));
        }
        return scene;
    }

    private static JsonObject encodeBall(Ball ball) {
        ObjectPreset preset = ball.getPreset();
        JsonObject presetData = new JsonObject();
        presetData.addProperty("name", preset.getName());
        presetData.addProperty("radius", preset.getRadius());
        presetData.addProperty("mass", preset.getMass());
        presetData.addProperty("bounciness", preset.getBounciness());
        presetData.addProperty("friction", preset.getFriction());
        presetData.addProperty("colour", preset.getColour());
        JsonObject data = new JsonObject();
        data.add("position", encodeVector(ball.getPosition()));
        data.add("velocity", encodeVector(ball.getVelocity()));
        data.add("preset", presetData);
        return data;
    }

    private static Ball decodeBall(JsonObject data) {
        JsonObject preset = member(data, "preset").getAsJsonObject();
        return new Ball(decodeVector(member(data, "position").getAsJsonObject()),
                decodeVector(member(data, "velocity").getAsJsonObject()),
                new ObjectPreset(readString(preset, "name"), readDouble(preset, "radius"),
                        readDouble(preset, "mass"), readDouble(preset, "bounciness"),
                        readDouble(preset, "friction"), readInt(preset, "colour")));
    }

    private static JsonObject encodeVector(Vector3D vector) {
        JsonObject data = new JsonObject();
        data.addProperty("x", vector.getX());
        data.addProperty("y", vector.getY());
        data.addProperty("z", vector.getZ());
        return data;
    }

    private static Vector3D decodeVector(JsonObject data) {
        return new Vector3D(readDouble(data, "x"), readDouble(data, "y"), readDouble(data, "z"));
    }

    private static JsonObject encodeObstacle(Obstacle obstacle) {
        JsonObject data = new JsonObject();
        data.addProperty("kind", obstacle.getKind().name());
        data.addProperty("x", obstacle.getX());
        data.addProperty("y", obstacle.getY());
        data.addProperty("width", obstacle.getWidth());
        data.addProperty("depth", obstacle.getDepth());
        data.addProperty("base", obstacle.getBase());
        data.addProperty("height", obstacle.getHeight());
        return data;
    }

    private static Obstacle decodeObstacle(JsonObject data) {
        return new Obstacle(Obstacle.Kind.valueOf(readString(data, "kind")),
                readDouble(data, "x"), readDouble(data, "y"), readDouble(data, "width"),
                readDouble(data, "depth"), readDouble(data, "base"), readDouble(data, "height"));
    }

    private static JsonElement member(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) {
            throw new JsonParseException("Missing " + key);
        }
        return value;
    }

    private static String readString(JsonObject object, String key) {
        JsonPrimitive value = member(object, key).getAsJsonPrimitive();
        if (!value.isString()) {
            throw new JsonParseException(key + " must be a string");
        }
        return value.getAsString();
    }

    private static double readDouble(JsonObject object, String key) {
        return number(member(object, key), key).getAsDouble();
    }

    private static int readInt(JsonObject object, String key) {
        return number(member(object, key), key).getAsBigDecimal().intValueExact();
    }

    private static JsonPrimitive number(JsonElement value, String key) {
        JsonPrimitive primitive = value.getAsJsonPrimitive();
        if (!primitive.isNumber() || !Double.isFinite(primitive.getAsDouble())) {
            throw new JsonParseException(key + " must be a finite number");
        }
        return primitive;
    }
}
