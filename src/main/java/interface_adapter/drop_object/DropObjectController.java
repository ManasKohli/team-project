package interface_adapter.drop_object;

import entity.ObjectPreset;
import use_case.drop_object.DropObjectInputBoundary;
import use_case.drop_object.DropObjectInputData;

public class DropObjectController {
    private final ObjectPreset[] presets = {
            new ObjectPreset("Bowling ball", 1.4, 6, 0.28, 0.4, 0xb64732),
            new ObjectPreset("Beach ball", 0.45, 0.2, 0.55, 0.3, 0xf1cd24),
            new ObjectPreset("Marble", 0.25, 0.125, 0.85, 0.1, 0xa92111)
    };
    private final DropObjectInputBoundary dropObjectUseCase;

    public DropObjectController(DropObjectInputBoundary dropObjectUseCase) {
        this.dropObjectUseCase = dropObjectUseCase;
    }

    public String[] getPresetNames() {
        String[] names = new String[presets.length];
        for (int i = 0; i < presets.length; i++) {
            names[i] = presets[i].getName();
        }
        return names;
    }

    public void execute(int presetIndex, double x, double y, double dropSpeed) {
        execute(presetIndex, x, y, dropSpeed, 0);
    }

    public void execute(int presetIndex, double x, double y, double dropSpeed, double dropHeight) {
        execute(presets[presetIndex], x, y, dropSpeed, dropHeight);
    }

    public void execute(ObjectPreset preset, double x, double y, double dropSpeed) {
        execute(preset, x, y, dropSpeed, 0);
    }

    public void execute(ObjectPreset preset, double x, double y, double dropSpeed, double dropHeight) {
        dropObjectUseCase.execute(new DropObjectInputData(dropSpeed, x, y, preset, dropHeight));
    }
}
