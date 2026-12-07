package view;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.intellijthemes.FlatHighContrastIJTheme;
import java.util.function.Supplier;
import java.util.prefs.Preferences;
import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JRadioButtonMenuItem;

/**
 * A "Theme" menu that switches the whole app between FlatLaf themes while it runs,
 * and remembers the last choice for the next launch.
 */
public final class ThemeMenu {
    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(ThemeMenu.class);
    private static final String THEME_KEY = "theme";

    /** The themes the user can pick from, in menu order. */
    public enum Theme {
        LIGHT("Light", FlatLightLaf::new),
        DARK("Dark", FlatDarkLaf::new),
        HIGH_CONTRAST("High contrast", FlatHighContrastIJTheme::new);

        private final String label;
        private final Supplier<FlatLaf> lookAndFeel;

        Theme(String label, Supplier<FlatLaf> lookAndFeel) {
            this.label = label;
            this.lookAndFeel = lookAndFeel;
        }

        /** Returns the name shown in the menu. */
        public String label() {
            return label;
        }
    }

    private ThemeMenu() {
    }

    /**
     * The theme saved last time, or Light if none was saved (or the saved one no longer exists).
     */
    public static Theme savedTheme() {
        String saved = PREFERENCES.get(THEME_KEY, Theme.LIGHT.name());
        try {
            return Theme.valueOf(saved);
        } catch (IllegalArgumentException unknown) {
            return Theme.LIGHT;
        }
    }

    /**
     * Installs the theme. Call it once before any Swing component is created;
     * after that, use the menu, which also refreshes the windows already open.
     *
     * @return false if FlatLaf could not start, in which case Swing keeps its default look
     */
    public static boolean install(Theme theme) {
        return FlatLaf.setup(theme.lookAndFeel.get());
    }

    /** A "Theme" menu with one radio item per theme; the current one is selected. */
    public static JMenu create() {
        JMenu menu = new JMenu("Theme");
        ButtonGroup group = new ButtonGroup();
        Theme current = savedTheme();
        for (Theme theme : Theme.values()) {
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(theme.label(), theme == current);
            item.addActionListener(event -> switchTo(theme));
            group.add(item);
            menu.add(item);
        }
        return menu;
    }

    private static void switchTo(Theme theme) {
        if (install(theme)) {
            FlatLaf.updateUI();
            PREFERENCES.put(THEME_KEY, theme.name());
        }
    }
}
