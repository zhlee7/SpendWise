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
    private static final int BUTTON_HEIGHT = 41;
    private final String[] pages;
    private final JButton[] buttons;
    private final JPanel footer;

    public SidebarPanel(String[] pages, String selectedPage,
            ActionListener navigate, ActionListener changeTheme) {
        super(new BorderLayout(0, 6));
        this.pages = pages.clone();
        buttons = new JButton[pages.length];
        setBackground(ThemeManager.isDarkMode() ? ThemeManager.SIDEBAR : Color.decode("#F3EBD8"));
        setPreferredSize(new Dimension(WIDTH, 0));
        setBorder(new EmptyBorder(13, 14, 10, 14));

        JPanel menu = UIComponents.panel(null);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.add(brand());
        menu.add(Box.createVerticalStrut(9));
        menu.add(separator());
        menu.add(Box.createVerticalStrut(7));
        menu.add(section("WORKSPACE"));
        menu.add(Box.createVerticalStrut(8));
        for (int i = 0; i < pages.length; i++) {
            if (!pages[i].equals("Settings")) {
                addPage(menu, i, navigate);
            }
        }
        menu.add(Box.createVerticalStrut(10));
        menu.add(separator());
        menu.add(Box.createVerticalStrut(7));
        menu.add(section("PREFERENCES"));
        menu.add(Box.createVerticalStrut(8));
        for (int i = 0; i < pages.length; i++) {
            if (pages[i].equals("Settings")) {
                addPage(menu, i, navigate);
            }
        }
        JButton mode = UIComponents.navigationButton(
                ThemeManager.isDarkMode() ? "Return to Wonderland" : "Enter Looking Glass",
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
        WonderlandDecor.styleScroll(scroll);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        footer = UIComponents.panel(null);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        JPanel vignette=UIComponents.panel(new FlowLayout(FlowLayout.CENTER,0,0));
        vignette.add(WonderlandDecor.icon(ThemeManager.isDarkMode() ? "books" : "door", 126));
        vignette.setMaximumSize(new Dimension(Integer.MAX_VALUE,126));
        
        footer.add(vignette);
        footer.add(separator());
        footer.add(Box.createVerticalStrut(10));
        footer.add(UIComponents.label("Don't just track your money.",
                ThemeManager.SMALL.deriveFont(11f), secondaryText()));
        footer.add(UIComponents.label("See how far it can take you.",
                ThemeManager.SMALL.deriveFont(11f), primaryText()));
        add(footer, BorderLayout.SOUTH);
    }

    @Override public void doLayout() {
        // The illustration is optional; navigation must remain accessible on short screens.
        if(footer!=null) footer.setVisible(getHeight()>=650);
        super.doLayout();
    }

    private Color primaryText() {
        return ThemeManager.isDarkMode() ? ThemeManager.TEXT : ThemeManager.TEXT;
    }

    private Color secondaryText() {
        return ThemeManager.isDarkMode() ? ThemeManager.MUTED : ThemeManager.MUTED;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D p = (Graphics2D) g.create();
        p.setPaint(new GradientPaint(0, 0, Color.decode(ThemeManager.isDarkMode() ? "#D1D9F0" : "#F5EEDC"),
                Math.max(1, getWidth()), Math.max(1, getHeight()), Color.decode(ThemeManager.isDarkMode() ? "#D1D9F0" : "#F0E6D1")));
        p.fillRect(0, 0, getWidth(), getHeight());
        WonderlandDecor.paper(p,getWidth(),getHeight());
        UIComponents.frostedSurface(p,getWidth(),getHeight(),false);
        if (footer != null && footer.isVisible()) {
            WonderlandDecor.edgeFlowers(p, 0, footer.getY() + 105, 100, 145, false);
        }
        p.setColor(ThemeManager.BORDER);
        p.drawLine(getWidth()-2,0,getWidth()-2,getHeight());
        p.drawLine(getWidth()-5,0,getWidth()-5,getHeight());
        p.dispose();
    }

    private Icon sidebarIcon(String name) {
        String path = "/images/wonderland/navigation/" + name + ".png";
        return ThemeManager.isDarkMode() ? UIComponents.crystalIcon(path, 29)
                : UIComponents.resourceIcon(path, 29);
    }

    private JPanel brand() {
        JPanel header = UIComponents.panel(new BorderLayout());
        header.add(UIComponents.brandLogo(202), BorderLayout.CENTER);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 85));
        return header;
    }

    private JLabel section(String text) {
        return UIComponents.label(text, ThemeManager.SMALL.deriveFont(10f), secondaryText());
    }

    private JSeparator separator() {
        JSeparator line = new JSeparator();
        line.setForeground(ThemeManager.isDarkMode() ? ThemeManager.BORDER : Color.decode("#B89A60"));
        line.setBackground(line.getForeground());
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        return line;
    }

    private void addPage(JPanel menu, int index, ActionListener navigate) {
        JButton button = UIComponents.navigationButton(pages[index], sidebarIcon(pages[index]), false);
        button.setActionCommand(pages[index]);
        button.addActionListener(navigate);
        sizeButton(button);
        buttons[index] = button;
        menu.add(button);
        menu.add(Box.createVerticalStrut(4));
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
        button.setBackground(Color.decode(selected ? (ThemeManager.isDarkMode() ? "#7864AC" : "#354E68") :
                ThemeManager.isDarkMode() ? "#D1D9F0" : "#F3EBD8"));
        button.setForeground(selected ? Color.WHITE : ThemeManager.TEXT);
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
