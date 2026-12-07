package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The balls in a scene at one moment: which balls there were, and where each was and how fast it
 * moved. Restoring puts back exactly that set of balls, so a frame recorded before a ball was
 * dropped (or removed) can still be restored afterwards.
 */
public final class SceneSnapshot {

    private final List<BallState> ballStates;

    private SceneSnapshot(List<BallState> ballStates) {
        this.ballStates = Collections.unmodifiableList(new ArrayList<>(ballStates));
    }

    /** Records which balls the scene holds now and where each is and how fast it moves. */
    public static SceneSnapshot capture(Scene scene) {
        Objects.requireNonNull(scene, "scene");
        List<BallState> states = new ArrayList<>();
        for (Ball ball : scene.getBalls()) {
            states.add(new BallState(ball, ball.getPosition(), ball.getVelocity()));
        }
        return new SceneSnapshot(states);
    }

    /**
     * Makes the scene hold the same balls as when this snapshot was taken, in the same order, each
     * back at its recorded position and velocity. Balls added since are taken out; balls removed
     * since come back.
     */
    public void restore(Scene scene) {
        Objects.requireNonNull(scene, "scene");
        for (Ball ball : new ArrayList<>(scene.getBalls())) {
            scene.removeBall(ball);
        }
        for (BallState state : ballStates) {
            state.ball.setPosition(state.position);
            state.ball.setVelocity(state.velocity);
            scene.addBall(state.ball);
        }
    }

    public int getBallCount() {
        return ballStates.size();
    }

    private static final class BallState {
        private final Ball ball;
        private final Vector3D position;
        private final Vector3D velocity;

        private BallState(Ball ball, Vector3D position, Vector3D velocity) {
            this.ball = ball;
            this.position = position;
            this.velocity = velocity;
        }
    }
}
