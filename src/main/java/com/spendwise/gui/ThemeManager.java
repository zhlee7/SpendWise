package com.spendwise.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;

/**
 * Shared Daylight and Midnight Wonderland palettes.
 * @author 24231510-sketch
 */
public class ThemeManager {
    public static Color SIDEBAR = Color.decode("#303D43");
    public static Color PRIMARY = Color.decode("#354E68");
    public static Color SECONDARY = Color.decode("#57758C");
    public static Color SOFT_BLUE = Color.decode("#A3B2C4");
    public static Color ACCENT = Color.decode("#E8D9B7");
    public static Color BACKGROUND = Color.decode("#F5EEDC");
    public static Color CARD = Color.decode("#FFFBF5");
    public static Color TEXT = Color.decode("#3F3023");
    public static Color MUTED = Color.decode("#756451");
    public static Color BORDER = Color.decode("#C8BAA3");
    public static Color SUCCESS = Color.decode("#52754F");
    public static final Color WARNING = Color.decode("#B58A42");
    public static final Color DANGER = Color.decode("#B97470");

    public static Color WARNING_TEXT = Color.decode("#A64624");
    public static Color DANGER_TEXT = Color.decode("#A7223C");
    public static Color WARNING_BG = Color.decode("#FFF0E8");
    public static Color DANGER_BG = Color.decode("#FDE9ED");
    public static Color SUCCESS_BG = Color.decode("#E5F4F0");

    private static boolean darkMode = false;

    // Set the palette before creating or rebuilding page components.
    public static void setDarkMode(boolean dark) {
        darkMode = dark;
        AdvisorTheme.setDarkMode(dark);
        SIDEBAR = Color.decode(dark ? "#D1D9F0" : "#303D43");
        PRIMARY = Color.decode(dark ? "#7864AC" : "#354E68");
        SECONDARY = Color.decode(dark ? "#66588F" : "#57758C");
        SOFT_BLUE = Color.decode(dark ? "#91AEDB" : "#A3B2C4");
        ACCENT = Color.decode(dark ? "#F4E5F3" : "#E8D9B7");

        BACKGROUND = Color.decode(dark ? "#E5DFF2" : "#F5EEDC");
        CARD = Color.decode(dark ? "#FBF9FF" : "#FFFBF5");
        TEXT = Color.decode(dark ? "#393252" : "#3F3023");
        MUTED = Color.decode(dark ? "#59516D" : "#756451");
        BORDER = Color.decode(dark ? "#A79BC6" : "#C8BAA3");
        SUCCESS = Color.decode(dark ? "#365F48" : "#52754F");
        WARNING_TEXT = Color.decode(dark ? "#A64624" : "#A64624");
        DANGER_TEXT = Color.decode(dark ? "#A7223C" : "#A7223C");
        WARNING_BG = Color.decode(dark ? "#FFF0E8" : "#FFF0E8");
        DANGER_BG = Color.decode(dark ? "#FDE9ED" : "#FDE9ED");
        SUCCESS_BG = Color.decode(dark ? "#E5F4F0" : "#E5F4F0");
        // Theme native Swing dialogs and their standard controls, including first-run prompts.
        javax.swing.UIManager.put("OptionPane.background", CARD);
        javax.swing.UIManager.put("OptionPane.messageForeground", TEXT);
        javax.swing.UIManager.put("OptionPane.messageFont", BODY);
        javax.swing.UIManager.put("Panel.background", CARD);
        javax.swing.UIManager.put("Label.foreground", TEXT);
        javax.swing.UIManager.put("Button.background", dark ? Color.decode("#E9E1F6") : Color.decode("#EBDDC4"));
        javax.swing.UIManager.put("Button.foreground", TEXT);
        javax.swing.UIManager.put("TextField.background", CARD);
        javax.swing.UIManager.put("TextField.foreground", TEXT);
        javax.swing.UIManager.put("TextField.caretForeground", TEXT);
        javax.swing.UIManager.put("OptionPane.questionIcon", UIComponents.resourceIcon("/images/mascot/welcome.png",64));
    }

    public static boolean isDarkMode() {
        return darkMode;
    }

