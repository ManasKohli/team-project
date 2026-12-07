package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.UIManager;

/**
 * Rounds the corners of a view that paints itself, and outlines it in the theme's border colour.
 * Call it last in paintComponent: it covers whatever was drawn outside the rounded frame.
 */
final class RoundedFrame {
    private RoundedFrame() {
    }

    /**
     * Paints over everything outside the rounded frame and draws its outline.
     *
     * @param frame   the rectangle to round, in the component's coordinates
     * @param arc     the corner diameter in pixels
     * @param outside the colour to paint outside the frame, normally the background behind it
     */
    static void paint(Graphics graphics, JComponent component, Rectangle frame, int arc,
            Color outside) {
        if (frame.width <= 0 || frame.height <= 0) {
            return;
        }
        Graphics2D drawing = (Graphics2D) graphics.create();
        try {
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            drawing.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);

            // Reach past the edges: with display scaling the edge can fall inside a screen pixel,
            // and an anti-aliased fill that stops exactly at the edge leaves a faint line of the
            // view's own colour there.
            Area mask = new Area(new Rectangle(-2, -2, component.getWidth() + 4,
                    component.getHeight() + 4));
            mask.subtract(new Area(new RoundRectangle2D.Double(
                    frame.x, frame.y, frame.width, frame.height, arc, arc)));
            drawing.setColor(outside);
            drawing.fill(mask);

            drawing.setColor(borderColour());
            drawing.setStroke(new BasicStroke(1f));
            drawing.draw(new RoundRectangle2D.Double(
                    frame.x + 0.5, frame.y + 0.5, frame.width - 1, frame.height - 1, arc, arc));
        } finally {
            drawing.dispose();
        }
    }

    /**
     * The background of the component's parent, so the cut-off corners blend into the panel around
     * it.
     */
    static Color backgroundBehind(Component component) {
        Component parent = component.getParent();
        Color colour = parent == null ? null : parent.getBackground();
        if (colour == null) {
            colour = UIManager.getColor("Panel.background");
        }
        return colour == null ? Color.LIGHT_GRAY : colour;
    }

    private static Color borderColour() {
        Color colour = UIManager.getColor("Component.borderColor");
        return colour == null ? Color.GRAY : colour;
    }
}
