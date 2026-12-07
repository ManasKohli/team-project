package interface_adapter.drop_object;

import entity.ObjectPreset;
import use_case.drop_object.DropObjectInputBoundary;
import use_case.drop_object.DropObjectInputData;

/** Turns the user's drop clicks into drop-object requests, and holds the ball presets on offer. */
public class DropObjectController {
    private final ObjectPreset[] presets = {
            new ObjectPreset("Bowling ball", 1.4, 6, 0.28, 0.4, 0xb64732),
            new ObjectPreset("Beach ball", 0.45, 0.2, 0.55, 0.3, 0xf1cd24),
            new ObjectPreset("Marble", 0.25, 0.125, 0.85, 0.1, 0xa92111)
    };
    private final DropObjectInputBoundary dropObjectUseCase;

    /** Creates a controller that sends requests to this use case. */
    public DropObjectController(DropObjectInputBoundary dropObjectUseCase) {
        this.dropObjectUseCase = dropObjectUseCase;
    }

    /** Returns the names of the ball presets, in the order their indexes refer to. */
    public String[] getPresetNames() {
        String[] names = new String[presets.length];
        for (int i = 0; i < presets.length; i++) {
            names[i] = presets[i].getName();
        }
        return names;
    }

    /** Drops the preset at this index onto the surface at (x, y). */
    public void execute(int presetIndex, double x, double y, double dropSpeed) {
        execute(presetIndex, x, y, dropSpeed, 0);
    }

    /**
     * Drops the preset at this index from {@code dropHeight} metres above the surface at (x, y).
     */
    public void execute(int presetIndex, double x, double y, double dropSpeed, double dropHeight) {
        execute(presets[presetIndex], x, y, dropSpeed, dropHeight);
    }

    /** Drops a ball with this preset onto the surface at (x, y). */
    public void execute(ObjectPreset preset, double x, double y, double dropSpeed) {
        execute(preset, x, y, dropSpeed, 0);
    }

    /** Drops a ball with this preset from {@code dropHeight} metres above the surface at (x, y). */
    public void execute(ObjectPreset preset, double x, double y, double dropSpeed,
            double dropHeight) {
        dropObjectUseCase.execute(new DropObjectInputData(dropSpeed, x, y, preset, dropHeight));
    }
}