    // Map existing backend status labels to visual colours.
    public static Color statusColor(String status) {
        if (status == null) return MUTED;
        switch (status) {
            case "On Track": case "Goal Achieved": return SUCCESS;
            case "Near Limit": case "Budget Used": case "Tight Budget":
            case "At Risk": case "Below Goal": return WARNING_TEXT;
            case "Overspent": case "High Risk": case "Critical":
            case "Additional Funds Needed": return DANGER_TEXT;
            default: return MUTED;
        }
    }

    public static Color statusBackground(String status) {
        Color color = statusColor(status);
        if (color.equals(SUCCESS)) return SUCCESS_BG;
        if (color.equals(WARNING_TEXT)) return WARNING_BG;
        if (color.equals(DANGER_TEXT)) return DANGER_BG;
        return BORDER;
    }

    public static Color budgetBarColor(String status) {
        Color color = statusColor(status);
        if (color.equals(WARNING_TEXT)) return WARNING;
        if (color.equals(DANGER_TEXT)) return DANGER;
        return Color.decode("#829A80");
    }

    // Frosted card shading and page background, without changing status colours.
    public static Color cardBottom() {
        return Color.decode(darkMode ? "#FBF9FF" : "#FFFBF5");
    }

    public static Color pageBottom() {
        return Color.decode(darkMode ? "#E5DFF2" : "#F0E6D1");
    }

    public static Color companionBackground() {
        return Color.decode(darkMode ? "#E0E9FA" : "#DCE8EF");
    }

    public static Color heroText() { return darkMode ? TEXT : Color.decode("#344B60"); }

    public static final int GAP = 16;
    public static final int RADIUS = 18;
    // Load bundled static fonts once; use a system font if a file is missing.
    private static Font loadFont(String name, int style) {
        String[] extensions = {".ttf", ".otf"};
        for (String extension : extensions) {
            try (InputStream input = ThemeManager.class.getResourceAsStream(
                    "/fonts/" + name + extension)) {
                if (input != null) {
                    return Font.createFont(Font.TRUETYPE_FONT, input);
                }
            } catch (IOException | FontFormatException ex) {
                System.err.println("Could not load font: " + name + extension);
            }
        }
        System.err.println("Using fallback font for " + name);
        Font fallback = new Font("Segoe UI", style, 14);
        if (fallback.getFamily().equalsIgnoreCase("Dialog")) {
            fallback = new Font(Font.SANS_SERIF, style, 14);
        }
        return fallback;
    }

    private static final Font INTER_REGULAR = loadFont("Inter-Regular", Font.PLAIN);
    private static final Font INTER_MEDIUM = loadFont("Inter-Medium", Font.PLAIN);
    private static final Font MANROPE_SEMIBOLD = new Font("Serif", Font.BOLD, 18);
    private static final Font MANROPE_BOLD = new Font("Serif", Font.BOLD, 18);
    private static final Font MANROPE_EXTRA_BOLD = new Font("Serif", Font.BOLD, 18);

    public static final Font BODY = INTER_REGULAR.deriveFont(14f);
    public static final Font SMALL = INTER_REGULAR.deriveFont(12f);
    public static final Font NAVIGATION = INTER_MEDIUM.deriveFont(14f);
    public static final Font HEADING = MANROPE_SEMIBOLD.deriveFont(18f);
    public static final Font TITLE = MANROPE_BOLD.deriveFont(28f);
    public static final Font NUMBER = MANROPE_EXTRA_BOLD.deriveFont(30f);
    public static final Font HERO_NUMBER = MANROPE_EXTRA_BOLD.deriveFont(40f);

    // Five distinct category colours for the spending chart and its legend.
    public static Color[] getChartColors() {
        if (darkMode) {
            return new Color[]{Color.decode("#9383C6"), Color.decode("#C58FAE"),
                Color.decode("#91AEDB"), Color.decode("#66588F"), Color.decode("#B7A4D4")};
        }
        return new Color[]{Color.decode("#849375"), Color.decode("#B98287"),
            Color.decode("#7893AA"), Color.decode("#BDA16B"), Color.decode("#B7A9C2")};
    }
}
