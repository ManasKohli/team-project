package view;

import interface_adapter.simulation.ScenePresenter;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/**
 * A box to describe a landscape, a Generate button, and a busy bar while the terrain is being made.
 */
final class PromptPanel extends JPanel {
    private final JTextArea prompt = new JTextArea(5, 18);
    private final JButton generate = new JButton("Generate terrain");
    private final JProgressBar busy = new JProgressBar();

    PromptPanel(ScenePresenter presenter) {
        super(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        prompt.setLineWrap(true);
        prompt.setWrapStyleWord(true);
        busy.setIndeterminate(true);
        busy.setVisible(false);
        generate.addActionListener(event -> presenter.generateRequested(prompt.getText()));

        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.add(generate, BorderLayout.NORTH);
        bottom.add(busy, BorderLayout.SOUTH);
        add(new JLabel("Describe a landscape"), BorderLayout.NORTH);
        add(new JScrollPane(prompt), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    /** Locks the box and button and shows the busy bar while terrain is being generated. */
    void setBusy(boolean isBusy) {
        generate.setEnabled(!isBusy);
        prompt.setEnabled(!isBusy);
        busy.setVisible(isBusy);
    }
}