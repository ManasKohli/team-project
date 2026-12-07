package use_case.drop_object;

import entity.Ball;
import entity.Balls;
import entity.Scene;
import java.util.Objects;
import use_case.scene.SceneViewData;

/** Adds a ball to the scene above the clicked spot and saves the edit to the rewind history. */
public final class DropObjectInteractor implements DropObjectInputBoundary {

    private final DropObjectOutputBoundary outputBoundary;
    private final DropObjectDataAccessInterface dataAccess;
    private final Balls ballFactory;

    /** Creates the interactor. */
    public DropObjectInteractor(Balls ballFactory,
                                DropObjectOutputBoundary outputBoundary,
                                DropObjectDataAccessInterface dataAccess) {
        this.ballFactory = Objects.requireNonNull(ballFactory, "ballFactory");
        this.outputBoundary = Objects.requireNonNull(outputBoundary, "outputBoundary");
        this.dataAccess = Objects.requireNonNull(dataAccess, "dataAccess");
    }

    @Override
    public void execute(DropObjectInputData inputData) {
        Objects.requireNonNull(inputData, "inputData");
        if (inputData.getPreset() == null) {
            throw new IllegalArgumentException("A ball preset must be selected");
        }
        if (inputData.getDropSpeed() < 0) {
            throw new IllegalArgumentException("dropSpeed must be non-negative");
        }

        Scene scene = Objects.requireNonNull(dataAccess.getCurrentScene(), "current scene");
        double x = inputData.getX();
        double y = inputData.getY();

        if (scene.getTerrain() == null || !dataAccess.isInsideTerrain(x, y)) {
            outputBoundary.presentDropResult(new DropObjectOutputData(false, null));
            return;
        }

        double bottomHeight = dataAccess.getSurfaceHeightAt(x, y) + inputData.getDropHeight();
        Ball ball = ballFactory.createDroppedBall(
                inputData.getPreset(), x, y, bottomHeight, inputData.getDropSpeed());
        scene.addBall(ball);
        int historyLength = dataAccess.saveCurrentScene(scene);
        outputBoundary.presentDropResult(new DropObjectOutputData(true, SceneViewData.from(scene),
                historyLength));
    }
}
