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
final class AdvisorTheme {
    public static Color SIDEBAR = Color.decode("#303D43");
    public static Color PRIMARY = Color.decode("#435F76");
    public static Color SECONDARY = Color.decode("#57758C");
    public static Color SOFT_BLUE = Color.decode("#A3B2C4");
    public static Color ACCENT = Color.decode("#E8D9B7");
    public static Color BACKGROUND = Color.decode("#F4E6CD");
    public static Color CARD = Color.decode("#FFF7E7");
    public static Color TEXT = Color.decode("#3F3023");
    public static Color MUTED = Color.decode("#756451");
    public static Color BORDER = Color.decode("#B89A60");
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
        SIDEBAR = Color.decode(dark ? "#DCE3ED" : "#303D43");
        PRIMARY = Color.decode(dark ? "#042B58" : "#435F76");
        SECONDARY = Color.decode(dark ? "#2A5D85" : "#57758C");
        SOFT_BLUE = Color.decode(dark ? "#7394B7" : "#A3B2C4");
        ACCENT = Color.decode(dark ? "#EFDDEA" : "#E8D9B7");

        BACKGROUND = Color.decode(dark ? "#F2EFF5" : "#F4E6CD");
        CARD = Color.decode(dark ? "#FAF8FC" : "#FFF7E7");
        TEXT = Color.decode(dark ? "#091831" : "#3F3023");
        MUTED = Color.decode(dark ? "#4D5B73" : "#756451");
        BORDER = Color.decode(dark ? "#A1A9C0" : "#B89A60");
        SUCCESS = Color.decode(dark ? "#365F48" : "#52754F");
        WARNING_TEXT = Color.decode(dark ? "#A64624" : "#A64624");
        DANGER_TEXT = Color.decode(dark ? "#A7223C" : "#A7223C");
        WARNING_BG = Color.decode(dark ? "#FFF0E8" : "#FFF0E8");
        DANGER_BG = Color.decode(dark ? "#FDE9ED" : "#FDE9ED");
        SUCCESS_BG = Color.decode(dark ? "#E5F4F0" : "#E5F4F0");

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
        return Color.decode(darkMode ? "#FAF8FC" : "#F8F2E5");
    }

    public static Color pageBottom() {
        return Color.decode(darkMode ? "#F2EFF5" : "#EEE5D4");
    }

    public static Color companionBackground() {
        return Color.decode(darkMode ? "#D0E5EF" : "#DCE8EF");
    }

    public static Color heroText() { return darkMode ? Color.WHITE : Color.decode("#344B60"); }

    public static final int GAP = 16;
    public static final int RADIUS = 18;
    // Load bundled static fonts once; use a system font if a file is missing.
    private static Font loadFont(String name, int style) {
        String[] extensions = {".ttf", ".otf"};
        for (String extension : extensions) {
            try (InputStream input = AdvisorTheme.class.getResourceAsStream(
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
            return new Color[]{Color.decode("#527A70"), Color.decode("#A66E90"),
                Color.decode("#7394B7"), Color.decode("#2A5D85"), Color.decode("#8E93B2")};
        }
        return new Color[]{Color.decode("#849375"), Color.decode("#B98287"),
            Color.decode("#7893AA"), Color.decode("#BDA16B"), Color.decode("#B7A9C2")};
    }
}
