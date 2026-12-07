package interface_adapter.simulation;

/** Holds the display state. The presenter receives updates and refreshes the passive view. */
public final class SimulationViewModel {
    /** Told whenever the state or the camera changes. */
    public interface Listener {
        /** Called with the new state and camera pose. */
        void displayChanged(SimulationState state, CameraPose camera);
    }

    private SimulationState state;
    private CameraPose camera = new CameraPose();
    private Listener listener;

    /** Creates a view model showing this state from the starting camera pose. */
    public SimulationViewModel(SimulationState initialState) {
        state = initialState;
    }

    /** Sets the one listener and tells it the current state straight away. */
    public void setListener(Listener listener) {
        this.listener = listener;
        notifyPresenter();
    }

    public SimulationState getState() {
        return state;
    }

    public CameraPose getCamera() {
        return camera;
    }

    /** Replaces the state and tells the listener. */
    public void setState(SimulationState newState) {
        state = newState;
        notifyPresenter();
    }

    /** Replaces the status text and tells the listener. */
    public void setFileStatus(String text) {
        setState(state.withFileStatus(text));
    }

    /** Replaces the camera pose and tells the listener. */
    public void setCamera(CameraPose newCamera) {
        camera = newCamera;
        notifyPresenter();
    }

    private void notifyPresenter() {
        if (listener != null) {
            listener.displayChanged(state, camera);
        }
    }
}
