package view;

import interface_adapter.change_skybox.ChangeSkyboxController;
import interface_adapter.change_skybox.SkyboxViewModel;
import interface_adapter.drop_object.DropObjectController;
import interface_adapter.drop_object.DropObjectViewModel;
import interface_adapter.remove_object.RemoveObjectController;
import interface_adapter.remove_object.RemoveObjectViewModel;
import interface_adapter.simulation.CameraPose;
import interface_adapter.simulation.ScenePresenter;
import interface_adapter.simulation.SceneView;
import interface_adapter.simulation.SimulationState;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Swing implementation of the passive scene view. */
public final class ScenePanel extends JPanel implements SceneView {
    private static final int TICK_MILLIS = 16;
    /** The speed slider moves in quarter steps, from 0.25x to 4x. */
    private static final double SPEED_STEP = 0.25;
    // JSlider uses integers. One unit represents 0.01 m/s².
    private static final int GRAVITY_SCALE = 100;
    /**
     * Largest real elapsed time a single tick advances the simulation by in seconds.
     * Caps the catchup after a slow frame or a paused tab instead of lurching the balls forward
     */
    private static final double MAX_TICK_SECONDS = 0.1;

    private final JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 7));
    /**
     * Holds the template picker above the prompt box; empty until {@link #showTemplatePicker} is
     * called.
     */
    private final JPanel templateSlot = new JPanel(new BorderLayout(0, 6));
    /**
     * Holds the sky controls between the template picker and the prompt box; empty until they are
     * added.
     */
    private final JPanel skySlot = new JPanel(new BorderLayout());
    /**
     * Bottom bar: playback buttons on the left, the time slider filling the middle, speed and
     * gravity on the right.
     */
    private final JPanel simulationControls = new JPanel(new BorderLayout(10, 0));
    private final JPanel playback = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 7));
    private final JPanel timeline = new JPanel(new BorderLayout(10, 0));
    private final JPanel settings = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 7));
    private final JMenu fileMenu = new JMenu("File");
    private final JMenuItem saveItem = new JMenuItem("Save Scene...");
    private final JLabel status = new JLabel();
    private final JFileChooser chooser = new JFileChooser();
    private final TerrainView3D terrain;
    private final DropObjectPanel dropObjects;
    private final PromptPanel prompts;
    private final Timer clock;
    private long lastTickNanos;
    private final JSlider speed = new JSlider(1, 16, 4);
    private final JLabel speedLabel = new JLabel();
    private final JSlider time = new JSlider(0, 0, 0);
    private final JLabel timeLabel = new JLabel();
    private boolean showingState;
    private final JSlider gravity = new JSlider(0, 25 * GRAVITY_SCALE);
    private final JLabel gravityLabel = new JLabel();
    private double displayedGravity = Double.NaN;

    /** Creates the panel for one scene. Its parts only show once the add methods are called. */
    public ScenePanel(ScenePresenter presenter, DropObjectController dropController,
                      DropObjectViewModel dropViewModel, RemoveObjectController removeController,
                      RemoveObjectViewModel removeViewModel) {
        super(new BorderLayout());
        terrain = new TerrainView3D(presenter);
        dropObjects = new DropObjectPanel(dropController, dropViewModel, removeController,
                removeViewModel);
        prompts = new PromptPanel(presenter);
        chooser.setFileFilter(new FileNameExtensionFilter("JSON scene files", "json"));
        JMenuItem loadItem = new JMenuItem("Load Scene...");
        int shortcut = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        saveItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, shortcut));
        loadItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, shortcut));
        saveItem.addActionListener(event -> presenter.saveRequested());
        loadItem.addActionListener(event -> presenter.loadRequested());
        fileMenu.setMnemonic(KeyEvent.VK_F);
        fileMenu.add(saveItem);
        fileMenu.add(loadItem);
        statusBar.add(status);

        clock = new Timer(TICK_MILLIS, event -> {
            long now = System.nanoTime();
            double elapsed = (now - lastTickNanos) / 1_000_000_000.0;
            lastTickNanos = now;
            presenter.clockTicked(Math.min(elapsed, MAX_TICK_SECONDS));
        });
        JButton playButton = new JButton("Play");
        JButton pauseButton = new JButton("Pause");
        JButton stopButton = new JButton("Stop");
        playButton.addActionListener(event -> presenter.playRequested());
        pauseButton.addActionListener(event -> presenter.pauseRequested());
        stopButton.addActionListener(event -> presenter.stopRequested());
        playback.add(playButton);
        playback.add(pauseButton);
        playback.add(stopButton);

        speedLabel.setLabelFor(speed);
        showSpeed(1.0);
        speed.addChangeListener(event -> {
            speedLabel.setText(speedText(speed.getValue() * SPEED_STEP));
            if (!showingState && !speed.getValueIsAdjusting()) {
                presenter.speedRequested(speed.getValue() * SPEED_STEP);
            }
        });
        settings.add(speedLabel);
        settings.add(speed);

        gravityLabel.setLabelFor(gravity);
        gravity.getAccessibleContext().setAccessibleName("Gravity");
        gravity.addChangeListener(event -> {
            int position = gravity.getValue();
            if (position != gravityPosition(displayedGravity)) {
                presenter.gravityRequested((double) position / GRAVITY_SCALE);
            }
        });
        settings.add(gravityLabel);
        settings.add(gravity);

        timeLabel.setLabelFor(time);
        time.setEnabled(false);
        showTime(-1, 0);
        time.addChangeListener(event -> {
            if (!showingState) {
                presenter.rewindRequested(time.getValue());
            }
        });
        timeline.add(timeLabel, BorderLayout.WEST);
        timeline.add(time, BorderLayout.CENTER);
        simulationControls.add(playback, BorderLayout.WEST);
        simulationControls.add(timeline, BorderLayout.CENTER);
        simulationControls.add(settings, BorderLayout.EAST);
    }

    /** Adds the 3D terrain view and the drop-object panel. */
    public void addSimulationView() {
        add(terrain, BorderLayout.CENTER);
        add(dropObjects, BorderLayout.EAST);
    }

    /**
     * Adds the sky picker to the left panel, between the template picker and the prompt box, and
     * draws the chosen sky behind the 3D terrain. The picker shows once the prompt panel is added.
     */
    public void addSkyboxControls(ChangeSkyboxController controller, SkyboxViewModel viewModel,
                                  SkyTextureSource textures) {
        skySlot.add(new SkyboxPanel(controller, viewModel, textures, terrain::setSkybox),
                BorderLayout.CENTER);
    }

    /** Shows the status line (scene name, saved/loaded messages) above the simulation. */
    public void addFileControls() {
        add(statusBar, BorderLayout.NORTH);
    }

    /**
     * The "File" menu with Save Scene and Load Scene for this scene.
     * Put it in the window's menu bar; it acts on this panel only.
     */
    public JMenu fileMenu() {
        return fileMenu;
    }

    /** Adds the Play, Pause and Stop buttons and the sliders below the view. */
    public void addSimulationControls() {
        add(simulationControls, BorderLayout.SOUTH);
    }

    /** Adds the left panel with the template picker, the sky picker and the prompt box. */
    public void addPromptPanel() {
        JPanel pickers = new JPanel(new BorderLayout());
        pickers.add(templateSlot, BorderLayout.NORTH);
        pickers.add(skySlot, BorderLayout.CENTER);
        JPanel stack = new JPanel(new BorderLayout());
        stack.add(pickers, BorderLayout.NORTH);
        stack.add(prompts, BorderLayout.CENTER);
        JPanel west = new JPanel(new BorderLayout());
        west.add(stack, BorderLayout.NORTH);
        add(west, BorderLayout.WEST);
    }

    /**
     * Shows a picker of built-in landscapes above the prompt box, labelled as templates.
     * The same picker can be handed to each new panel; Swing moves it out of the old one.
     */
    public void showTemplatePicker(JComponent picker) {
        templateSlot.removeAll();
        JLabel label = new JLabel("Start from a template");
        label.setLabelFor(picker);
        templateSlot.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));
        templateSlot.add(label, BorderLayout.NORTH);
        templateSlot.add(picker, BorderLayout.CENTER);
        templateSlot.revalidate();
        templateSlot.repaint();
    }

    @Override
    public void runInBackground(Runnable task, Consumer<String> onFailure) {
        prompts.setBusy(true);
        gravity.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                task.run();
                return null;
            }

            @Override
            protected void done() {
                prompts.setBusy(false);
                gravity.setEnabled(true);
                try {
                    get();
                } catch (ExecutionException e) {
                    onFailure.accept(String.valueOf(e.getCause().getMessage()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    @Override
    public void startClock() {
        lastTickNanos = System.nanoTime();
        clock.start();
    }

    @Override
    public void stopClock() {
        clock.stop();
    }

    @Override
    public Path chooseSaveFile() {
        return chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION
                ? chooser.getSelectedFile().toPath() : null;
    }

    @Override
    public Path chooseLoadFile() {
        return chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION
                ? chooser.getSelectedFile().toPath() : null;
    }

    @Override
    public boolean confirmOverwrite(String fileName) {
        return JOptionPane.showConfirmDialog(this, "Replace " + fileName + "?", "Save Scene",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    @Override
    public void display(SimulationState state, CameraPose camera) {
        status.setText(state.getStatusText());
        saveItem.setEnabled(state.hasTerrain());
        terrain.display(state, camera);
        dropObjects.setSimulationState(state);
        showSpeed(state.getSimSpeed());
        showTime(state.getHistoryIndex(), state.getHistoryLength());
        showGravity(state.getGravity());
    }

    /** Moves the slider to match the scene without sending the value back as a new request. */
    private void showSpeed(double simSpeed) {
        showingState = true;
        speed.setValue((int) Math.round(simSpeed / SPEED_STEP));
        speedLabel.setText(speedText(simSpeed));
        showingState = false;
    }

    private int gravityPosition(double acceleration) {
        return Math.clamp(Math.round(acceleration * GRAVITY_SCALE), gravity.getMinimum(),
                gravity.getMaximum());
    }

    private void showGravity(double acceleration) {
        if (acceleration != displayedGravity) {
            displayedGravity = acceleration;
            gravity.setValue(gravityPosition(acceleration));
            gravityLabel.setText(String.format(Locale.ROOT, "Gravity: %.2f m/s²", acceleration));
        }
    }

    private static String speedText(double simSpeed) {
        return String.format(Locale.ROOT, "Speed: %.2fx", simSpeed);
    }

    /** Moves the time slider to match the recorded history without re-triggering a rewind. */
    private void showTime(int historyIndex, int historyLength) {
        showingState = true;
        time.setEnabled(historyLength > 1);
        time.setMaximum(Math.max(historyLength - 1, 0));
        time.setValue(Math.max(historyIndex, 0));
        timeLabel.setText(timeText(historyIndex, historyLength));
        showingState = false;
    }

    private static String timeText(int historyIndex, int historyLength) {
        if (historyLength <= 0) {
            return "Time: --";
        }
        return String.format(Locale.ROOT, "Time: %d / %d", historyIndex + 1, historyLength);
    }
}
