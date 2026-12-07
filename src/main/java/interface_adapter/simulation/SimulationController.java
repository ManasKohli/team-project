package interface_adapter.simulation;

import use_case.simulation.PlayInputBoundary;
import use_case.simulation.RewindInputBoundary;
import use_case.simulation.SetGravityInputBoundary;
import use_case.simulation.SetSpeedInputBoundary;
import use_case.simulation.StepInputBoundary;
import use_case.simulation.StopInputBoundary;

/** Turns the simulation controls into play, step, stop, speed, gravity and rewind requests. */
public final class SimulationController {
    private final PlayInputBoundary play;
    private final StepInputBoundary step;
    private final StopInputBoundary stop;
    private final SetSpeedInputBoundary speed;
    private final SetGravityInputBoundary gravity;
    private final RewindInputBoundary rewind;

    /** Creates a controller that sends requests to these use cases. */
    public SimulationController(PlayInputBoundary play, StepInputBoundary step,
            StopInputBoundary stop, SetSpeedInputBoundary speed, SetGravityInputBoundary gravity,
            RewindInputBoundary rewind) {
        this.play = play;
        this.step = step;
        this.stop = stop;
        this.speed = speed;
        this.gravity = gravity;
        this.rewind = rewind;
    }

    /** Starts or resumes the simulation. */
    public void play() {
        play.play();
    }

    /** Advances the simulation by this many seconds of real time. */
    public void step(double seconds) {
        step.step(seconds);
    }

    /** Stops the simulation and puts the balls back where they started. */
    public void stop() {
        stop.stop();
    }

    /** Sets the downward acceleration in metres per second squared. */
    public void setGravity(double acceleration) {
        gravity.setGravity(acceleration);
    }

    /** Sets how many seconds of simulation time pass per second of real time. */
    public void setSpeed(double simSpeed) {
        speed.setSpeed(simSpeed);
    }

    /** Moves the balls to the recorded frame at this position in the history. */
    public void rewind(int index) {
        rewind.rewind(index);
    }
}
