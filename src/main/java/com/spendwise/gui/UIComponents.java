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
public class UIComponents {

    // Soft reflected light and fine-grain texture, painted behind the content.
    private static final BufferedImage FROST = makeFrost();

    private static BufferedImage makeFrost() {
        BufferedImage tile = new BufferedImage(96, 96, BufferedImage.TYPE_INT_ARGB);
        java.util.Random random = new java.util.Random(21);
        for (int y = 0; y < tile.getHeight(); y++) {
            for (int x = 0; x < tile.getWidth(); x++) {
                int alpha = random.nextInt(13);
                int rgb = random.nextBoolean() ? 0xFFFFFF : 0x68617D;
                tile.setRGB(x, y, (alpha << 24) | rgb);
            }
        }
        return tile;
    }

    public static void frostedSurface(Graphics2D g, int w, int h, boolean rim) {
        if (!ThemeManager.isDarkMode() || w < 4 || h < 4) return;
        Graphics2D p = (Graphics2D) g.create();
        float radius = Math.max(w, h) * .70f;
        p.setPaint(new RadialGradientPaint(w * .14f, h * .08f, radius,
                new float[]{0f, 1f}, new Color[]{new Color(255,255,255,85), new Color(255,255,255,0)}));
        p.fillRect(0,0,w,h);
        p.setPaint(new RadialGradientPaint(w * .91f, h * .88f, radius,
                new float[]{0f, 1f}, new Color[]{new Color(240,209,239,52), new Color(240,209,239,0)}));
        p.fillRect(0,0,w,h);
        p.setPaint(new TexturePaint(FROST, new Rectangle(0,0,96,96)));
        p.fillRect(0,0,w,h);
        if (rim) {
            p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            p.setColor(new Color(255,255,255,175));
            p.setStroke(new BasicStroke(1.4f));
            p.drawRoundRect(2,2,w-5,h-5,15,15);
        }
        p.dispose();
    }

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
                g2.setPaint(new GradientPaint(0, 0, ThemeManager.BACKGROUND,
                        Math.max(1, getWidth()), Math.max(1, getHeight()), ThemeManager.pageBottom()));
                g2.fillRect(0, 0, getWidth(), getHeight());
                WonderlandDecor.paper(g2, getWidth(), getHeight());
                frostedSurface(g2, getWidth(), getHeight(), false);
                g2.dispose();
            }
        };
        panel.setBackground(ThemeManager.BACKGROUND);
        return panel;
    }

    public static JPanel card(LayoutManager layout) {
        return card(layout, ThemeManager.CARD);
    }

    public static JPanel card(LayoutManager layout, Color color) {
        return card(layout, color, .43f);
    }

    public static JPanel card(LayoutManager layout, Color color, float opacity) {
        JPanel panel = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                if (!ThemeManager.isDarkMode()) g2.setComposite(AlphaComposite.SrcOver.derive(opacity));
                g2.clip(new java.awt.geom.RoundRectangle2D.Double(1,1,getWidth()-2,getHeight()-2,16,16));
                g2.fillRect(0, 0, getWidth(), getHeight());
                frostedSurface(g2, getWidth(), getHeight(), true);
                g2.dispose();
            }
            @Override protected void paintChildren(Graphics g) {
                super.paintChildren(g);
                WonderlandDecor.cardFrame(g,getWidth(),getHeight());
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
        return label(text, ThemeManager.HEADING, ThemeManager.TEXT);
    }

    public static JLabel caption(String text) {
        return label(text, ThemeManager.SMALL, ThemeManager.MUTED);
    }

    public static JButton button(String text) {
        return button(text, ThemeManager.isDarkMode() ? ThemeManager.PRIMARY : Color.decode("#354E68"), Color.WHITE);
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
                    color = mix(color, ThemeManager.ACCENT, 0.18);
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
                        g2.setColor(ThemeManager.SECONDARY);
                        g2.drawRoundRect(2, 2, w - 5, h - 5, 10, 10);
                    }
                    g2.dispose();
                    super.paintComponent(g);
                    return;
                }
                g2.setColor(color);
                g2.fill(shape);
                g2.setColor(ThemeManager.BORDER);
                g2.draw(shape);
                if (hasFocus()) {
                    g2.setColor(ThemeManager.SECONDARY);
                    g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 10, 10);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFont(ThemeManager.BODY);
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
        JButton button = button(text, selected ? ThemeManager.PRIMARY : ThemeManager.SIDEBAR,
                selected ? Color.WHITE : ThemeManager.ACCENT);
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
        button.setBackground(selected ? ThemeManager.PRIMARY : ThemeManager.SIDEBAR);
        button.setForeground(selected ? Color.WHITE : ThemeManager.ACCENT);
        button.repaint();
    }

    private static Color mix(Color a, Color b, double amount) {
        return new Color((int) (a.getRed() * (1 - amount) + b.getRed() * amount),
                (int) (a.getGreen() * (1 - amount) + b.getGreen() * amount),
                (int) (a.getBlue() * (1 - amount) + b.getBlue() * amount));
    }

    public static JTextField input(String text, int columns) {
        JTextField field = new JTextField(text, columns);
        field.setFont(ThemeManager.BODY);
        field.setForeground(ThemeManager.TEXT);
        field.setCaretColor(ThemeManager.TEXT);
        field.setBackground(ThemeManager.CARD);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.BORDER),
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
                g2.setColor(Color.decode(ThemeManager.isDarkMode() ? "#E9E1F6" : "#EDE5D5"));
                if (!ThemeManager.isDarkMode()) g2.setComposite(AlphaComposite.SrcOver.derive(.42f));
                g2.fill(track);
                g2.setComposite(AlphaComposite.SrcOver);
                int fill = (int) Math.round((w - 2) * bar.getPercentComplete());
                if (fill > 0) {
                    g2.setColor(c.getForeground());
                    g2.fillRoundRect(1, 2, fill, Math.max(1, h - 4), 4, 4);

                }
                g2.setColor(ThemeManager.BORDER);
                g2.draw(track);
                g2.dispose();
            }
        });
        bar.setValue(Double.isFinite(percentage)
                ? (int) Math.round(Math.max(0, Math.min(100, percentage))) : 0);
        bar.setForeground(color);
        bar.setBackground(ThemeManager.BORDER);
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
                g2.setColor(ThemeManager.BORDER);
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
        label.setFont(ThemeManager.SMALL.deriveFont(Font.BOLD));
        label.setForeground(ThemeManager.statusColor(text));
        label.setBackground(ThemeManager.statusBackground(text));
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
                g2.clip(new java.awt.geom.RoundRectangle2D.Double(1,1,w-2,h-2,16,16));
                if (ThemeManager.isDarkMode()) {
                    g2.setPaint(new GradientPaint(0, 0, Color.decode("#B1A7D8"),
                            Math.max(1,w), Math.max(1,h), Color.decode("#9CB6DE")));
                } else {
                    g2.setColor(Color.decode("#C8D9EB"));
                    g2.setComposite(AlphaComposite.SrcOver.derive(.52f));
                }
                g2.fillRect(0, 0, w, h);
                frostedSurface(g2, w, h, true);
                g2.dispose();
            }
            @Override protected void paintChildren(Graphics g) {
                super.paintChildren(g);
                WonderlandDecor.cardFrame(g,getWidth(),getHeight());
            }
        };
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(24, 24, 24, 24));
        return panel;
    }

    // Load the original logo and provide sharper versions for HiDPI screens.
    public static JLabel brandLogo(int size) {
        ImageIcon icon = resourceIcon("/images/spendwise-logo.png", size);
        return icon == null ? label("SpendWise.", ThemeManager.TITLE, Color.WHITE)
                : new JLabel(icon);
    }

    // Share the tested HiDPI scaling with all transparent PNG resources.
    public static ImageIcon resourceIcon(String path, int size) {
        java.net.URL resource = UIComponents.class.getResource(path);
        if (resource == null || size <= 0) return null;
        Image image = new ImageIcon(resource).getImage();
        int width = image.getWidth(null);
        int height = image.getHeight(null);
        if (width <= 0 || height <= 0) return null;
        // Same crop as the Looking Glass icons: these two images contain
        // a sliver of an adjacent illustration on the left.
        if (!path.contains("/navigation/") && width > 54
                && (path.endsWith("/Transactions.png") || path.endsWith("/Budgets.png"))) {
            BufferedImage copy = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = copy.createGraphics();
            g.drawImage(image, 0, 0, null);
            g.dispose();
            image = copy.getSubimage(54, 0, width - 54, height);
        }
        return scaledIcon(image, size);
    }

    static ImageIcon crystalIcon(String path, int size) {
        java.net.URL resource = UIComponents.class.getResource(path);
        if (resource == null || size <= 0) return null;
        Image original = new ImageIcon(resource).getImage();
        BufferedImage crystal = CrystalIcons.tint(original, path);
        return scaledIcon(crystal, size);
    }

    private static ImageIcon scaledIcon(Image image, int size) {
        int width = image.getWidth(null), height = image.getHeight(null);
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