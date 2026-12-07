package use_case.simulation;

public interface SetSpeedInputBoundary {
    /** Sets how many seconds of simulation time pass per second of real time. */
    void setSpeed(double speed);
}
