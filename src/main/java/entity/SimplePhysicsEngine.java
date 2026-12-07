package entity;

import java.util.List;

/**
 * Good-enough sphere physics on a heightmap (plan section 9).
 *
 * <ul>
 *   <li>Gravity always pulls down.
 *   <li>When a ball would end up under the ground, it is put back on top and the part of its
 *       velocity going into the ground is removed, so it rolls along the slope. Hitting hard
 *       enough flips that part instead, scaled by the preset's bounciness.
 *   <li>Friction slowly drains speed while touching the ground, so balls settle in valleys.
 *   <li>Ground that rises too steeply is a wall: the ball bounces back instead of climbing it.
 *   <li>Buildings and trees are solid. A ball that overlaps one is pushed back out and bounces off
 *       it by the same rule as the ground. Roofs count as ground, so friction applies there too.
 *   <li>Balls stop at the edge of the terrain.
 *   <li>Balls bounce off each other. The push is shared by mass, so a marble barely moves a
 *       bowling ball, and the pair bounces by the geometric mean of the two presets' bounciness.
 *       There is no spin or ball-to-ball friction.
 * </ul>
 */
public final class SimplePhysicsEngine implements PhysicsEngine {

    /** Longest step simulated at once, in seconds. Bigger dt values are split up. */
    static final double MAX_STEP = 1.0 / 120;

    /** Below this speed a landing ball stops bouncing and starts rolling, in m/s. */
    static final double MIN_BOUNCE_SPEED = 0.5;

    /** Ground rising more steeply than this (metres per metre) counts as a wall. */
    static final double MAX_CLIMB_SLOPE = 3.0;

    /** How many times per step overlapping balls are pushed apart, so a pile or stack settles. */
    static final int BALL_PASSES = 3;

    private static final Vector3D UP = new Vector3D(0, 0, 1);

    @Override
    public void step(Scene scene, double dt) {
        Terrain terrain = scene.getTerrain();
        if (terrain == null || dt <= 0) {
            return;
        }
        int steps = (int) Math.ceil(dt / MAX_STEP);
        double stepTime = dt / steps;
        for (int i = 0; i < steps; i++) {
            for (Ball ball : scene.getBalls()) {
                stepBall(ball, terrain, scene.getGravity(), stepTime);
            }
            collideBalls(scene.getBalls(), terrain);
        }
    }

    private static void stepBall(Ball ball, Terrain terrain, double gravity, double dt) {
        ObjectPreset preset = ball.getPreset();
        Vector3D position = ball.getPosition();

        Vector3D velocity = ball.getVelocity().add(new Vector3D(0, 0, -gravity * dt));
        if (ball.isOnGround(terrain)) {
            velocity = velocity.scale(Math.exp(-preset.getFriction() * dt));
        }

        resolveSurfaces(ball, terrain, position, position.add(velocity.scale(dt)), velocity);
    }

    /**
     * Moves a ball to where it wanted to go, then keeps it inside the terrain, on top of the ground
     * and out of buildings and trees. from is where it was, so a jump into steep ground counts as a
     * wall. Passing the same point as from and next only pushes the ball back out of whatever it
     * overlaps.
     */
    private static void resolveSurfaces(Ball ball, Terrain terrain, Vector3D from, Vector3D target,
                                        Vector3D targetVelocity) {
        ObjectPreset preset = ball.getPreset();
        double radius = preset.getRadius();
        Vector3D position = from;
        Vector3D next = target;
        Vector3D velocity = targetVelocity;

        // Stop at the edge: clamp inside and drop the speed pointing outward.
        double x = clamp(next.getX(), 0, terrain.width());
        double y = clamp(next.getY(), 0, terrain.depth());
        velocity = new Vector3D(x == next.getX() ? velocity.getX() : 0,
                y == next.getY() ? velocity.getY() : 0, velocity.getZ());
        next = new Vector3D(x, y, next.getZ());

        double ground = terrain.heightAt(next.getX(), next.getY());
        if (next.getZ() - radius < ground && isWall(terrain, position, next, ground)) {
            next = new Vector3D(position.getX(), position.getY(), next.getZ());
            double bounce = -preset.getBounciness();
            velocity = new Vector3D(velocity.getX() * bounce, velocity.getY() * bounce,
                    velocity.getZ());
            ground = terrain.heightAt(next.getX(), next.getY());
        }

        if (next.getZ() - radius < ground) {
            next = new Vector3D(next.getX(), next.getY(), ground + radius);
            velocity = bounce(velocity, surfaceNormal(terrain, next.getX(), next.getY()), preset);
        }

        for (Obstacle obstacle : terrain.getObstacles()) {
            ObstacleCollisions.Contact contact = ObstacleCollisions.find(obstacle, next, radius);
            if (contact != null) {
                next = next.add(contact.normal.scale(contact.depth));
                velocity = bounce(velocity, contact.normal, preset);
            }
        }

        ball.setPosition(next);
        ball.setVelocity(velocity);
    }

