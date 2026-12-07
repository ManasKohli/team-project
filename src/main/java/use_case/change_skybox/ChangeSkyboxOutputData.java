package use_case.change_skybox;

import java.util.List;
import java.util.Objects;

/** The sky now on screen and every sky the user can pick. */
public final class ChangeSkyboxOutputData {

    private final SkyboxOption selected;
    private final List<SkyboxOption> options;

    /** Creates the output. The list of options is copied. */
    public ChangeSkyboxOutputData(SkyboxOption selected, List<SkyboxOption> options) {
        this.selected = Objects.requireNonNull(selected, "selected");
        this.options = List.copyOf(options);
    }

    public SkyboxOption getSelected() {
        return selected;
    }

    public List<SkyboxOption> getOptions() {
        return options;
    }
}
