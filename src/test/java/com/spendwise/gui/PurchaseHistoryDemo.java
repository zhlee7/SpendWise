package com.spendwise.gui;

import com.spendwise.history.PurchaseRecord;
import com.spendwise.history.PurchaseHistoryManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.*;

/**
 * @author eeling
 */
public class PurchaseHistoryDemo {

    private final PurchaseHistoryManager history =
            new PurchaseHistoryManager();

    private JFrame frame;

    private PurchaseHistoryPage historyPage;

    public static void main(String[] args) {

        SwingUtilities.invokeLater(
                () -> new PurchaseHistoryDemo().show());
    }

    private void show() {

        addSampleData();

        frame = new JFrame(
                "SpendWise | Purchase History Test");

        frame.setDefaultCloseOperation(
                JFrame.DISPOSE_ON_CLOSE);

        frame.setSize(1240, 820);

        frame.setMinimumSize(
                new Dimension(980, 620));

        // False prevents the demo from writing real files
        historyPage = new PurchaseHistoryPage(
                history, false);

        rebuild();

        frame.setLocationRelativeTo(null);

        frame.setVisible(true);
    }

    // Rebuild using the shared theme and sidebar
    private void rebuild() {

        JPanel root = new JPanel(new BorderLayout());

        String[] pages = {"Purchase History"};

        SidebarPanel sidebar = new SidebarPanel(
                pages,
                "Purchase History",

                e -> historyPage.refresh(),

                e -> {

                    ThemeManager.setDarkMode(
                            !ThemeManager.isDarkMode());

                    rebuild();
                });

        historyPage.refresh();

        root.add(sidebar, BorderLayout.WEST);

        root.add(historyPage, BorderLayout.CENTER);

        frame.setContentPane(root);

        frame.revalidate();

        frame.repaint();
    }

    // Temporary sample records
    private void addSampleData() {

        history.addRecord(new PurchaseRecord(
                "2026-11-24",
                "Laptop",
                2500.00,
                "Not affordable",
                "Save for 9 months",
                "RM250 per month",
                "Save before purchasing."
        ));

        history.addRecord(new PurchaseRecord(
                "2026-11-25",
                "Headphones",
                150.00,
                "Affordable",
                "Not required",
                "Not recommended",
                "Pay using cash."
        ));

        history.addRecord(new PurchaseRecord(
                "2026-11-26",
                "Tablet",
                1800.00,
                "Not affordable",
                "Save for 6 months",
                "RM150 per month",
                "Save first."
        ));
    }
}
