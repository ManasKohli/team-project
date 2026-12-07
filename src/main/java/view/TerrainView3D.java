package view;

import interface_adapter.simulation.CameraPose;
import interface_adapter.simulation.ScenePresenter;
import interface_adapter.simulation.SimulationState;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.JPanel;

/**
 * Draws the terrain, buildings, trees and balls in 3D, and turns mouse drags and wheel turns into
 * camera moves.
 */
public final class TerrainView3D extends JPanel {
    /** Gap in pixels between the rounded frame and the panels beside the view. */
    static final int FRAME_MARGIN = 6;
    static final int FRAME_ARC = 16;
    private static final Color BACKGROUND = new Color(227, 238, 241);
    private static final Color LOWLAND = new Color(86, 132, 89);
    private static final Color UPLAND = new Color(183, 171, 132);
    private static final int MARGIN = 30;
    /** Buildings are drawn in panels about this wide, so they sort well against the terrain. */
    private static final double PANEL_SIZE = 2.5;
    /** Roughly one floor per this many metres of building height. */
    private static final double FLOOR_HEIGHT = 3.0;
    private static final Color[] BUILDING_COLOURS = {
            new Color(158, 158, 163), new Color(122, 130, 142), new Color(172, 162, 146),
            new Color(108, 113, 124)};
    private static final Color ROOF = new Color(96, 98, 104);
    private static final Color WINDOW_LIT = new Color(244, 222, 158);
    private static final Color WINDOW_DARK = new Color(58, 66, 82);
    private static final Color TRUNK = new Color(92, 70, 50);
    private static final Color CANOPY = new Color(46, 92, 52);
    /**
     * Drawn trunk radius in metres. Keep in step with the physics trunk (Obstacle.TRUNK_RADIUS).
     */
    private static final double TRUNK_RADIUS = 0.3;

    private Camera camera;
    private CameraPose pose;
    private SimulationState state;
    private SimulationState projectedState;
    private final List<Shape> shapes = new ArrayList<>();
    private Camera.Point orbitCenter;
    private double terrainDiameter;
    private Skybox skybox;

    /** Creates the view, reversing the zoom direction of the mouse wheel on macOS. */
    public TerrainView3D(ScenePresenter presenter) {
        this(presenter, System.getProperty("os.name", "").startsWith("Mac"));
    }

    TerrainView3D(ScenePresenter presenter, boolean onMac) {
        setBackground(BACKGROUND);
        setPreferredSize(new Dimension(840, 540));
        getAccessibleContext().setAccessibleName("3D terrain");
        setToolTipText(
                "Drag to orbit (left or middle button). Scroll down to zoom in, up to zoom out.");
        addMouseWheelListener(event -> {
            // Swing marks horizontal trackpad scrolls as Shift-wheel events.
            if (!event.isShiftDown()) {
                double rotation = event.getPreciseWheelRotation();
                presenter.zoomCamera(onMac ? -rotation : rotation);
                event.consume();
            }
        });

        MouseAdapter orbit = new MouseAdapter() {
            private int orbitButton = MouseEvent.NOBUTTON;
            private int previousX;
            private int previousY;

            @Override
            public void mousePressed(MouseEvent event) {
                // Left-drag orbits; middle-drag and Alt/Option + left-drag (trackpads) still do
                // too. Only presses on this view get here, so the buttons and sliders around it are
                // unaffected.
                int modifiers = event.getModifiersEx();
                if (modifiers == InputEvent.BUTTON1_DOWN_MASK
                        || modifiers == InputEvent.BUTTON2_DOWN_MASK
                        || modifiers == (InputEvent.ALT_DOWN_MASK | InputEvent.BUTTON1_DOWN_MASK)) {
                    orbitButton = event.getButton();
                    previousX = event.getX();
                    previousY = event.getY();
                }
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                if (orbitButton != MouseEvent.NOBUTTON
                        && (event.getModifiersEx()
                                & InputEvent.getMaskForButton(orbitButton)) != 0) {
                    presenter.orbitCamera(event.getX() - previousX, event.getY() - previousY);
                    previousX = event.getX();
                    previousY = event.getY();
                }
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                if (event.getButton() == orbitButton) {
                    orbitButton = MouseEvent.NOBUTTON;
                }
            }
        };
        addMouseListener(orbit);
        addMouseMotionListener(orbit);
    }

    /**
     * Draws this sky behind the terrain. Without one the view keeps its plain background colour.
     */
    void setSkybox(Skybox skybox) {
        this.skybox = skybox;
        repaint();
    }

