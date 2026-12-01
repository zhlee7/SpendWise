/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.*;

/**
 * Preview Mr. Wise expressions using a status selector.
 * @author 24231510-sketch
 */
public class MascotManagerTest {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                showPreview();
            }
        });
    }

    private static void showPreview() {
        String[] statuses = {"Welcome", "Happy", "Confident", "Thinking",
            "Surprised", "Excited", "Save", "Budgeting", "Tracking", "Progress",
            "Goal Achieved", "Reward", "Near Limit", "Overspent", "Low Balance",
            "On Track", "Saving Streak", "Success", "Insufficient Data",
            "Budget Used", "Tight Budget", "At Risk", "High Risk", "Critical",
            "Below Goal", "Additional Funds Needed", "Not Set"};

        JFrame frame = new JFrame("SpendWise | Mr. Wise Preview");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(Color.decode("#021024"));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel logo = MascotManager.getLogo(72);
        JLabel mascot = MascotManager.getMascot("Welcome", 220);
        mascot.setForeground(Color.WHITE);
        JComboBox<String> selector = new JComboBox<String>(statuses);
        selector.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String status = (String) selector.getSelectedItem();
                MascotManager.updateMascot(mascot, status, 220);
            }
        });

        panel.add(logo, BorderLayout.NORTH);
        panel.add(mascot, BorderLayout.CENTER);
        panel.add(selector, BorderLayout.SOUTH);
        frame.setContentPane(panel);
        frame.setSize(420, 440);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
