package view;

import interface_adapter.drop_object.DropObjectController;
import interface_adapter.drop_object.DropObjectViewModel;
import interface_adapter.remove_object.RemoveObjectController;
import interface_adapter.remove_object.RemoveObjectViewModel;
import interface_adapter.simulation.SimulationState;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Selects a sphere and sends top-down map clicks to the drop use case. */
public final class DropObjectPanel extends JPanel {
    private static final String MAP_HINT =
            "Left-click the map to drop a ball, right-click a ball to remove it.";
    private static final Color BUILDING = new Color(132, 134, 140);
    private static final Color BUILDING_EDGE = new Color(70, 72, 78);
    private static final Color TREE = new Color(46, 92, 52);
    private final JList<String> presets;
    private final JSlider speed = new JSlider(0, 50, 0);
    private final JSlider height = new JSlider(0, 50, 2);
    private static final double REMOVE_PICK_PIXELS = 6;
    private final JButton clearAll = new JButton("Clear all balls");
    private static final int PANEL_WIDTH = 210;
    private static final int HINT_HEIGHT = 40;
    private final WrappingHint hint = new WrappingHint();
    private final MiniMap map = new MiniMap();
    private SimulationState state;

    /**
     * Creates the panel with the preset list, the speed and height controls, and the mini-map to
     * click.
     */
    public DropObjectPanel(DropObjectController controller, DropObjectViewModel viewModel,
                           RemoveObjectController remover, RemoveObjectViewModel removeViewModel) {
        super(new BorderLayout(0, 8));
        setBorder(BorderFactory.createTitledBorder("Drop object"));

        presets = new JList<>(controller.getPresetNames());
        presets.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        presets.setVisibleRowCount(3);
        presets.setSelectedIndex(0);
        presets.getAccessibleContext().setAccessibleName("Object preset");

        JPanel sliders = new JPanel(new GridLayout(0, 1));
        addSlider(sliders, speed, "Drop speed", "m/s²");
        addSlider(sliders, height, "Drop height", "m");

        JPanel controls = new JPanel(new BorderLayout(0, 8));
        controls.add(new JScrollPane(presets), BorderLayout.CENTER);
        controls.add(sliders, BorderLayout.SOUTH);
        add(controls, BorderLayout.NORTH);
        add(map, BorderLayout.CENTER);
        clearAll.getAccessibleContext().setAccessibleName("Clear all balls");
        clearAll.setEnabled(false);
        clearAll.addActionListener(event -> {
            remover.removeAll();
            showHint(removeViewModel.getStatusMessage());
        });
        // The hint wraps inside a fixed box, so a longer or shorter message never resizes the
        // panel.
        hint.setPreferredSize(new Dimension(PANEL_WIDTH, HINT_HEIGHT));
        showHint(MAP_HINT);
        JPanel bottom = new JPanel(new BorderLayout(0, 4));
        bottom.add(clearAll, BorderLayout.NORTH);
        bottom.add(hint, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        map.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                Rectangle area = map.terrainBounds();
                int selection = presets.getSelectedIndex();
                if (SwingUtilities.isLeftMouseButton(event) && event.getClickCount() == 1
                        && selection >= 0 && area.contains(event.getPoint())) {
                    double x = (event.getX() - area.x) / (double) (area.width - 1) * worldWidth();
                    double y = (event.getY() - area.y) / (double) (area.height - 1) * worldDepth();
                    controller.execute(selection, x, y, speed.getValue(), height.getValue());
                    showHint(viewModel.wasLastDropSuccessful() ? MAP_HINT
                            : viewModel.getStatusMessage());
                } else if (SwingUtilities.isRightMouseButton(event)
                        && area.contains(event.getPoint())) {
                    double x = (event.getX() - area.x) / (double) (area.width - 1) * worldWidth();
                    double y = (event.getY() - area.y) / (double) (area.height - 1) * worldDepth();
                    double tolerance = REMOVE_PICK_PIXELS / (area.width - 1) * worldWidth();
                    remover.removeAt(x, y, tolerance);
                    showHint(removeViewModel.getLastRemovedCount() > 0 ? MAP_HINT
                            : removeViewModel.getStatusMessage());
                }
            }
        });
    }

    private void showHint(String text) {
        hint.setText(text);
        hint.setCaretPosition(0);
    }

    /**
     * Read-only text that looks like a label but wraps at word boundaries to whatever width it is
     * given, so it never runs past the panel edge whatever the font, theme or display scaling.
     */
    private static final class WrappingHint extends JTextArea {
        private WrappingHint() {
            setEditable(false);
            setFocusable(false);
            setLineWrap(true);
            setWrapStyleWord(true);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder());
        }

        /** Takes the label font and colour again whenever the theme changes. */
        @Override
        public void updateUI() {
            super.updateUI();
            setFont(UIManager.getFont("Label.font"));
            setForeground(UIManager.getColor("Label.foreground"));
        }
    }

    private static void addSlider(JPanel panel, JSlider slider, String name, String unit) {
        String caption = name + " (" + unit + "): ";
        JLabel label = new JLabel(caption + slider.getValue());
        label.setLabelFor(slider);
        slider.getAccessibleContext().setAccessibleName(name);
        slider.addChangeListener(event -> label.setText(caption + slider.getValue()));
        panel.add(label);
        panel.add(slider);
    }

    /**
     * Shows this state on the mini-map. The map is only redrawn from scratch when the terrain
     * changes.
     */
    public void setSimulationState(SimulationState next) {
        if (next == state) {
            return;
        }
        if (state == null || !next.hasSameTerrain(state)) {
            map.terrain = next.hasTerrain() ? terrainImage(next) : null;
            presets.setEnabled(next.hasTerrain());
            speed.setEnabled(next.hasTerrain());
            height.setEnabled(next.hasTerrain());
            showHint(next.hasTerrain() ? MAP_HINT : "Load terrain to drop a ball.");
        }
        state = next;
        clearAll.setEnabled(!next.getBalls().isEmpty());
        map.repaint();
    }

    private double worldWidth() {
        return (state.getCols() - 1) * state.getCellSize();
    }

    private double worldDepth() {
        return (state.getRows() - 1) * state.getCellSize();
    }

    private static BufferedImage terrainImage(SimulationState state) {
        int cols = state.getCols();
        int rows = state.getRows();
        double low = state.getHeight(0, 0);
        double high = low;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                double height = state.getHeight(row, col);
                low = Math.min(low, height);
                high = Math.max(high, height);
            }
        }
        BufferedImage image = new BufferedImage(cols, rows, BufferedImage.TYPE_INT_RGB);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                double elevation = high == low ? 0
                        : (state.getHeight(row, col) - low) / (high - low);
                Color colour = new Color((int) (86 + 97 * elevation), (int) (132 + 39 * elevation),
                        (int) (89 + 43 * elevation));
                image.setRGB(col, row, colour.getRGB());
            }
        }
        return image;
    }

    private final class MiniMap extends JPanel {
        private static final int MARGIN = 8;
        private static final int MAP_ARC = 12;
        private BufferedImage terrain;

        private MiniMap() {
            setPreferredSize(new Dimension(210, 210));
            getAccessibleContext().setAccessibleName("Drop location");
        }

        // Row zero is at the top. Painting and hit testing use the same inclusive end pixels.
        private Rectangle terrainBounds() {
            int w = getWidth() - 1 - 2 * MARGIN;
            int h = getHeight() - 1 - 2 * MARGIN;
            if (terrain == null || w < 1 || h < 1) {
                return new Rectangle();
            }
            double scale = Math.min(w / worldWidth(), h / worldDepth());
            int width = 1 + Math.max(1, (int) Math.round(worldWidth() * scale));
            int height = 1 + Math.max(1, (int) Math.round(worldDepth() * scale));
            return new Rectangle((getWidth() - width) / 2, (getHeight() - height) / 2,
                    width, height);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Rectangle area = terrainBounds();
            if (area.isEmpty()) {
                return;
            }
            graphics.drawImage(terrain, area.x, area.y, area.width, area.height, this);
            double scaleX = (area.width - 1) / worldWidth();
            double scaleY = (area.height - 1) / worldDepth();
            for (SimulationState.Obstacle obstacle : state.getObstacles()) {
                int x = area.x + (int) Math.round((obstacle.x - obstacle.width / 2) * scaleX);
                int y = area.y + (int) Math.round((obstacle.y - obstacle.depth / 2) * scaleY);
                int width = Math.max(2, (int) Math.round(obstacle.width * scaleX));
                int height = Math.max(2, (int) Math.round(obstacle.depth * scaleY));
                graphics.setColor(obstacle.tree ? TREE : BUILDING);
                if (obstacle.tree) {
                    graphics.fillOval(x, y, width, height);
                } else {
                    graphics.fillRect(x, y, width, height);
                    graphics.setColor(BUILDING_EDGE);
                    graphics.drawRect(x, y, width, height);
                }
            }
            for (SimulationState.Ball ball : state.getBalls()) {
                int x = area.x + (int) Math.round(ball.x * scaleX);
                int y = area.y + (int) Math.round(ball.y * scaleY);
                int radius = Math.max(3, (int) Math.round(ball.radius * scaleX));
                graphics.setColor(new Color(ball.colour));
                graphics.fillOval(x - radius, y - radius, 2 * radius, 2 * radius);
                graphics.setColor(Color.DARK_GRAY);
                graphics.drawOval(x - radius, y - radius, 2 * radius, 2 * radius);
            }
            RoundedFrame.paint(graphics, this, area, MAP_ARC, getBackground());
        }
    }
}
