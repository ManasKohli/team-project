package interface_adapter.change_skybox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Holds the sky controls' state and tells the view when it changes. */
public final class SkyboxViewModel {

    private final List<Consumer<SkyboxState>> listeners = new ArrayList<>();
    private SkyboxState state = SkyboxState.empty();

    public SkyboxState getState() {
        return state;
    }

    /** Calls this listener whenever the state changes. */
    public void addListener(Consumer<SkyboxState> listener) {
        listeners.add(listener);
    }

    void setState(SkyboxState state) {
        this.state = state;
        for (Consumer<SkyboxState> listener : List.copyOf(listeners)) {
            listener.accept(state);
        }
    }
}
