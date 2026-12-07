package use_case.simulation;

public interface SetSpeedOutputBoundary {
    void prepareSpeedView(double speed);

    void prepareSpeedFailView(String error);
}
