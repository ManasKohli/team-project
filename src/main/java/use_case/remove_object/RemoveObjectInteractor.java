package use_case.remove_object;

import entity.Ball;
import entity.Scene;
import use_case.scene.SceneViewData;

import java.util.ArrayList;
import java.util.Objects;

public final class RemoveObjectInteractor implements RemoveObjectInputBoundary {

    private final RemoveObjectOutputBoundary outputBoundary;
    private final RemoveObjectDataAccessInterface dataAccess;

    public RemoveObjectInteractor(RemoveObjectOutputBoundary outputBoundary,
                                  RemoveObjectDataAccessInterface dataAccess) {
        this.outputBoundary = Objects.requireNonNull(outputBoundary, "outputBoundary");
        this.dataAccess = Objects.requireNonNull(dataAccess, "dataAccess");
    }

    /**
     * Picks from above, like the map the click came from: a ball is hit when the click is within its
     * radius plus the tolerance of its centre, ignoring height. If several are hit, the highest wins,
     * since that is the one on top. Equal heights go to the one whose centre is closest.
     */
    @Override
    public void removeAt(RemoveObjectInputData inputData) {
        Objects.requireNonNull(inputData, "inputData");
        Scene scene = Objects.requireNonNull(dataAccess.getCurrentScene(), "current scene");

        Ball target = null;
        double targetDistance = 0;
        for (Ball ball : scene.getBalls()) {
            double dx = ball.getPosition().getX() - inputData.getX();
            double dy = ball.getPosition().getY() - inputData.getY();
            double distance = Math.sqrt(dx * dx + dy * dy);
            if (distance > ball.getPreset().getRadius() + inputData.getTolerance()) {
                continue;
            }
            if (target == null || ball.getPosition().getZ() > target.getPosition().getZ()
                    || (ball.getPosition().getZ() == target.getPosition().getZ() && distance < targetDistance)) {
                target = ball;
                targetDistance = distance;
            }
        }

        if (target != null) {
            scene.removeBall(target);
            dataAccess.saveCurrentScene(scene);
        }
        outputBoundary.presentRemoveResult(new RemoveObjectOutputData(
                target == null ? 0 : 1, SceneViewData.from(scene)));
    }

    @Override
    public void removeAll() {
        Scene scene = Objects.requireNonNull(dataAccess.getCurrentScene(), "current scene");
        int count = 0;
        for (Ball ball : new ArrayList<>(scene.getBalls())) {
            if (scene.removeBall(ball)) {
                count++;
            }
        }
        if (count > 0) {
            dataAccess.saveCurrentScene(scene);
        }
        outputBoundary.presentRemoveResult(new RemoveObjectOutputData(count, SceneViewData.from(scene)));
    }
}
