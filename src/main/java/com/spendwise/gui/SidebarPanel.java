/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.gui;

import java.awt.*;
import java.awt.event.ActionListener;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Shared navigation sidebar for the SpendWise window.
 * @author 24231510-sketch
 */
public class SidebarPanel extends JPanel {
    private static final int WIDTH = 240;
    private static final int BUTTON_HEIGHT = 44;
    private final String[] pages;
    private final JButton[] buttons;

    public SidebarPanel(String[] pages, String selectedPage,
            ActionListener navigate, ActionListener changeTheme) {
        super(new BorderLayout(0, 12));
        this.pages = pages.clone();
        buttons = new JButton[pages.length];
        setBackground(ThemeManager.isDarkMode() ? ThemeManager.SIDEBAR : Color.decode("#D5EAF9"));
        setPreferredSize(new Dimension(WIDTH, 0));
        setBorder(new EmptyBorder(18, 16, 16, 16));

        JPanel menu = UIComponents.panel(null);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.add(brand());
        menu.add(Box.createVerticalStrut(20));
        menu.add(separator());
        menu.add(Box.createVerticalStrut(12));
        menu.add(section("WORKSPACE"));
        menu.add(Box.createVerticalStrut(8));
        for (int i = 0; i < pages.length; i++) {
            if (!pages[i].equals("Settings")) {
                addPage(menu, i, navigate);
            }
        }
        menu.add(Box.createVerticalStrut(10));
        menu.add(separator());
        menu.add(Box.createVerticalStrut(12));
        menu.add(section("PREFERENCES"));
        menu.add(Box.createVerticalStrut(8));
        for (int i = 0; i < pages.length; i++) {
            if (pages[i].equals("Settings")) {
                addPage(menu, i, navigate);
            }
        }
        JButton mode = UIComponents.navigationButton(
                ThemeManager.isDarkMode() ? "Switch to Light" : "Switch to Dark",
                new NavIcon(ThemeManager.isDarkMode() ? "Sun" : "Moon"), false);
        styleButton(mode, false);
        sizeButton(mode);
        mode.addActionListener(changeTheme);
        menu.add(mode);
        setSelectedPage(selectedPage);

        // Keep navigation accessible on shorter laptop screens.
        JPanel top = UIComponents.panel(new BorderLayout());
        top.add(menu, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(top);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        JPanel footer = UIComponents.panel(null);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.add(separator());
        footer.add(Box.createVerticalStrut(10));
        footer.add(UIComponents.label("Don't just track your money.",
                ThemeManager.SMALL.deriveFont(11f), secondaryText()));
        footer.add(UIComponents.label("See how far it can take you.",
                ThemeManager.SMALL.deriveFont(11f), primaryText()));
        add(footer, BorderLayout.SOUTH);
    }

    private Color primaryText() {
        return ThemeManager.isDarkMode() ? Color.WHITE : ThemeManager.TEXT;
    }

    private Color secondaryText() {
        return ThemeManager.isDarkMode() ? ThemeManager.SOFT_BLUE : ThemeManager.MUTED;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (!ThemeManager.isDarkMode()) {
            Graphics2D p = (Graphics2D) g.create();
            p.setPaint(new GradientPaint(0, 0, Color.decode("#EFF9FF"),
                    Math.max(1, getWidth()), Math.max(1, getHeight()), Color.decode("#B4D5EF")));
            p.fillRect(0, 0, getWidth(), getHeight());
            p.setColor(Color.decode("#95BAD9"));
            p.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
            p.dispose();
        }
    }

    private JPanel brand() {
        JPanel header = UIComponents.panel(new BorderLayout(9, 0));
        JLabel logo = UIComponents.brandLogo(85);
        header.add(logo, BorderLayout.WEST);
        // The logo already contains the wordmark; repeat it only as a readable title.
        JPanel text = UIComponents.panel(new GridBagLayout());
        JPanel lines = UIComponents.panel(null);
        lines.setLayout(new BoxLayout(lines, BoxLayout.Y_AXIS));
        lines.add(UIComponents.label("SpendWise", ThemeManager.HEADING.deriveFont(16f), primaryText()));
        lines.add(Box.createVerticalStrut(3));
        lines.add(UIComponents.label("Personal Finance", ThemeManager.SMALL.deriveFont(10f), secondaryText()));
        GridBagConstraints c = new GridBagConstraints();
        c.weightx = 1;
        c.anchor = GridBagConstraints.WEST;
        text.add(lines, c);
        header.add(text, BorderLayout.CENTER);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 85));
        return header;
    }

    private JLabel section(String text) {
        return UIComponents.label(text, ThemeManager.SMALL.deriveFont(10f), secondaryText());
    }

    private JSeparator separator() {
        JSeparator line = new JSeparator();
        line.setForeground(ThemeManager.isDarkMode() ? new Color(41, 65, 91) : Color.decode("#A2C4DF"));
        line.setBackground(line.getForeground());
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        return line;
    }

    private void addPage(JPanel menu, int index, ActionListener navigate) {
        JButton button = UIComponents.navigationButton(pages[index], new NavIcon(pages[index]), false);
        button.setActionCommand(pages[index]);
        button.addActionListener(navigate);
        sizeButton(button);
        buttons[index] = button;
        menu.add(button);
        menu.add(Box.createVerticalStrut(7));
    }

    private void sizeButton(JButton button) {
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setPreferredSize(new Dimension(WIDTH - 32, BUTTON_HEIGHT));
        button.setMinimumSize(new Dimension(0, BUTTON_HEIGHT));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, BUTTON_HEIGHT));
        button.setBorder(new EmptyBorder(8, 13, 8, 10));
        button.setFont(ThemeManager.NAVIGATION);
    }

    private void styleButton(JButton button, boolean selected) {
        UIComponents.setNavigationSelected(button, selected);
        button.setBackground(Color.decode(selected ? "#315D97" :
                ThemeManager.isDarkMode() ? "#10243D" : "#C6E2F5"));
        button.setForeground(selected ? Color.WHITE :
                ThemeManager.isDarkMode() ? ThemeManager.ACCENT : Color.decode("#123454"));
    }

    public void setSelectedPage(String page) {
        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i] != null) {
                styleButton(buttons[i], pages[i].equals(page));
            }
        }
    }

    // Draw simple line icons without external image files or libraries.
    private static class NavIcon implements Icon {
        private final String page;
        NavIcon(String page) { this.page = page; }
        public int getIconWidth() { return 18; }
        public int getIconHeight() { return 18; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D p = (Graphics2D) g.create();
            p.translate(x, y);
            p.setColor(c.getForeground());
            p.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            switch (page) {
                case "Overview":
                    for (int r = 0; r < 2; r++) {
                        for (int col = 0; col < 2; col++) p.drawRoundRect(1 + col * 9, 1 + r * 9, 6, 6, 2, 2);
                    }
                    break;
                case "Transactions":
                    p.drawPolyline(new int[]{1,16,12}, new int[]{5,5,1}, 3);
                    p.drawPolyline(new int[]{16,1,5}, new int[]{13,13,17}, 3);
                    break;
                case "Budgets":
                    p.drawRoundRect(1, 3, 15, 12, 4, 4);
                    p.drawRoundRect(10, 7, 7, 5, 2, 2);
                    break;
                case "Savings":
                    p.drawOval(2, 2, 14, 14);
                    p.drawLine(9, 5, 9, 13);
                    p.drawArc(6, 5, 6, 4, 0, 270);
                    p.drawArc(6, 9, 6, 4, 180, 270);
                    break;
                case "Purchase Advisor":
                    p.drawRoundRect(2, 5, 14, 12, 3, 3);
                    p.drawArc(5, 0, 8, 9, 0, 180);
                    break;
                case "Reports":
                    p.drawPolyline(new int[]{2,2,17}, new int[]{1,16,16}, 3);
                    p.drawPolyline(new int[]{5,9,12,17}, new int[]{12,7,10,2}, 4);
                    break;
                case "Sun":
                    p.drawOval(5, 5, 8, 8);
                    p.drawLine(9, 0, 9, 3); p.drawLine(9, 15, 9, 17);
                    p.drawLine(0, 9, 3, 9); p.drawLine(15, 9, 17, 9);
                    break;
                case "Moon":
                    p.drawArc(2, 1, 14, 15, 75, 245);
                    p.drawArc(8, 0, 10, 11, 100, 190);
                    break;
                default:
                    p.drawOval(2, 2, 14, 14);
                    p.drawOval(6, 6, 6, 6);
                    p.drawLine(9, 0, 9, 2); p.drawLine(9, 16, 9, 18);
                    p.drawLine(0, 9, 2, 9); p.drawLine(16, 9, 18, 9);
                    break;
            }
            p.dispose();
        }
    }
}