    void display(SimulationState state, CameraPose pose) {
        if (this.pose == null || this.pose.yaw != pose.yaw || this.pose.pitch != pose.pitch) {
            camera = new Camera(pose.yaw, pose.pitch);
            projectedState = null;
        }
        this.state = state;
        this.pose = pose;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (skybox != null && pose != null) {
            skybox.paint((Graphics2D) graphics, getWidth(), getHeight(), pose.yaw, pose.pitch);
        }
        if (state != null && state.hasTerrain()) {
            if (state != projectedState) {
                project(state);
                projectedState = state;
            }

            Graphics2D drawing = (Graphics2D) graphics.create();
            try {
                Screen screen = new Screen(orbitCenter, terrainDiameter, getWidth(),
                        getHeight(), pose.zoom);
                for (Shape shape : shapes) {
                    shape.paint(drawing, screen);
                }
            } finally {
                drawing.dispose();
            }
        }
        Rectangle frame = new Rectangle(FRAME_MARGIN, FRAME_MARGIN,
                getWidth() - 2 * FRAME_MARGIN, getHeight() - 2 * FRAME_MARGIN);
        RoundedFrame.paint(graphics, this, frame, FRAME_ARC, RoundedFrame.backgroundBehind(this));
    }

    private void project(SimulationState state) {
        shapes.clear();
        double minHeight = Double.POSITIVE_INFINITY;
        double maxHeight = Double.NEGATIVE_INFINITY;
        Camera.Point[][] vertices = new Camera.Point[state.getRows()][state.getCols()];
        double cell = state.getCellSize();
        for (int row = 0; row < state.getRows(); row++) {
            for (int col = 0; col < state.getCols(); col++) {
                double height = state.getHeight(row, col);
                minHeight = Math.min(minHeight, height);
                maxHeight = Math.max(maxHeight, height);
                Camera.Point point = camera.project(col * cell, row * cell, height);
                vertices[row][col] = point;
            }
        }
        for (SimulationState.Obstacle obstacle : state.getObstacles()) {
            maxHeight = Math.max(maxHeight, obstacle.base + obstacle.height);
        }

        double width = (state.getCols() - 1) * cell;
        double depth = (state.getRows() - 1) * cell;
        double relief = maxHeight - minHeight;
        orbitCenter = camera.project(width / 2, depth / 2, minHeight + relief / 2);
        // The terrain's bounding sphere fits at every angle, so orbiting keeps a constant scale.
        terrainDiameter = Math.hypot(Math.hypot(width, depth), relief);

        double range = Math.max(cell, relief);
        for (int row = 0; row < state.getRows() - 1; row++) {
            for (int col = 0; col < state.getCols() - 1; col++) {
                double nw = state.getHeight(row, col);
                double ne = state.getHeight(row, col + 1);
                double sw = state.getHeight(row + 1, col);
                double se = state.getHeight(row + 1, col + 1);

                shapes.add(new Triangle(
                        vertices[row][col], vertices[row][col + 1], vertices[row + 1][col],
                        terrainColour((ne - nw) / cell, (sw - nw) / cell, (nw + ne + sw) / 3,
                                minHeight, range)));
                shapes.add(new Triangle(
                        vertices[row + 1][col + 1], vertices[row + 1][col], vertices[row][col + 1],
                        terrainColour((se - sw) / cell, (se - ne) / cell, (se + sw + ne) / 3,
                                minHeight, range)));
            }
        }

        List<SimulationState.Obstacle> obstacles = state.getObstacles();
        for (int index = 0; index < obstacles.size(); index++) {
            SimulationState.Obstacle obstacle = obstacles.get(index);
            if (obstacle.tree) {
                addTree(obstacle);
            } else {
                addBuilding(obstacle, index);
            }
        }

        for (SimulationState.Ball ball : state.getBalls()) {
            Camera.Point point = camera.project(ball.x, ball.y, ball.z);
            shapes.add(new Sphere(point, ball.radius, new Color(ball.colour)));
        }
        shapes.sort(Comparator.comparingDouble(Shape::depth));
    }

    private void addTree(SimulationState.Obstacle tree) {
        double radius = tree.width / 2;
        double canopyZ = tree.base + tree.height - radius;
        shapes.add(new Trunk(camera.project(tree.x, tree.y, tree.base),
                camera.project(tree.x, tree.y, canopyZ)));
        shapes.add(new Sphere(camera.project(tree.x, tree.y, canopyZ), radius, CANOPY));
    }

