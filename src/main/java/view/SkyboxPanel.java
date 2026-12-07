package view;

import interface_adapter.change_skybox.ChangeSkyboxController;
import interface_adapter.change_skybox.SkyboxState;
import interface_adapter.change_skybox.SkyboxViewModel;
import java.awt.BorderLayout;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * A sky picker and a Random button, stacked to fit the left panel.
 * Shows whatever sky the view model says is selected.
 */
final class SkyboxPanel extends JPanel {
    private final JComboBox<String> choices = new JComboBox<>();
    private final JButton random = new JButton("Random sky");
    private final SkyTextureSource textures;
    private final Consumer<Skybox> showSky;
    private List<String> ids = List.of();
    private String shownId;
    private boolean showingState;

    SkyboxPanel(ChangeSkyboxController controller, SkyboxViewModel viewModel,
                SkyTextureSource textures, Consumer<Skybox> showSky) {
        super(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        this.textures = Objects.requireNonNull(textures, "textures");
        this.showSky = Objects.requireNonNull(showSky, "showSky");
        // Sky names are long; keep the box narrow so it fits the left panel. The open list still
        // shows full names.
        choices.setPrototypeDisplayValue("Sky 00");

        JLabel label = new JLabel("Sky");
        label.setLabelFor(choices);
        choices.getAccessibleContext().setAccessibleName("Sky");
        random.getAccessibleContext().setAccessibleName("Random sky");
        choices.addActionListener(event -> {
            int index = choices.getSelectedIndex();
            if (!showingState && index >= 0 && index < ids.size()) {
                controller.choose(ids.get(index));
            }
        });
        random.addActionListener(event -> controller.randomize());
        add(label, BorderLayout.NORTH);
        add(choices, BorderLayout.CENTER);
        add(random, BorderLayout.SOUTH);

        viewModel.addListener(this::show);
        show(viewModel.getState());
    }

    private void show(SkyboxState state) {
        showingState = true;
        try {
            if (!state.getIds().equals(ids)) {
                ids = state.getIds();
                choices.removeAllItems();
                for (String name : state.getNames()) {
                    choices.addItem(name);
                }
            }
            choices.setSelectedIndex(state.getSelectedIndex());
        } finally {
            showingState = false;
        }
        choices.setToolTipText(state.getError().isEmpty() ? null : state.getError());

        String selected = state.getSelectedId();
        if (selected != null && !selected.equals(shownId)) {
            shownId = selected;
            showSky.accept(textures.load(selected).map(Skybox::new).orElse(null));
        }
    }

    String selectedName() {
        return (String) choices.getSelectedItem();
    }

    void clickRandom() {
        random.doClick();
    }

    void choose(int index) {
        choices.setSelectedIndex(index);
    }
}
