/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;

/**
 * Shared Ocean Frost and Deep Ocean palettes.
 * @author 24231510-sketch
 */
public class ThemeManager {
    public static final Color SIDEBAR = Color.decode("#021024");
    public static final Color PRIMARY = Color.decode("#052659");
    public static final Color SECONDARY = Color.decode("#5483B3");
    public static final Color SOFT_BLUE = Color.decode("#7DA0CA");
    public static final Color ACCENT = Color.decode("#C1E8FF");
    public static Color BACKGROUND = Color.decode("#DCEFFA");
    public static Color CARD = Color.decode("#EDF8FF");
    public static Color TEXT = Color.decode("#123454");
    public static Color MUTED = Color.decode("#46617E");
    public static Color BORDER = Color.decode("#A7CBE6");
    public static Color SUCCESS = Color.decode("#087F69");
    public static final Color WARNING = Color.decode("#EF8354");
    public static final Color DANGER = Color.decode("#E54861");

    public static Color WARNING_TEXT = Color.decode("#A64624");
    public static Color DANGER_TEXT = Color.decode("#A7223C");
    public static Color WARNING_BG = Color.decode("#FFF0E8");
    public static Color DANGER_BG = Color.decode("#FDE9ED");
    public static Color SUCCESS_BG = Color.decode("#E5F4F0");

    private static boolean darkMode = false;

    // Set the palette before creating or rebuilding page components.
    public static void setDarkMode(boolean dark) {
        darkMode = dark;
        BACKGROUND = Color.decode(dark ? "#0B192D" : "#DCEFFA");
        CARD = Color.decode(dark ? "#142C48" : "#EDF8FF");
        TEXT = Color.decode(dark ? "#F0F6FF" : "#123454");
        MUTED = Color.decode(dark ? "#B2C6DE" : "#46617E");
        BORDER = Color.decode(dark ? "#314C68" : "#A7CBE6");
        SUCCESS = Color.decode(dark ? "#91E4C8" : "#087F69");
        WARNING_TEXT = Color.decode(dark ? "#FFB99B" : "#A64624");
        DANGER_TEXT = Color.decode(dark ? "#FFACBC" : "#A7223C");
        WARNING_BG = Color.decode(dark ? "#503023" : "#FFF0E8");
        DANGER_BG = Color.decode(dark ? "#50283B" : "#FDE9ED");
        SUCCESS_BG = Color.decode(dark ? "#173D3C" : "#E5F4F0");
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
        return SECONDARY;
    }

    // Frosted card shading and page background, without changing status colours.
    public static Color cardBottom() {
        return Color.decode(darkMode ? "#142C48" : "#DCEFFC");
    }

    public static Color pageBottom() {
        return Color.decode(darkMode ? "#0B192D" : "#AFCFEA");
    }

    public static Color companionBackground() {
        return Color.decode(darkMode ? "#254D80" : "#C8DFF2");
    }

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
    private static final Font MANROPE_SEMIBOLD = loadFont("Manrope-SemiBold", Font.BOLD);
    private static final Font MANROPE_BOLD = loadFont("Manrope-Bold", Font.BOLD);
    private static final Font MANROPE_EXTRA_BOLD = loadFont("Manrope-ExtraBold", Font.BOLD);

    public static final Font BODY = INTER_REGULAR.deriveFont(14f);
    public static final Font SMALL = INTER_REGULAR.deriveFont(12f);
    public static final Font NAVIGATION = INTER_MEDIUM.deriveFont(14f);
    public static final Font HEADING = MANROPE_SEMIBOLD.deriveFont(18f);
    public static final Font TITLE = MANROPE_BOLD.deriveFont(28f);
    public static final Font NUMBER = MANROPE_EXTRA_BOLD.deriveFont(30f);
    public static final Font HERO_NUMBER = MANROPE_EXTRA_BOLD.deriveFont(40f);

    // Five distinct shades of blue for the spending chart and its legend.
    public static Color[] getChartColors() {
        if (darkMode) {
            return new Color[]{Color.decode("#3267B2"), Color.decode("#508DD0"),
                Color.decode("#80B8E9"), Color.decode("#ACD6F6"), Color.decode("#E0F5FF")};
        }
        return new Color[]{Color.decode("#052659"), Color.decode("#315D97"),
            Color.decode("#5483B3"), Color.decode("#7DA0CA"), Color.decode("#B0D9F4")};
    }
}