    // A box with no bottom. Each visible face is cut into panels; wall panels get one window each.
    private void addBuilding(SimulationState.Obstacle building, int index) {
        double x0 = building.x - building.width / 2;
        double x1 = building.x + building.width / 2;
        double y0 = building.y - building.depth / 2;
        double y1 = building.y + building.depth / 2;
        double z0 = building.base;
        double z1 = building.base + building.height;
        Color wall = BUILDING_COLOURS[index % BUILDING_COLOURS.length];
        int floors = Math.max(1, (int) Math.round(building.height / FLOOR_HEIGHT));

        if (camera.facesViewer(0, 0, 1)) {
            int across = panels(building.width);
            int along = panels(building.depth);
            Color roof = shade(ROOF, 0, 0, 1);
            for (int i = 0; i < across; i++) {
                for (int j = 0; j < along; j++) {
                    double xa = lerp(x0, x1, (double) i / across);
                    double xb = lerp(x0, x1, (double) (i + 1) / across);
                    double ya = lerp(y0, y1, (double) j / along);
                    double yb = lerp(y0, y1, (double) (j + 1) / along);
                    shapes.add(new Panel(camera.project(xa, ya, z1), camera.project(xb, ya, z1),
                            camera.project(xb, yb, z1), camera.project(xa, yb, z1), roof, null));
                }
            }
        }
        // Each wall runs from (ax, ay) to (bx, by) and faces outward along (nx, ny).
        double[][] walls = {
                {x0, y0, x1, y0, 0, -1}, {x1, y0, x1, y1, 1, 0},
                {x1, y1, x0, y1, 0, 1}, {x0, y1, x0, y0, -1, 0}};
        for (int face = 0; face < walls.length; face++) {
            double[] w = walls[face];
            if (!camera.facesViewer(w[4], w[5], 0)) {
                continue;
            }
            Color colour = shade(wall, w[4], w[5], 0);
            int bays = panels(Math.hypot(w[2] - w[0], w[3] - w[1]));
            for (int bay = 0; bay < bays; bay++) {
                double ta = (double) bay / bays;
                double tb = (double) (bay + 1) / bays;
                double ax = lerp(w[0], w[2], ta);
                double ay = lerp(w[1], w[3], ta);
                double bx = lerp(w[0], w[2], tb);
                double by = lerp(w[1], w[3], tb);
                for (int floor = 0; floor < floors; floor++) {
                    double za = lerp(z0, z1, (double) floor / floors);
                    double zb = lerp(z0, z1, (double) (floor + 1) / floors);
                    Color window = isLit(index, face, bay, floor) ? WINDOW_LIT : WINDOW_DARK;
                    shapes.add(new Panel(camera.project(ax, ay, za), camera.project(bx, by, za),
                            camera.project(bx, by, zb), camera.project(ax, ay, zb),
                            colour, window));
                }
            }
        }
    }

    private static int panels(double length) {
        return Math.max(1, (int) Math.ceil(length / PANEL_SIZE));
    }

    /** Roughly one window in three is lit. The same window stays lit every frame. */
    private static boolean isLit(int building, int face, int bay, int floor) {
        int hash = building * 73856093 ^ face * 19349663 ^ bay * 83492791 ^ floor * 50331653;
        return Math.floorMod(hash, 3) == 0;
    }

    /** Same sun as the terrain: brighter when a face points toward (-0.48, -0.36, 0.80). */
    private static Color shade(Color colour, double nx, double ny, double nz) {
        double brightness = 0.59 + 0.49 * Math.max(0, -0.48 * nx - 0.36 * ny + 0.80 * nz);
        return new Color(clampChannel(colour.getRed() * brightness),
                clampChannel(colour.getGreen() * brightness),
                clampChannel(colour.getBlue() * brightness));
    }

