/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.gui;

import java.util.Locale;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/**
 * Loads Mr. Wise images and matches expressions to financial statuses.
 * @author 24231510-sketch
 */
public class MascotManager {

    // Match backend statuses and expression names to PNG files.
    public static String getMascotFile(String status) {
        if (status == null) {
            return "insufficient-data.png";
        }

        String name = status.trim().toLowerCase(Locale.ROOT).replace(' ', '-');
        switch (name) {
            case "budget-used":
            case "tight-budget":
            case "at-risk":
            case "below-goal":
                return "near-limit.png";
            case "high-risk":
            case "critical":
            case "additional-funds-needed":
                return "low-balance.png";
            case "not-set":
                return "thinking.png";
            case "overspending":
                return "overspent.png";
            case "budget-alert":
                return "near-limit.png";
            case "welcome":
            case "happy":
            case "confident":
            case "thinking":
            case "surprised":
            case "excited":
            case "save":
            case "budgeting":
            case "tracking":
            case "progress":
            case "goal-achieved":
            case "resting":
            case "reward":
            case "near-limit":
            case "overspent":
            case "low-balance":
            case "on-track":
            case "saving-streak":
            case "success":
            case "insufficient-data":
                return name + ".png";
            default:
                return "thinking.png";
        }
    }

    // Load an image from the project's resources folder.
    private static ImageIcon loadIcon(String path, int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("Image size must be positive.");
        }
        return UIComponents.resourceIcon(path, size);
    }

    public static ImageIcon getMascotIcon(String status, int size) {
        ImageIcon icon = loadIcon("/images/mascot/" + getMascotFile(status), size);
        if (icon == null) {
            icon = loadIcon("/images/mascot/thinking.png", size);
        }
        return icon;
    }

    public static JLabel getMascot(String status) {
        return getMascot(status, 56);
    }

    public static JLabel getMascot(String status, int size) {
        JLabel label = new JLabel();
        label.setHorizontalAlignment(SwingConstants.CENTER);
        updateMascot(label, status, size);
        return label;
    }

    // Update an existing label when the financial status changes.
    public static void updateMascot(JLabel label, String status, int size) {
        ImageIcon icon = getMascotIcon(status, size);
        label.setOpaque(false);
        label.setIcon(icon);
        label.setText(icon == null ? "Mr. Wise" : "");
        label.setToolTipText(status == null ? "Insufficient Data" : status);
    }

    public static JLabel getLogo(int size) {
        JLabel label = new JLabel(loadIcon("/images/spendwise-logo.png", size));
        label.setHorizontalAlignment(SwingConstants.CENTER);
        if (label.getIcon() == null) {
            label.setText("SpendWise");
        }
        return label;
    }
}