    private static void collideBalls(List<Ball> balls, Terrain terrain) {
        if (balls.size() < 2) {
            return;
        }
        for (int pass = 0; pass < BALL_PASSES; pass++) {
            for (int i = 0; i < balls.size(); i++) {
                for (int j = i + 1; j < balls.size(); j++) {
                    collide(balls.get(i), balls.get(j), terrain);
                }
            }
        }
    }

    /**
     * Pushes two overlapping balls apart and swaps momentum along the line between their centres.
     * The lighter ball moves further, and the pair bounces by the geometric mean of the two
     * presets' bounciness.
     */
    private static void collide(Ball a, Ball b, Terrain terrain) {
        Vector3D offset = b.getPosition().subtract(a.getPosition());
        double reach = a.getPreset().getRadius() + b.getPreset().getRadius();
        if (offset.dot(offset) >= reach * reach) {
            return;
        }
        double distance = offset.length();
        // Balls exactly on top of each other have no direction between them, so call it up.
        Vector3D normal = distance > 0 ? offset.scale(1 / distance) : UP;
        double massA = massOf(a.getPreset());
        double massB = massOf(b.getPreset());
        double total = massA + massB;

        double overlap = reach - distance;
        a.setPosition(a.getPosition().subtract(normal.scale(overlap * massB / total)));
        b.setPosition(b.getPosition().add(normal.scale(overlap * massA / total)));

        double closing = a.getVelocity().subtract(b.getVelocity()).dot(normal);
        if (closing > 0) {
            double bounciness =
                    Math.sqrt(a.getPreset().getBounciness() * b.getPreset().getBounciness());
            if (closing * bounciness < MIN_BOUNCE_SPEED) {
                bounciness = 0;
            }
            double impulse = (1 + bounciness) * closing / (1 / massA + 1 / massB);
            a.setVelocity(a.getVelocity().subtract(normal.scale(impulse / massA)));
            b.setVelocity(b.getVelocity().add(normal.scale(impulse / massB)));
        }

        // Being pushed apart can leave a ball under the ground or inside a wall, so put it back.
        resolveSurfaces(a, terrain, a.getPosition(), a.getPosition(), a.getVelocity());
        resolveSurfaces(b, terrain, b.getPosition(), b.getPosition(), b.getVelocity());
    }

    private static double massOf(ObjectPreset preset) {
        double mass = preset.getMass();
        return Double.isFinite(mass) && mass > 0 ? mass : 1.0;
    }

    /**
     * Removes the part of the velocity going into a surface. A hard enough hit flips that part
     * instead, scaled by the preset's bounciness.
     */
    private static Vector3D bounce(Vector3D velocity, Vector3D normal, ObjectPreset preset) {
        double into = velocity.dot(normal);
        if (into >= 0) {
            return velocity;
        }
        Vector3D along = velocity.subtract(normal.scale(into));
        double bounceSpeed = -into * preset.getBounciness();
        return bounceSpeed >= MIN_BOUNCE_SPEED ? along.add(normal.scale(bounceSpeed)) : along;
    }

    private static boolean isWall(Terrain terrain, Vector3D from, Vector3D to, double groundAhead) {
        double run = Math.hypot(to.getX() - from.getX(), to.getY() - from.getY());
        double rise = groundAhead - terrain.heightAt(from.getX(), from.getY());
        return run > 0 && rise > MAX_CLIMB_SLOPE * run;
    }

    private static Vector3D surfaceNormal(Terrain terrain, double x, double y) {
        Vector3D slope = terrain.slopeAt(x, y);
        return new Vector3D(-slope.getX(), -slope.getY(), 1).normalize();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
