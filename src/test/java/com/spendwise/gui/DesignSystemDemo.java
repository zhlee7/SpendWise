/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.gui;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Preview shared glass components and both colour modes.
 * @author 24231510-sketch
 */
public class DesignSystemDemo {
    private JFrame frame;
    private int selected = 0;
    private final String[] names = {"Overview", "Transactions", "Budgets", "Savings",
        "Purchase Advisor", "Reports", "Settings"};
    private int usage = 80;
    private String exampleAmount = "500.00";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new DesignSystemDemo().show();
            }
        });
    }

    private void show() {
        frame = new JFrame("SpendWise | Design System");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(1080, 760);
        frame.setMinimumSize(new Dimension(760, 560));
        rebuild();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // Recreate visual components after changing the palette.
    private void rebuild() {
        JPanel root = new JPanel(new BorderLayout());
        SidebarPanel side = new SidebarPanel(names, names[selected], new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                for (int i = 0; i < names.length; i++) {
                    if (names[i].equals(e.getActionCommand())) selected = i;
                }
                rebuild();
            }
        }, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                ThemeManager.setDarkMode(!ThemeManager.isDarkMode());
                rebuild();
            }
        });
        root.add(side, BorderLayout.WEST);

        JPanel content = UIComponents.pageBackground(new BorderLayout(0, 14));
        content.setBackground(ThemeManager.BACKGROUND);
        content.setBorder(new EmptyBorder(22, 24, 22, 24));
        JPanel header = UIComponents.panel(new BorderLayout(10, 0));
        header.add(UIComponents.label(names[selected], ThemeManager.TITLE, ThemeManager.TEXT), BorderLayout.WEST);
        header.add(UIComponents.caption("Design preview only"), BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);

        JPanel body = UIComponents.panel(null);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        JPanel hero = UIComponents.oceanCard(new BorderLayout(0, 8));
        hero.add(UIComponents.label("DON'T JUST TRACK YOUR MONEY", ThemeManager.SMALL, ThemeManager.ACCENT), BorderLayout.NORTH);
        hero.add(UIComponents.label("See how far it can take you.", ThemeManager.HEADING, Color.WHITE), BorderLayout.CENTER);
        body.add(hero);
        body.add(Box.createVerticalStrut(12));
        JPanel card = UIComponents.card(null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(UIComponents.heading("Glass progress preview"));
        JPanel statusRow = UIComponents.panel(new BorderLayout());
        JLabel value = UIComponents.caption("Food | " + usage + "% used");
        JPanel tags = UIComponents.panel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        tags.add(UIComponents.status(status(usage)));
        statusRow.add(value, BorderLayout.WEST);
        statusRow.add(tags, BorderLayout.EAST);
        card.add(Box.createVerticalStrut(12));
        card.add(statusRow);
        card.add(Box.createVerticalStrut(7));
        JProgressBar bar = UIComponents.progress(usage, ThemeManager.budgetBarColor(status(usage)));
        card.add(bar);
        card.add(Box.createVerticalStrut(10));
        card.add(UIComponents.caption("Move the slider to preview budget states (example threshold: 80%)."));
        JSlider slider = new JSlider(0, 130, usage);
        slider.setOpaque(false);
        slider.addChangeListener(new javax.swing.event.ChangeListener() {
            @Override public void stateChanged(javax.swing.event.ChangeEvent e) {
                usage = slider.getValue();
                String state = status(usage);
                value.setText("Food | " + usage + "% used");
                bar.setValue(Math.min(100, usage));
                bar.setForeground(ThemeManager.budgetBarColor(state));
                tags.removeAll();
                tags.add(UIComponents.status(state));
                tags.revalidate();
                tags.repaint();
            }
        });
        slider.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(slider);
        card.add(Box.createVerticalStrut(12));
        card.add(UIComponents.caption("Transport | 61% used"));
        card.add(Box.createVerticalStrut(6));
        card.add(UIComponents.progress(61, ThemeManager.SECONDARY));
        card.add(Box.createVerticalStrut(12));
        card.add(UIComponents.caption("Shopping | 108% used"));
        card.add(Box.createVerticalStrut(6));
        card.add(UIComponents.progress(108, ThemeManager.DANGER));
        body.add(card);
        body.add(Box.createVerticalStrut(12));
        JPanel form = UIComponents.card(new BorderLayout(8, 8));
        form.add(UIComponents.heading("Example amount"), BorderLayout.NORTH);
        JTextField input = UIComponents.input(exampleAmount, 12);
        form.add(input, BorderLayout.CENTER);
        input.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { exampleAmount = input.getText(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { exampleAmount = input.getText(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { exampleAmount = input.getText(); }
        });
        JButton preview = UIComponents.button("Preview");
        form.add(preview, BorderLayout.EAST);
        JLabel result = UIComponents.caption("Sample data only. Nothing is saved.");
        form.add(result, BorderLayout.SOUTH);
        preview.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                try {
                    double amount = Double.parseDouble(input.getText().trim());
                    if (!Double.isFinite(amount) || amount < 0) throw new NumberFormatException();
                    result.setText(String.format("Preview: RM%.2f", amount));
                } catch (NumberFormatException ex) {
                    result.setText("Enter a valid non-negative amount.");
                }
            }
        });
        body.add(form);
        JPanel top = UIComponents.panel(new BorderLayout());
        top.add(body, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(top);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        content.add(scroll, BorderLayout.CENTER);
        root.add(content, BorderLayout.CENTER);
        frame.setContentPane(root);
        frame.revalidate();
        frame.repaint();
    }

    // Demo rules only. Real pages use the status returned by BudgetManager.
    private String status(int percent) {
        if (percent > 100) return "Overspent";
        if (percent == 100) return "Budget Used";
        if (percent >= 80) return "Near Limit";
        return "On Track";
    }

}
