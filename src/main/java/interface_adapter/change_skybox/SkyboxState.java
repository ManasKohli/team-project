package interface_adapter.change_skybox;

import java.util.List;

/** What the sky controls show: the choices, which one is on screen, and the last error (or ""). */
public final class SkyboxState {

    private final List<String> ids;
    private final List<String> names;
    private final String selectedId;
    private final String error;

    /**
     * Creates a state. The ids and names are copied and must line up one to one; a null error
     * becomes "".
     */
    public SkyboxState(List<String> ids, List<String> names, String selectedId, String error) {
        if (ids.size() != names.size()) {
            throw new IllegalArgumentException("Each skybox needs exactly one name");
        }
        this.ids = List.copyOf(ids);
        this.names = List.copyOf(names);
        this.selectedId = selectedId;
        this.error = error == null ? "" : error;
    }

    static SkyboxState empty() {
        return new SkyboxState(List.of(), List.of(), null, "");
    }

    SkyboxState withError(String message) {
        return new SkyboxState(ids, names, selectedId, message);
    }

    public List<String> getIds() {
        return ids;
    }

    public List<String> getNames() {
        return names;
    }

    /** The sky on screen, or null before one has been chosen. */
    public String getSelectedId() {
        return selectedId;
    }

    /** Position of the selected sky in the choices, or -1 if none is selected. */
    public int getSelectedIndex() {
        return selectedId == null ? -1 : ids.indexOf(selectedId);
    }

    public String getError() {
        return error;
    }
}
