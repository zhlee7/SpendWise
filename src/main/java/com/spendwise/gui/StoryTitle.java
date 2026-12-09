package com.spendwise.gui;

import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.io.InputStream;
import javax.swing.JLabel;

final class StoryTitle extends JLabel {
    private static final Font FACE = loadFace();

    private static Font loadFace() {
        try (InputStream stream = StoryTitle.class.getResourceAsStream("/fonts/PirataOne-Regular.ttf")) {
            return Font.createFont(Font.TRUETYPE_FONT, stream);
        } catch (Exception ex) {
            return new Font(Font.SERIF, Font.BOLD, 36);
        }
    }

    StoryTitle(String text, float size) {
        super(text);
        setFont(FACE.deriveFont(size * 1.1f));
        setForeground(Color.decode(ThemeManager.isDarkMode() ? "#453958" : "#293E54"));
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        TextLayout line = new TextLayout(getText(), getFont(), g.getFontRenderContext());
        float x = getHorizontalAlignment() == CENTER ? (getWidth() - line.getAdvance()) / 2 : 2;
        float y = (getHeight() + line.getAscent() - line.getDescent()) / 2;
        Shape outline = line.getOutline(AffineTransform.getTranslateInstance(x, y));
        g.setColor(Color.decode(ThemeManager.isDarkMode() ? "#D9C7A1" : "#B99A65"));
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(outline);
        g.setColor(getForeground());
        g.setStroke(new BasicStroke(.35f));
        g.draw(outline);
        g.fill(outline);
        g.dispose();
    }
}
