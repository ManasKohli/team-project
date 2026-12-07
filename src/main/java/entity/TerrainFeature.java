package entity;

/**
 * One shape from a terrain description. Positions and sizes are in grid cells, heights in metres.
 * HILL, VALLEY and RAMP shape the ground. BLOCK and TREE become obstacles (see TerrainBuilder) and
 * add no ground height.
 */
@SuppressWarnings("checkstyle:GoogleNonConstantFieldName") // coordinate names like x and y
public class TerrainFeature {

    /** What shape a feature is. */
    public enum Kind { HILL, VALLEY, RAMP, BLOCK, TREE }

    private final Kind kind;
    private double x;
    private double y;
    private double size;
    private double height;
    private String direction;
    private final double width;
    private final double depth;

    /** Creates a feature with a square footprint of the given size. */
    public TerrainFeature(Kind kind, double x, double y, double size, double height,
            String direction) {
        this(kind, x, y, size, height, direction, size, size);
    }

    /** A feature with its own footprint, used for BLOCKs that are not square. */
    public TerrainFeature(Kind kind, double x, double y, double size, double height,
            String direction, double width, double depth) {
        this.kind = kind;
        this.width = width;
        this.depth = depth;
        this.x = x;
        this.y = y;
        this.size = size;
        this.height = height;
        this.direction = direction;
    }

    public Kind getKind() {
        return kind;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getSize() {
        return size;
    }

    public double getHeight() {
        return height;
    }

    public String getDirection() {
        return direction;
    }

    /** Footprint along x, in grid cells. Equals size unless given. */
    public double getWidth() {
        return width;
    }

    /** Footprint along y, in grid cells. Equals size unless given. */
    public double getDepth() {
        return depth;
    }

    /**
     * Returns how much this feature raises (or, for a valley, lowers) the ground at grid position
     * (px, py). BLOCK and TREE return 0.
     */
    public double heightAt(double px, double py) {
        double dx = px - x;
        double dy = py - y;
        double distance = Math.sqrt(dx * dx + dy * dy);

        switch (kind) {
            case HILL:
                if (distance >= size) {
                    return 0;
                }
                return height * (1 - distance / size);
            case VALLEY:
                if (distance >= size) {
                    return 0;
                }
                return -height * (1 - distance / size);
            case RAMP:
                if (Math.abs(dx) > size / 2 || Math.abs(dy) > size / 2) {
                    return 0;
                }
                double along;
                switch (direction) {
                    case "NORTH":
                        along = -dy;
                        break;
                    case "SOUTH":
                        along = dy;
                        break;
                    case "EAST":
                        along = dx;
                        break;
                    case "WEST":
                        along = -dx;
                        break;
                    default:
                        return 0;
                }
                return height * (along + size / 2) / size;
            default:
                return 0;
        }
    }

}
