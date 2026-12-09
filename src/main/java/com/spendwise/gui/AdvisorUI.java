package com.spendwise.gui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.BaseMultiResolutionImage;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicProgressBarUI;
import javax.swing.plaf.basic.BasicSliderUI;

/**
 * Reusable components for all SpendWise pages.
 * @author 24231510-sketch
 */
final class AdvisorUI {

    public static JPanel panel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setOpaque(false);
        return panel;
    }

    // Use this panel as the background of a full page.
    public static JPanel pageBackground(LayoutManager layout) {
        JPanel panel = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, AdvisorTheme.BACKGROUND,
                        Math.max(1, getWidth()), Math.max(1, getHeight()), AdvisorTheme.pageBottom()));
                g2.fillRect(0, 0, getWidth(), getHeight());
                AdvisorDecor.paper(g2, getWidth(), getHeight());
                g2.dispose();
            }
        };
        panel.setBackground(AdvisorTheme.BACKGROUND);
        return panel;
    }

    public static JPanel card(LayoutManager layout) {
        return card(layout, AdvisorTheme.CARD);
    }

    public static JPanel card(LayoutManager layout, Color color) {
        JPanel panel = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                if (!AdvisorTheme.isDarkMode() && getBackground().equals(AdvisorTheme.CARD)) {
                    g2.setPaint(new GradientPaint(0, 0, getBackground(),
                            0, Math.max(1, getHeight()), AdvisorTheme.cardBottom()));
                } else {
                    g2.setColor(getBackground());
                }
                g2.clip(new java.awt.geom.RoundRectangle2D.Double(1,1,getWidth()-2,getHeight()-2,16,16));
                g2.fillRect(0, 0, getWidth(), getHeight());
                AdvisorDecor.paper(g2, getWidth(), getHeight());
                g2.dispose();
            }
            @Override protected void paintChildren(Graphics g) {
                super.paintChildren(g);
                AdvisorDecor.cardFrame(g,getWidth(),getHeight());
            }
        };
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setOpaque(false);
        panel.setBackground(color);
        panel.setBorder(new EmptyBorder(18, 18, 18, 18));
        return panel;
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    /** Keep exact monetary values visible in narrow summary cards. */
    public static JLabel fitNumber(String text, Font font, Color color) {
        JLabel label = new JLabel(text) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g=(Graphics2D)graphics.create();
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                Insets in=getInsets();
                int available=Math.max(1,getWidth()-in.left-in.right);
                Font f=getFont();
                int actual=g.getFontMetrics(f).stringWidth(getText());
                if (actual>available) f=f.deriveFont(Math.max(10f,f.getSize2D()*available/actual));
                g.setFont(f); g.setColor(getForeground());
                FontMetrics fm=g.getFontMetrics();
                g.drawString(getText(),in.left,(getHeight()-fm.getHeight())/2+fm.getAscent());
                g.dispose();
            }
        };
        label.setFont(font); label.setForeground(color); label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMinimumSize(new Dimension(45,label.getPreferredSize().height));
        label.setToolTipText(text);
        return label;
    }

    public static JLabel heading(String text) {
        return label(text, AdvisorTheme.HEADING, AdvisorTheme.TEXT);
    }

    public static JLabel caption(String text) {
        return label(text, AdvisorTheme.SMALL, AdvisorTheme.MUTED);
    }

    public static JButton button(String text) {
        return button(text, AdvisorTheme.isDarkMode() ? AdvisorTheme.PRIMARY : Color.decode("#435F76"), Color.WHITE);
    }

    public static JButton button(String text, Color background, Color foreground) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                Color color = getBackground();
                if (!isEnabled()) {
                    color = new Color(75, 91, 110);
                } else if (getModel().isPressed()) {
                    color = color.darker();
                } else if (getModel().isRollover()) {
                    color = mix(color, AdvisorTheme.ACCENT, 0.18);
                }
                int w = getWidth(), h = getHeight();
                if (w < 2 || h < 2) { g2.dispose(); return; }
                java.awt.Shape shape = new java.awt.geom.RoundRectangle2D.Double(
                        0.5, 0.5, w - 1, h - 1, 14, 14);
                // Unselected navigation stays quiet until the pointer is over it.
                boolean quiet = Boolean.FALSE.equals(getClientProperty("navigationSelected"))
                        && !getModel().isRollover() && !getModel().isPressed() && isEnabled();
                if (quiet) {
                    if (hasFocus()) {
                        g2.setColor(AdvisorTheme.SECONDARY);
                        g2.drawRoundRect(2, 2, w - 5, h - 5, 10, 10);
                    }
                    g2.dispose();
                    super.paintComponent(g);
                    return;
                }
                g2.setColor(color);
                g2.fill(shape);
                g2.setColor(AdvisorTheme.BORDER);
                g2.draw(shape);
                if (hasFocus()) {
                    g2.setColor(AdvisorTheme.SECONDARY);
                    g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 10, 10);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFont(AdvisorTheme.BODY);
        button.setRolloverEnabled(true);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(11, 16, 11, 16));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    // Compact navigation button; the caller controls the selected page.
    public static JButton navigationButton(String text, Icon icon, boolean selected) {
        JButton button = button(text, selected ? AdvisorTheme.PRIMARY : AdvisorTheme.SIDEBAR,
                selected ? Color.WHITE : AdvisorTheme.ACCENT);
        button.putClientProperty("navigationSelected", selected);
        button.setIcon(icon);
        button.setIconTextGap(10);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setPreferredSize(new Dimension(176, 46));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        return button;
    }

    public static void setNavigationSelected(JButton button, boolean selected) {
        button.putClientProperty("navigationSelected", selected);
        button.setBackground(selected ? AdvisorTheme.PRIMARY : AdvisorTheme.SIDEBAR);
        button.setForeground(selected ? Color.WHITE : AdvisorTheme.ACCENT);
        button.repaint();
    }

    private static Color mix(Color a, Color b, double amount) {
        return new Color((int) (a.getRed() * (1 - amount) + b.getRed() * amount),
                (int) (a.getGreen() * (1 - amount) + b.getGreen() * amount),
                (int) (a.getBlue() * (1 - amount) + b.getBlue() * amount));
    }

    public static JTextField input(String text, int columns) {
        JTextField field = new JTextField(text, columns);
        field.setFont(AdvisorTheme.BODY);
        field.setForeground(AdvisorTheme.TEXT);
        field.setCaretColor(AdvisorTheme.TEXT);
        field.setBackground(AdvisorTheme.CARD);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AdvisorTheme.BORDER),
                new EmptyBorder(9, 10, 9, 10)));
        return field;
    }

    // Clamp the visual bar only; display the real percentage separately.
    public static JProgressBar progress(double percentage, Color color) {
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setUI(new BasicProgressBarUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int w = c.getWidth(), h = c.getHeight();
                if (w < 2 || h < 2) { g2.dispose(); return; }
                java.awt.Shape track = new java.awt.geom.RoundRectangle2D.Double(
                        0.5, 0.5, w - 1, h - 1, h, h);
                g2.setColor(Color.decode(AdvisorTheme.isDarkMode() ? "#DCE3ED" : "#EDE5D5"));
                g2.fill(track);
                int fill = (int) Math.round((w - 2) * bar.getPercentComplete());
                if (fill > 0) {
                    g2.setColor(c.getForeground());
                    g2.fillRoundRect(1, 2, fill, Math.max(1, h - 4), 4, 4);

                }
                g2.setColor(AdvisorTheme.BORDER);
                g2.draw(track);
                g2.dispose();
            }
        });
        bar.setValue(Double.isFinite(percentage)
                ? (int) Math.round(Math.max(0, Math.min(100, percentage))) : 0);
        bar.setForeground(color);
        bar.setBackground(AdvisorTheme.BORDER);
        bar.setBorderPainted(false);
        bar.setOpaque(false);
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        bar.setPreferredSize(new Dimension(100, 14));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 14));
        return bar;
    }

    // Keep the standard slider behaviour and paint a crystal track and thumb.
    public static JSlider glassSlider(int min, int max, int value) {
        JSlider slider = new JSlider(min, max, value);
        slider.setOpaque(false);
        slider.setAlignmentX(Component.LEFT_ALIGNMENT);
        slider.setPreferredSize(new Dimension(180, 30));
        slider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        slider.setUI(new BasicSliderUI(slider) {
            @Override protected Dimension getThumbSize() {
                return new Dimension(20, 20);
            }
            @Override public void paintTrack(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int x = trackRect.x, y = trackRect.y + trackRect.height / 2 - 4;
                int w = trackRect.width;
                if (w <= 0) { g2.dispose(); return; }
                g2.setColor(AdvisorTheme.BORDER);
                g2.fillRoundRect(x, y, w, 8, 8, 8);
                int fill = Math.max(0, Math.min(w, thumbRect.x + thumbRect.width / 2 - x));
                g2.setPaint(new GradientPaint(x, y, Color.decode("#D4B879"), x, y+8, Color.decode("#A1834D")));
                g2.fillRoundRect(x, y, fill, 8, 8, 8);
                g2.dispose();
            }
            @Override public void paintThumb(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int x = thumbRect.x, y = thumbRect.y, w = thumbRect.width-1, h = thumbRect.height-1;
                g2.setPaint(new GradientPaint(x, y, Color.decode("#FFF6D8"), x+w, y+h, Color.decode("#B59050")));
                g2.fillOval(x, y, w, h);
                g2.setColor(Color.decode("#795B30"));
                g2.drawOval(x, y, w, h);
                g2.drawOval(x+3,y+3,w-6,h-6);
                g2.drawLine(x+w/2,y+h/2,x+w/2,y+5);
                g2.drawLine(x+w/2,y+h/2,x+w-5,y+h/2);
                g2.dispose();
            }
        });
        return slider;
    }

    // Status text and a coloured dot remain readable without relying on colour alone.
    public static JLabel status(String text) {
        JLabel label = new JLabel("\u25CF  " + text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setFont(AdvisorTheme.SMALL.deriveFont(Font.BOLD));
        label.setForeground(AdvisorTheme.statusColor(text));
        label.setBackground(AdvisorTheme.statusBackground(text));
        label.setBorder(new EmptyBorder(5, 10, 5, 10));
        return label;
    }

    // Gradient surface with a restrained ocean-wave texture.
    public static JPanel oceanCard(LayoutManager layout) {
        JPanel panel = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                g2.clip(AdvisorDecor.frameShape(w,h,1,8));
                g2.setPaint(new GradientPaint(0, 0,
                        AdvisorTheme.isDarkMode() ? AdvisorTheme.PRIMARY : Color.decode("#DCE8EF"),
                        Math.max(1,w), Math.max(1,h), AdvisorTheme.isDarkMode()
                        ? Color.decode("#2A5D85") : Color.decode("#C3D6E4")));
                g2.fillRect(0, 0, w, h);
                AdvisorDecor.paper(g2, w, h);
                g2.dispose();
            }
            @Override protected void paintChildren(Graphics g) {
                super.paintChildren(g);
                AdvisorDecor.cardFrame(g,getWidth(),getHeight());
            }
        };
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(24, 24, 24, 24));
        return panel;
    }

    // Load the original logo and provide sharper versions for HiDPI screens.
    public static JLabel brandLogo(int size) {
        ImageIcon icon = resourceIcon(AdvisorTheme.isDarkMode() ? "/images/spendwise-logo.png" : "/images/spendwise-logo.png", size);
        return icon == null ? label("SpendWise.", AdvisorTheme.TITLE, Color.WHITE)
                : new JLabel(icon);
    }

    // Share the tested HiDPI scaling with all transparent PNG resources.
    public static ImageIcon resourceIcon(String path, int size) {
        java.net.URL resource = AdvisorUI.class.getResource(path);
        if (resource == null || size <= 0) return null;
        Image image = new ImageIcon(resource).getImage();
        int width = image.getWidth(null);
        int height = image.getHeight(null);
        if (width <= 0 || height <= 0) return null;
        double scale = (double) size / Math.max(width, height);
        int w = Math.max(1, (int) Math.round(width * scale));
        int h = Math.max(1, (int) Math.round(height * scale));

        Image logo = new BaseMultiResolutionImage(
                scaleLogo(image, w, h),
                scaleLogo(image, (int) Math.ceil(w * 1.25), (int) Math.ceil(h * 1.25)),
                scaleLogo(image, (int) Math.ceil(w * 1.5), (int) Math.ceil(h * 1.5)),
                scaleLogo(image, w * 2, h * 2));
        return new ImageIcon(logo);
    }

    // Downscale in stages to preserve detail and the transparent background.
    private static BufferedImage scaleLogo(Image image, int width, int height) {
        Image current = image;
        int w = image.getWidth(null);
        int h = image.getHeight(null);
        BufferedImage result;
        do {
            w = Math.max(width, w / 2);
            h = Math.max(height, h / 2);
            result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = result.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            g2.drawImage(current, 0, 0, w, h, null);
            g2.dispose();
            current = result;
        } while (w != width || h != height);
        return result;
    }
}