    private static int clampChannel(double value) {
        return (int) Math.max(0, Math.min(255, value));
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static Color terrainColour(double dx, double dy, double height, double minHeight,
            double range) {
        double illumination = (0.80 + 0.48 * dx + 0.36 * dy) / Math.sqrt(1 + dx * dx + dy * dy);
        double brightness = 0.59 + 0.49 * Math.max(0, illumination);
        double elevation = (height - minHeight) / range;
        return new Color(channel(LOWLAND.getRed(), UPLAND.getRed(), elevation, brightness),
                channel(LOWLAND.getGreen(), UPLAND.getGreen(), elevation, brightness),
                channel(LOWLAND.getBlue(), UPLAND.getBlue(), elevation, brightness));
    }

    private static int channel(int low, int high, double elevation, double brightness) {
        return (int) ((low + (high - low) * elevation) * brightness);
    }

    private interface Shape {
        double depth();

        void paint(Graphics2D graphics, Screen screen);
    }

    private static final class Triangle implements Shape {
        private final Camera.Point p1;
        private final Camera.Point p2;
        private final Camera.Point p3;
        private final Color colour;

        private Triangle(Camera.Point p1, Camera.Point p2, Camera.Point p3, Color colour) {
            this.p1 = p1;
            this.p2 = p2;
            this.p3 = p3;
            this.colour = colour;
        }

        @Override
        public double depth() {
            return (p1.depth + p2.depth + p3.depth) / 3;
        }

        @Override
        public void paint(Graphics2D graphics, Screen screen) {
            // Filled triangles share edges. Antialiasing them separately can show seams.
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            Path2D path = screen.triangle;
            path.reset();
            path.moveTo(screen.toX(p1.x), screen.toY(p1.y));
            path.lineTo(screen.toX(p2.x), screen.toY(p2.y));
            path.lineTo(screen.toX(p3.x), screen.toY(p3.y));
            path.closePath();
            graphics.setColor(colour);
            graphics.fill(path);
        }
    }

    /** A flat four-sided panel, with an optional window inset into its middle. */
    private static final class Panel implements Shape {
        private final Camera.Point p1;
        private final Camera.Point p2;
        private final Camera.Point p3;
        private final Camera.Point p4;
        private final Color colour;
        private final Color window;

        private Panel(Camera.Point p1, Camera.Point p2, Camera.Point p3, Camera.Point p4,
                Color colour, Color window) {
            this.p1 = p1;
            this.p2 = p2;
            this.p3 = p3;
            this.p4 = p4;
            this.colour = colour;
            this.window = window;
        }

        @Override
        public double depth() {
            return (p1.depth + p2.depth + p3.depth + p4.depth) / 4;
        }

        @Override
        public void paint(Graphics2D graphics, Screen screen) {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            graphics.setColor(colour);
            graphics.fill(quad(screen, 0, 1, 0, 1));
            if (window != null) {
                graphics.setColor(window);
                graphics.fill(quad(screen, 0.25, 0.75, 0.25, 0.7));
            }
        }

        // The part of the panel between fractions u0..u1 along p1->p2 and v0..v1 along p1->p4.
        private Path2D quad(Screen screen, double u0, double u1, double v0, double v1) {
            Path2D path = screen.triangle;
            path.reset();
            moveOrLine(path, screen, u0, v0, true);
            moveOrLine(path, screen, u1, v0, false);
            moveOrLine(path, screen, u1, v1, false);
            moveOrLine(path, screen, u0, v1, false);
            path.closePath();
            return path;
        }

        private void moveOrLine(Path2D path, Screen screen, double u, double v, boolean first) {
            double x = (1 - v) * ((1 - u) * p1.x + u * p2.x) + v * ((1 - u) * p4.x + u * p3.x);
            double y = (1 - v) * ((1 - u) * p1.y + u * p2.y) + v * ((1 - u) * p4.y + u * p3.y);
            if (first) {
                path.moveTo(screen.toX(x), screen.toY(y));
            } else {
                path.lineTo(screen.toX(x), screen.toY(y));
            }
        }
    }

    /** A tree trunk: a thick line from the ground up to the canopy centre. */
    private static final class Trunk implements Shape {
        private final Camera.Point bottom;
        private final Camera.Point top;

        private Trunk(Camera.Point bottom, Camera.Point top) {
            this.bottom = bottom;
            this.top = top;
        }

        @Override
        public double depth() {
            return (bottom.depth + top.depth) / 2;
        }

        @Override
        public void paint(Graphics2D graphics, Screen screen) {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(TRUNK);
            graphics.setStroke(new BasicStroke((float) Math.max(1.5,
                    2 * TRUNK_RADIUS * screen.scale)));
            graphics.draw(new Line2D.Double(screen.toX(bottom.x), screen.toY(bottom.y),
                    screen.toX(top.x), screen.toY(top.y)));
        }
    }

    private static final class Sphere implements Shape {
        private final Camera.Point center;
        private final double radius;
        private final Color colour;

        private Sphere(Camera.Point center, double radius, Color colour) {
            this.center = center;
            this.radius = radius;
            this.colour = colour;
        }

        @Override
        public double depth() {
            return center.depth + radius * 0.5;
        }

        @Override
        public void paint(Graphics2D graphics, Screen screen) {
            double drawRadius = Math.max(2, radius * screen.scale);
            double x = screen.toX(center.x);
            double y = screen.toY(center.y);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setPaint(new RadialGradientPaint(
                    (float) (x - drawRadius * 0.3), (float) (y - drawRadius * 0.35),
                    (float) (drawRadius * 1.4),
                    new float[] {0, 0.46f, 1},
                    new Color[] {colour.brighter(), colour, colour.darker().darker()}));
            graphics.fill(new Ellipse2D.Double(x - drawRadius, y - drawRadius, drawRadius * 2,
                    drawRadius * 2));
        }
    }

    private static final class Screen {
        private final Path2D triangle = new Path2D.Double();
        private final double scale;
        private final double offsetX;
        private final double offsetY;

        private Screen(Camera.Point center, double diameter, int width, int height, double zoom) {
            scale = zoom * Math.max(1, Math.min(width, height) - 2 * MARGIN) / diameter;
            offsetX = width / 2.0 - center.x * scale;
            offsetY = height / 2.0 - center.y * scale;
        }

        private double toX(double projectedX) {
            return offsetX + scale * projectedX;
        }

        private double toY(double projectedY) {
            return offsetY + scale * projectedY;
        }
    }
}
