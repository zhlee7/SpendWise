package com.spendwise.gui;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.*;

/** Startup welcome artwork with real buttons drawn on top of it. */
public final class WelcomeScreen {

    /** What the user picked on the welcome screen. */
    public enum Choice { ENTER, SAMPLE_DATA, START_FRESH }

    private static final Color NAVY = new Color(39, 56, 92);
    private static final Color NAVY_HOVER = new Color(55, 76, 120);
    private static final Color CREAM = new Color(250, 242, 226);
    private static final Color CREAM_HOVER = new Color(255, 249, 236);
    private static final Color GOLD = new Color(176, 140, 82);

    private WelcomeScreen() { }

    /**
     * Shows the welcome screen and waits for a button.
     * firstStart = true (no data yet): "Explore with sample data" and "Start fresh".
     * firstStart = false: "Enter".
     * The x button and the Esc key close SpendWise.
     */
    public static Choice showWelcome(boolean firstStart) {
        JDialog dialog = new JDialog((Frame) null, "Welcome to SpendWise", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        Choice[] picked = {Choice.ENTER};
        ImageIcon art = new ImageIcon(WelcomeScreen.class.getResource("/images/wonderland/welcome.png"));
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int w = Math.min(1200, Math.min(screen.width - 80, (screen.height - 100) * 16 / 9));
        int h = w * 9 / 16;
        JPanel panel = new JPanel(null) {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g2 = (Graphics2D) graphics.create();
                // The artwork is twice the window size, so scaling it down keeps it sharp
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.drawImage(art.getImage(), 0, 0, getWidth(), getHeight(), this);
                g2.dispose();
            }
        };
        panel.setPreferredSize(new Dimension(w, h));

        // Buttons sit where the old "Enter" was drawn in the picture (positions on a 1280 x 720 grid)
        JButton main;
        if (firstStart) {
            main = new PillButton("Explore with sample data", true);
            place(main, w, h, 94, 516, 314, 52);
            main.addActionListener(e -> { picked[0] = Choice.SAMPLE_DATA; dialog.dispose(); });
            JButton fresh = new PillButton("Start fresh", false);
            place(fresh, w, h, 94, 580, 314, 46);
            fresh.addActionListener(e -> { picked[0] = Choice.START_FRESH; dialog.dispose(); });
            panel.add(fresh);
        } else {
            main = new PillButton("Enter", true);
            place(main, w, h, 94, 545, 314, 56);
            main.addActionListener(e -> { picked[0] = Choice.ENTER; dialog.dispose(); });
        }
        panel.add(main);

        // Close button in the top-right corner (left of the corner flourish): quits SpendWise.
        // Nothing has been changed yet at this point, so there is nothing to save.
        CloseIcon close = new CloseIcon();
        int size = Math.max(28, (int) (w * 34.0 / 1280));
        close.setBounds((int) (w * 1158.0 / 1280), (int) (h * 26.0 / 720), size, size);
        close.setToolTipText("Close SpendWise");
        close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        close.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { System.exit(0); }
            @Override public void mouseEntered(MouseEvent e) { close.hover = true; close.repaint(); }
            @Override public void mouseExited(MouseEvent e) { close.hover = false; close.repaint(); }
        });
        panel.add(close);

        // Esc closes SpendWise, the same as the x button
        JRootPane root = dialog.getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "closeSpendWise");
        root.getActionMap().put("closeSpendWise", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { System.exit(0); }
        });

        dialog.setContentPane(panel);
        dialog.setUndecorated(true);
        dialog.pack();
        dialog.setLocationRelativeTo(null);
        root.setDefaultButton(main);
        dialog.setVisible(true);
        return picked[0];
    }

    private static void place(JComponent c, int w, int h, int x, int y, int width, int height) {
        c.setBounds((int) (w * x / 1280.0), (int) (h * y / 720.0),
                (int) (w * width / 1280.0), (int) (h * height / 720.0));
    }

    /** Rounded storybook button: navy with cream text (main) or cream with navy text. */
    private static final class PillButton extends JButton {
        private final boolean primary;
        private boolean hover;

        PillButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            float arc = h * 0.55f;
            g2.setColor(primary ? (hover ? NAVY_HOVER : NAVY) : (hover ? CREAM_HOVER : CREAM));
            g2.fill(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3, h - 3, arc, arc));
            g2.setColor(GOLD);
            g2.setStroke(new BasicStroke(2.2f));
            g2.draw(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3, h - 3, arc, arc));
            if (primary) {   // thin inner line like the original artwork
                g2.setColor(new Color(214, 190, 140, 150));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(5.5f, 5.5f, w - 11, h - 11, arc - 6, arc - 6));
            }
            g2.setFont(buttonFont(h));
            FontMetrics fm = g2.getFontMetrics();
            String text = getText();
            int tx = (w - fm.stringWidth(text)) / 2;
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(primary ? CREAM : NAVY);
            g2.drawString(text, tx, ty);
            g2.dispose();
        }

        private Font buttonFont(int h) {
            float size = Math.max(13f, h * (primary ? 0.40f : 0.38f));
            String family = isInstalled("Georgia") ? "Georgia" : Font.SERIF;
            Font font = new Font(family, Font.BOLD, Math.round(size));
            // Long labels shrink to fit the button
            FontMetrics fm = getFontMetrics(font);
            while (fm.stringWidth(getText()) > getWidth() - 36 && size > 12f) {
                size -= 1f;
                font = font.deriveFont(size);
                fm = getFontMetrics(font);
            }
            return font;
        }

        private static boolean isInstalled(String family) {
            for (String name : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
                if (name.equalsIgnoreCase(family)) {
                    return true;
                }
            }
            return false;
        }
    }

    /** A small round "x" drawn in the storybook colours (darker when the mouse is over it). */
    private static final class CloseIcon extends JComponent {
        boolean hover;
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int s = Math.min(getWidth(), getHeight());
            g2.setColor(hover ? NAVY : new Color(250, 242, 226, 235));
            g2.fillOval(1, 1, s - 3, s - 3);
            g2.setColor(GOLD);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(1, 1, s - 3, s - 3);
            g2.setColor(hover ? CREAM : NAVY);
            g2.setStroke(new BasicStroke(Math.max(2f, s / 14f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int p = s * 3 / 10;
            g2.drawLine(p, p, s - 2 - p, s - 2 - p);
            g2.drawLine(s - 2 - p, p, p, s - 2 - p);
            g2.dispose();
        }
    }
}
