package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.TerrainFeature.Kind;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class SimplePhysicsEngineTest {

    private static final double DELTA = 1e-6;
    private static final double TICK = 1.0 / 60;

    private final PhysicsEngine engine = new SimplePhysicsEngine();

    private static ObjectPreset preset(double bounciness, double friction) {
        return new ObjectPreset("Test ball", 0.5, 1, bounciness, friction, 0xffffff);
    }

    private static Scene sceneWith(Terrain terrain, Ball ball) {
        Scene scene = new Scene(terrain);
        scene.addBall(ball);
        return scene;
    }

    private static Terrain flat() {
        return new TerrainBuilder("Flat").gridSize(20, 20).build();
    }

    private void run(Scene scene, double seconds) {
        for (double time = 0; time < seconds; time += TICK) {
            engine.step(scene, TICK);
        }
    }

    /** A flat 38 m x 38 m street with one obstacle standing in the middle at (20, 20). */
    private static Terrain flatWith(Obstacle obstacle) {
        return new Terrain("Street", 2, new double[20][20], List.of(obstacle));
    }

    /** A 4 m x 4 m building, 6 m tall: walls at x = 18 and 22, y = 18 and 22. */
    private static Obstacle building() {
        return new Obstacle(Obstacle.Kind.BUILDING, 20, 20, 4, 4, 0, 6);
    }

    /** A tree 8 m tall with a 2 m canopy radius: the canopy centre and trunk top are at z = 6. */
    private static Obstacle tree() {
        return new Obstacle(Obstacle.Kind.TREE, 20, 20, 4, 4, 0, 8);
    }

    @Test
    void ballInTheAirFalls() {
        Ball ball = new Ball(new Vector3D(10, 10, 20), Vector3D.ZERO, preset(0, 0));
        engine.step(sceneWith(flat(), ball), 0.1);
        assertTrue(ball.getPosition().getZ() < 20);
        assertEquals(-0.981, ball.getVelocity().getZ(), 1e-3);
    }

    @Test
    void ballRestingOnFlatGroundStaysPut() {
        Ball ball = new Ball(new Vector3D(10, 10, 0.5), Vector3D.ZERO, preset(0.5, 0.4));
        run(sceneWith(flat(), ball), 2);
        assertEquals(10, ball.getPosition().getX(), DELTA);
        assertEquals(10, ball.getPosition().getY(), DELTA);
        assertEquals(0.5, ball.getPosition().getZ(), DELTA);
        assertTrue(ball.isOnGround(flat()));
    }

    @Test
    void ballRollsDownhill() {
        Terrain ramp = new TerrainBuilder("Ramp").gridSize(20, 20)
                .addFeature(new TerrainFeature(Kind.RAMP, 10, 10, 16, 8, "EAST"))
                .build();
        double startX = 20;
        Ball ball = new Ball(new Vector3D(startX, 20, ramp.heightAt(startX, 20) + 0.5),
                Vector3D.ZERO, preset(0, 0.1));
        run(sceneWith(ramp, ball), 1);
        assertTrue(ball.getPosition().getX() < startX, "ball should roll toward lower x");
        assertTrue(ball.getVelocity().getX() < 0);
    }

    @Test
    void ballSettlesAtBottomOfValley() {
        Terrain valley = new TerrainBuilder("Valley").gridSize(20, 20).ground(10)
                .addFeature(new TerrainFeature(Kind.VALLEY, 10, 10, 8, 6, null))
                .build();
        Ball ball = new Ball(new Vector3D(26, 20, 20), Vector3D.ZERO, preset(0.3, 0.8));
        run(sceneWith(valley, ball), 60);
        assertEquals(20, ball.getPosition().getX(), 1.0);
        assertEquals(20, ball.getPosition().getY(), 1.0);
        assertTrue(ball.getVelocity().length() < 0.1, "ball should have nearly stopped");
    }

    @Test
    void ballNeverEndsUpUnderTheGround() {
        Terrain hills = new TerrainBuilder("Hills").gridSize(20, 20)
                .addFeature(new TerrainFeature(Kind.HILL, 6, 6, 6, 10, null))
                .addFeature(new TerrainFeature(Kind.VALLEY, 13, 12, 5, 6, null))
                .build();
        Ball ball = new Ball(new Vector3D(12, 12, 30), new Vector3D(4, 3, -5), preset(0.7, 0.2));
        Scene scene = sceneWith(hills, ball);
        for (int tick = 0; tick < 600; tick++) {
            engine.step(scene, TICK);
            Vector3D p = ball.getPosition();
            assertTrue(p.getZ() - 0.5 >= hills.heightAt(p.getX(), p.getY()) - DELTA);
        }
    }

    @Test
    void bouncyBallBouncesWhenItLands() {
        Ball ball = new Ball(new Vector3D(10, 10, 5), Vector3D.ZERO, preset(0.8, 0));
        Scene scene = sceneWith(flat(), ball);
        boolean wentUp = false;
        for (int tick = 0; tick < 120 && !wentUp; tick++) {
            engine.step(scene, TICK);
            wentUp = ball.getVelocity().getZ() > 0;
        }
        assertTrue(wentUp);
    }

    @Test
    void deadBallDoesNotBounce() {
        Ball ball = new Ball(new Vector3D(10, 10, 5), Vector3D.ZERO, preset(0, 0));
        Scene scene = sceneWith(flat(), ball);
        for (int tick = 0; tick < 120; tick++) {
            engine.step(scene, TICK);
            assertTrue(ball.getVelocity().getZ() <= 0);
        }
        assertEquals(0.5, ball.getPosition().getZ(), DELTA);
    }

    @Test
    void ballStopsAtTheEdge() {
        Terrain terrain = flat();
        Ball ball = new Ball(new Vector3D(terrain.width() - 1, 10, 0.5), new Vector3D(10, 0, 0),
                preset(0, 0));
        run(sceneWith(terrain, ball), 1);
        assertEquals(terrain.width(), ball.getPosition().getX(), DELTA);
        assertEquals(0, ball.getVelocity().getX(), DELTA);
    }

    @Test
    void ballBouncesOffSteepGroundInsteadOfClimbingIt() {
        Terrain city = new TerrainBuilder("Cliff").gridSize(20, 20)
                .addFeature(new TerrainFeature(Kind.RAMP, 14, 10, 4, 25, "WEST"))
                .build();
        Ball ball = new Ball(new Vector3D(10, 20, 0.5), new Vector3D(6, 0, 0), preset(0.5, 0));
        run(sceneWith(city, ball), 2);
        assertTrue(ball.getPosition().getZ() < 1, "ball should stay on the street");
        assertTrue(ball.getVelocity().getX() < 0, "ball should be heading back");
    }

    @Test
    void doesNothingWithoutTerrainOrTime() {
        Ball ball = new Ball(new Vector3D(1, 2, 3), Vector3D.ZERO, preset(0, 0));
        Scene empty = new Scene();
        empty.addBall(ball);
        engine.step(empty, 1);
        engine.step(sceneWith(flat(), ball), 0);
        assertEquals(3, ball.getPosition().getZ(), DELTA);
    }

    @Test
    void ballBouncesOffBuildingWall() {
        Terrain street = flatWith(building());
        Ball ball = new Ball(new Vector3D(14, 20, 0.5), new Vector3D(6, 0, 0), preset(0.5, 0));
        Scene scene = sceneWith(street, ball);
        for (int tick = 0; tick < 120; tick++) {
            engine.step(scene, TICK);
            assertTrue(ball.getPosition().getX() <= 17.5 + DELTA, "ball never enters the wall");
        }
        assertTrue(ball.getVelocity().getX() < 0, "ball should be heading back");
        assertEquals(0.5, ball.getPosition().getZ(), 1e-3, "ball stays on the street");
    }

    @Test
    void deadBallStopsAtTheWall() {
        Ball ball = new Ball(new Vector3D(14, 20, 0.5), new Vector3D(6, 0, 0), preset(0, 0));
        run(sceneWith(flatWith(building()), ball), 2);
        assertEquals(17.5, ball.getPosition().getX(), 1e-3);
        assertEquals(0, ball.getVelocity().getX(), 1e-3);
    }

    @Test
    void ballLandsAndRestsOnRoof() {
        Terrain street = flatWith(building());
        Ball ball = new Ball(new Vector3D(20, 20, 10), Vector3D.ZERO, preset(0, 0.4));
        run(sceneWith(street, ball), 2);
        assertEquals(6.5, ball.getPosition().getZ(), 1e-3);
        assertEquals(20, ball.getPosition().getX(), 1e-3);
        assertTrue(ball.isOnGround(street), "a roof counts as ground");
    }

    @Test
    void ballRollsOffTheRoofEdgeOntoTheStreet() {
        Ball ball = new Ball(new Vector3D(20, 20, 6.5), new Vector3D(3, 0, 0), preset(0, 0));
        Scene scene = sceneWith(flatWith(building()), ball);
        run(scene, 0.5);
        assertEquals(6.5, ball.getPosition().getZ(), 1e-3, "ball rolls along the roof first");
        run(scene, 2.5);
        assertTrue(ball.getPosition().getX() > 22.5, "ball left the roof");
        assertEquals(0.5, ball.getPosition().getZ(), 1e-3, "ball landed on the street");
    }

    @Test
    void ballBouncesOffTreeTrunk() {
        Ball ball = new Ball(new Vector3D(14, 20, 0.5), new Vector3D(6, 0, 0), preset(0.5, 0));
        Scene scene = sceneWith(flatWith(tree()), ball);
        for (int tick = 0; tick < 120; tick++) {
            engine.step(scene, TICK);
            assertTrue(ball.getPosition().getX() <= 20 - Obstacle.TRUNK_RADIUS - 0.5 + DELTA,
                    "ball never enters the trunk");
        }
        assertTrue(ball.getVelocity().getX() < 0, "ball should be heading back");
    }

    @Test
    void ballBouncesOffTreeCanopy() {
        Ball ball = new Ball(new Vector3D(20, 20, 15), Vector3D.ZERO, preset(0.8, 0));
        Scene scene = sceneWith(flatWith(tree()), ball);
        boolean bouncedAboveTheTree = false;
        for (int tick = 0; tick < 120 && !bouncedAboveTheTree; tick++) {
            engine.step(scene, TICK);
            bouncedAboveTheTree = ball.getVelocity().getZ() > 0 && ball.getPosition().getZ() > 8;
        }
        assertTrue(bouncedAboveTheTree);
    }

    @Test
    void ballsNeverEndUpInsideBuildings() {
        Terrain town = SampleTerrains.town();
        Scene scene = new Scene(town);
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            scene.addBall(new Ball(new Vector3D(74, 34, 25),
                    new Vector3D(14 * Math.cos(angle), 14 * Math.sin(angle), -3),
                    preset(0.6, 0.2)));
        }
        for (int tick = 0; tick < 600; tick++) {
            engine.step(scene, TICK);
            for (Ball ball : scene.getBalls()) {
                Vector3D p = ball.getPosition();
                for (Obstacle o : town.getObstacles()) {
                    if (o.getKind() == Obstacle.Kind.BUILDING) {
                        boolean inside = Math.abs(p.getX() - o.getX()) < o.getWidth() / 2
                                && Math.abs(p.getY() - o.getY()) < o.getDepth() / 2
                                && p.getZ() > o.getBase() && p.getZ() < o.top();
                        assertFalse(inside, "ball centre inside " + o + " at tick " + tick);
                    }
                }
            }
        }
    }

    // ---- ball-to-ball collisions ----

    /** A ball of radius 0.5 m with no ground friction, so only the collision decides its speed. */
    private static ObjectPreset body(double mass, double bounciness) {
        return new ObjectPreset("Body", 0.5, mass, bounciness, 0, 0xffffff);
    }

    private static Ball ballAt(double x, double y, double z, double vx, ObjectPreset preset) {
        return new Ball(new Vector3D(x, y, z), new Vector3D(vx, 0, 0), preset);
    }

    /** A scene with no gravity, so balls high above the ground only ever meet each other. */
    private static Scene weightless(Ball... balls) {
        Scene scene = new Scene(flat());
        scene.setGravity(0);
        for (Ball ball : balls) {
            scene.addBall(ball);
        }
        return scene;
    }

    private static double gap(Ball a, Ball b) {
        return b.getPosition().subtract(a.getPosition()).length()
                - a.getPreset().getRadius() - b.getPreset().getRadius();
    }

    private static double worstOverlap(Scene scene) {
        double worst = 0;
        List<Ball> balls = scene.getBalls();
        for (int i = 0; i < balls.size(); i++) {
            for (int j = i + 1; j < balls.size(); j++) {
                worst = Math.max(worst, -gap(balls.get(i), balls.get(j)));
            }
        }
        return worst;
    }

    @Test
    void equalElasticBallsHeadOnSwapVelocities() {
        Ball a = ballAt(10, 10, 20, 4, body(1, 1));
        Ball b = ballAt(12, 10, 20, -4, body(1, 1));
        run(weightless(a, b), 0.5);
        assertEquals(-4, a.getVelocity().getX(), 1e-9);
        assertEquals(4, b.getVelocity().getX(), 1e-9);
    }

    @Test
    void momentumIsKeptAndBouncinessSetsTheSeparationSpeed() {
        Ball heavy = ballAt(10, 10, 20, 3, body(4, 0.5));
        Ball light = ballAt(12, 10, 20, -1, body(1, 0.5));
        run(weightless(heavy, light), 1);
        double momentum = 4 * heavy.getVelocity().getX() + 1 * light.getVelocity().getX();
        assertEquals(4 * 3 + 1 * -1, momentum, 1e-9);
        double separation = light.getVelocity().getX() - heavy.getVelocity().getX();
        assertEquals(0.5 * 4, separation, 1e-9,
                "they leave at bounciness times the speed they met at");
    }

    @Test
    void pairBouncesByTheBlendOfBothMaterials() {
        Ball lively = ballAt(10, 10, 20, 4, body(1, 1.0));
        Ball dead = ballAt(12, 10, 20, -4, body(1, 0.25));
        run(weightless(lively, dead), 0.5);
        assertEquals(Math.sqrt(1.0 * 0.25) * 8,
                dead.getVelocity().getX() - lively.getVelocity().getX(), 1e-9);
    }

    @Test
    void eachMaterialBouncesLikeItselfAgainstItself() {
        for (double e : new double[] {0.28, 0.55, 0.85}) {
            Ball a = ballAt(10, 10, 20, 4, body(1, e));
            Ball b = ballAt(12, 10, 20, -4, body(1, e));
            run(weightless(a, b), 0.5);
            assertEquals(e * 8, b.getVelocity().getX() - a.getVelocity().getX(), 1e-9);
        }
    }

    @Test
    void marbleOffBowlingBallBouncesBetweenTheTwoMaterials() {
        ObjectPreset marble = new ObjectPreset("Marble", 0.25, 0.125, 0.85, 0, 0);
        ObjectPreset bowling = new ObjectPreset("Bowling ball", 1.4, 6, 0.28, 0, 0);
        Ball small = ballAt(10, 10, 20, 10, marble);
        Ball big = ballAt(14, 10, 20, 0, bowling);
        run(weightless(small, big), 1);
        double separation = big.getVelocity().getX() - small.getVelocity().getX();
        assertEquals(Math.sqrt(0.85 * 0.28) * 10, separation, 1e-9);
        assertTrue(separation > 0.28 * 10 && separation < 0.85 * 10);
    }

    @Test
    void deadBallKillsTheBounceEvenAgainstVeryBouncyOne() {
        Ball dead = ballAt(10, 10, 20, 4, body(1, 0));
        Ball lively = ballAt(12, 10, 20, -4, body(1, 1));
        run(weightless(dead, lively), 0.5);
        assertEquals(0, lively.getVelocity().getX() - dead.getVelocity().getX(), 1e-9);
    }

    @Test
    void lightBallBouncesOffHeavyOneWhichBarelyMoves() {
        ObjectPreset marble = new ObjectPreset("Marble", 0.25, 0.125, 0.85, 0, 0);
        ObjectPreset bowling = new ObjectPreset("Bowling ball", 1.4, 6, 0.28, 0, 0);
        Ball small = ballAt(10, 10, 20, 10, marble);
        Ball big = ballAt(14, 10, 20, 0, bowling);
        run(weightless(small, big), 1);
        assertTrue(small.getVelocity().getX() < 0, "the marble comes back");
        assertTrue(big.getVelocity().getX() > 0 && big.getVelocity().getX() < 0.5,
                "the bowling ball barely moves");
    }

    @Test
    void deadBallsDoNotBounceOffEachOther() {
        Ball a = ballAt(10, 10, 20, 4, body(1, 0));
        Ball b = ballAt(12, 10, 20, -4, body(1, 0));
        run(weightless(a, b), 0.5);
        assertEquals(0, a.getVelocity().getX(), 1e-9);
        assertEquals(0, b.getVelocity().getX(), 1e-9);
        assertTrue(gap(a, b) >= -DELTA, "they touch but do not overlap");
    }

    @Test
    void ballsMovingApartAreNotGivenAnImpulse() {
        Ball a = ballAt(10, 10, 20, -1, body(1, 1));
        Ball b = ballAt(10.9, 10, 20, 1, body(1, 1));
        engine.step(weightless(a, b), TICK);
        assertEquals(-1, a.getVelocity().getX(), DELTA);
        assertEquals(1, b.getVelocity().getX(), DELTA);
    }

    @Test
    void overlappingBallsArePushedApart() {
        Ball a = ballAt(10, 10, 20, 0, body(1, 0.5));
        Ball b = ballAt(10.5, 10, 20, 0, body(1, 0.5));
        engine.step(weightless(a, b), TICK);
        assertTrue(gap(a, b) >= -DELTA, "no longer overlapping");
    }

    @Test
    void ballsExactlyOnTopOfEachOtherArePushedApartWithoutNaN() {
        Ball a = ballAt(10, 10, 20, 0, body(1, 0.5));
        Ball b = ballAt(10, 10, 20, 0, body(1, 0.5));
        engine.step(weightless(a, b), TICK);
        assertTrue(Double.isFinite(a.getPosition().getZ())
                && Double.isFinite(b.getPosition().getZ()));
        assertTrue(gap(a, b) >= -DELTA, "no longer overlapping");
    }

    @Test
    void ballWithNoMassStillCollidesLikeOneKilogramBall() {
        Ball a = ballAt(10, 10, 20, 3, body(0, 0.5));
        Ball b = ballAt(11.5, 10, 20, -3, body(0, 0.5));
        run(weightless(a, b), 0.5);
        assertEquals(-1.5, a.getVelocity().getX(), 1e-9);
        assertEquals(1.5, b.getVelocity().getX(), 1e-9);
    }

    @Test
    void fastBallDoesNotPassThroughAnotherBall() {
        Ball fast = ballAt(10, 10, 20, 30, body(1, 0.5));
        Ball target = ballAt(14, 10, 20, 0, body(1, 0.5));
        Scene scene = weightless(fast, target);
        for (int tick = 0; tick < 30; tick++) {
            engine.step(scene, TICK);
            assertTrue(fast.getPosition().getX() < target.getPosition().getX(),
                    "passed through at tick " + tick);
        }
    }

    @Test
    void ballRestsOnTopOfAnotherBall() {
        Ball bottom = new Ball(new Vector3D(19, 19, 0.5), Vector3D.ZERO, preset(0.3, 0.4));
        Ball top = new Ball(new Vector3D(19, 19, 2), Vector3D.ZERO, preset(0.3, 0.4));
        Scene scene = new Scene(flat());
        scene.addBall(bottom);
        scene.addBall(top);
        run(scene, 10);
        assertEquals(0.5, bottom.getPosition().getZ(), 1e-3);
        assertEquals(1.5, top.getPosition().getZ(), 1e-2);
        assertTrue(top.getVelocity().length() < 0.05, "the stack is at rest");
    }

    @Test
    void pileOfBallsSettlesWithoutSinkingOrOverlapping() {
        Terrain terrain = flat();
        Scene scene = new Scene(terrain);
        Random random = new Random(7);
        for (int i = 0; i < 6; i++) {
            scene.addBall(new Ball(new Vector3D(19 + random.nextDouble() * 0.6,
                    19 + random.nextDouble() * 0.6, 2 + i * 1.2),
                    Vector3D.ZERO, preset(0.3, 0.4)));
        }
        for (int tick = 0; tick < 1800; tick++) {
            engine.step(scene, TICK);
            for (Ball ball : scene.getBalls()) {
                Vector3D p = ball.getPosition();
                assertTrue(p.getZ() - 0.5 >= terrain.heightAt(p.getX(), p.getY()) - DELTA,
                        "under the ground at tick " + tick);
            }
            assertTrue(worstOverlap(scene) < 0.05,
                    "balls overlap by " + worstOverlap(scene) + " at tick " + tick);
        }
        assertTrue(worstOverlap(scene) < 1e-3, "no overlap once settled");
        for (Ball ball : scene.getBalls()) {
            assertTrue(ball.getVelocity().length() < 0.05, "the pile is at rest");
        }
    }

    @Test
    void ballsOnOppositeSidesOfTheTerrainDoNotInteract() {
        Ball a = ballAt(5, 5, 20, 2, body(1, 1));
        Ball b = ballAt(30, 30, 20, -2, body(1, 1));
        run(weightless(a, b), 0.5);
        assertEquals(2, a.getVelocity().getX(), DELTA);
        assertEquals(-2, b.getVelocity().getX(), DELTA);
    }
}
