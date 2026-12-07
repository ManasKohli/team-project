package use_case.drop_object;

import entity.ObjectPreset;

public class DropObjectInputData {

    private double x;
    private double y;
    private ObjectPreset preset;
    private double dropSpeed;
    private final double dropHeight;

    public DropObjectInputData(double dropSpeed, double x, double y, ObjectPreset preset) {
        this(dropSpeed, x, y, preset, 0);
    }

    public DropObjectInputData(double dropSpeed, double x, double y, ObjectPreset preset, double dropHeight) {
        if (!Double.isFinite(dropHeight) || dropHeight < 0) {
            throw new IllegalArgumentException("Drop height must be finite and non-negative");
        }
        this.dropHeight = dropHeight;
        this.dropSpeed = dropSpeed;
        this.x = x;
        this.y = y;
        this.preset = preset;
    }

    public double getDropSpeed() {
        return dropSpeed;
    }

    public double getDropHeight() {
        return dropHeight;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public ObjectPreset getPreset() {
        return preset;
    }
}
