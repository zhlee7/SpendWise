package com.spendwise.gui;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Shared visual decoration. The frames are drawn inside their bounds, after child components. */
final class AdvisorDecor {
    private static final BufferedImage PAPER = loadPaper();
    private AdvisorDecor() { }

    private static BufferedImage loadPaper() {
        try { return ImageIO.read(AdvisorDecor.class.getResource("/images/wonderland/paper.png")); }
        catch (Exception ex) { return null; }
    }

    public static void paper(Graphics2D g, int w, int h) {
        if (PAPER == null || w <= 0 || h <= 0) return;
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(AdvisorTheme.isDarkMode() ? .07f : .32f));
        g.drawImage(PAPER, 0, 0, w, h, null);
        g.setComposite(old);
    }

    public static JLabel icon(String name, int size) {
        return new JLabel(AdvisorUI.resourceIcon("/images/wonderland/" + name + ".png", size));
    }

    private static Color gold() {
        return Color.decode(AdvisorTheme.isDarkMode() ? "#A1A9C0" : "#A98750");
    }
    private static Color innerGold() {
        return Color.decode(AdvisorTheme.isDarkMode() ? "#7394B7" : "#D4BD8C");
    }

    // Small concave corners recall a bound, engraved book rather than a modern rounded rectangle.
    public static Shape frameShape(int w, int h, double inset, double corner) {
        double l = inset, t = inset, r = w - inset, b = h - inset;
        double c = Math.max(0, Math.min(corner, Math.min(r-l, b-t)/2));
        Path2D p = new Path2D.Double();
        p.moveTo(l+c,t); p.lineTo(r-c,t); p.quadTo(r-c,t+c,r,t+c);
        p.lineTo(r,b-c); p.quadTo(r-c,b-c,r-c,b); p.lineTo(l+c,b);
        p.quadTo(l+c,b-c,l,b-c); p.lineTo(l,t+c); p.quadTo(l+c,t+c,l+c,t);
        p.closePath(); return p;
    }

    public static void cardFrame(Graphics graphics, int w, int h) {
        if (w < 20 || h < 18) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(.9f)); g.setColor(gold());
        g.drawRoundRect(1,1,w-3,h-3,16,16);
        g.dispose();
    }

    public static JPanel frame() {
        JPanel root = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                g.setColor(AdvisorTheme.BACKGROUND);
                g.fillRect(0,0,getWidth(),getHeight());
                paper(g,getWidth(),getHeight());
                g.dispose();
            }
            @Override protected void paintChildren(Graphics graphics) {
                super.paintChildren(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                if (w<50 || h<50) { g.dispose(); return; }
                g.setColor(gold()); g.setStroke(new BasicStroke(1.7f));
                g.draw(frameShape(w,h,3,10));
                g.setColor(innerGold()); g.setStroke(new BasicStroke(1.1f));
                g.draw(frameShape(w,h,8,8));
                for(int i=0;i<4;i++) {
                    Graphics2D c=(Graphics2D)g.create();
                    c.translate(i==1||i==2?w-7:7,i>=2?h-7:7);
                    c.scale(i==1||i==2?-1:1,i>=2?-1:1);
                    c.setColor(gold()); c.setStroke(new BasicStroke(1.05f));
                    Path2D vine=new Path2D.Double();
                    vine.moveTo(0,31); vine.curveTo(12,21,1,12,10,10);
                    vine.curveTo(12,1,21,12,31,0);
                    c.draw(vine);
                    c.drawOval(1,1,9,9);
                    c.drawOval(11,2,9,4); c.drawOval(2,11,4,9);
                    c.drawArc(15,3,14,8,0,250); c.drawArc(3,15,8,14,200,250);
                    c.fillOval(27,1,3,3); c.fillOval(1,27,3,3);
                    c.dispose();
                }
                g.dispose();
            }
        };
        root.setBorder(new EmptyBorder(15,15,15,15));
        root.setOpaque(false);
        return root;
    }

    // A quiet architectural setting for the existing Mr. Wise artwork.
    public static JPanel mascotScene(String expression, int size) {
        java.net.URL resource=AdvisorDecor.class.getResource("/images/mascot/"+MascotManager.getMascotFile(expression));
        ImageIcon portrait=resource==null?null:new ImageIcon(resource);
        JPanel scene = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g=(Graphics2D)graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                int w=getWidth(), h=getHeight();
                if(portrait!=null && portrait.getIconWidth()>0 && portrait.getIconHeight()>0) {
                    double scale=Math.min((double)Math.max(1,w-12)/portrait.getIconWidth(),
                            (double)Math.max(1,h-12)/portrait.getIconHeight());
                    scale=Math.min(scale,(double)size/Math.max(portrait.getIconWidth(),portrait.getIconHeight()));
                    int iw=Math.max(1,(int)Math.round(portrait.getIconWidth()*scale));
                    int ih=Math.max(1,(int)Math.round(portrait.getIconHeight()*scale));
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g.drawImage(portrait.getImage(),(w-iw)/2,(h-ih)/2,iw,ih,null);
                }
                g.dispose();
            }
        };
        scene.setOpaque(false);
        scene.getAccessibleContext().setAccessibleName("Mr. Wise");
        scene.setPreferredSize(new Dimension(size+8,size+8));
        scene.setMinimumSize(new Dimension(100,100));
        return scene;
    }

    /** Match the scroll controls to the book's edges without changing scroll behavior. */
    public static void styleScroll(JScrollPane pane) {
        for (JScrollBar bar : new JScrollBar[]{pane.getVerticalScrollBar(),pane.getHorizontalScrollBar()}) {
            bar.setPreferredSize(bar.getOrientation()==JScrollBar.VERTICAL?new Dimension(12,48):new Dimension(48,12));
            bar.setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
                private JButton noArrow() {
                    JButton b=new JButton();
                    b.setPreferredSize(new Dimension(0,0)); b.setMinimumSize(new Dimension(0,0));
                    b.setMaximumSize(new Dimension(0,0)); return b;
                }
                @Override protected JButton createDecreaseButton(int orientation){return noArrow();}
                @Override protected JButton createIncreaseButton(int orientation){return noArrow();}
                @Override protected void paintTrack(Graphics g,JComponent c,Rectangle r){
                    g.setColor(AdvisorTheme.BACKGROUND);g.fillRect(r.x,r.y,r.width,r.height);
                }
                @Override protected void paintThumb(Graphics graphics,JComponent c,Rectangle r) {
                    if(r.isEmpty()||!c.isEnabled())return;
                    Graphics2D g=(Graphics2D)graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(innerGold());
                    g.fillRoundRect(r.x+2,r.y+2,Math.max(1,r.width-4),Math.max(1,r.height-4),7,7);
                    g.setColor(gold());
                    g.drawRoundRect(r.x+2,r.y+2,Math.max(1,r.width-5),Math.max(1,r.height-5),7,7);
                    g.dispose();
                }
            });
        }
    }

    public static JPanel illustratedHeading(JComponent title, String art, int size) {
        JPanel p=AdvisorUI.panel(new BorderLayout(12,0));
        p.add(title,BorderLayout.CENTER);
        p.add(icon(art,size),BorderLayout.EAST);
        return p;
    }
}
