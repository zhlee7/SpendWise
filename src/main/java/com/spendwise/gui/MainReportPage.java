package com.spendwise.gui;

import com.spendwise.transaction.TransactionManager;
import com.spendwise.history.PurchaseHistoryManager;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * @author eeling
 */
public class MainReportPage extends JPanel {

    private final ReportPage reportPage;
    private final PurchaseHistoryPage historyPage;

    private String selected = "Monthly Report";

    // Constructor for the actual application
    public MainReportPage(
            TransactionManager transactions,
            PurchaseHistoryManager history) {

        this(transactions, history, true);
    }

    // Constructor for application and testing
    public MainReportPage(
            TransactionManager transactions,
            PurchaseHistoryManager history,
            boolean persistChanges) {

        super(new BorderLayout());

        reportPage = new ReportPage(transactions);

        historyPage = new PurchaseHistoryPage(
                history, persistChanges);

        refresh();
    }

    // Rebuild using current theme and data
    public void refresh() {

        removeAll();

        JPanel background = UIComponents.pageBackground(
                new BorderLayout());

        background.add(navigation(),
                BorderLayout.NORTH);

        if (selected.equals("Monthly Report")) {

            reportPage.refresh();

            background.add(reportPage,
                    BorderLayout.CENTER);

        } else {

            historyPage.refresh();

            background.add(historyPage,
                    BorderLayout.CENTER);
        }

        add(background, BorderLayout.CENTER);

        revalidate();
        repaint();
    }

    // Create navigation between the two pages
    private JPanel navigation() {

        JPanel panel = UIComponents.panel(
                new FlowLayout(FlowLayout.LEFT, 8, 0));

        panel.setBorder(
                new EmptyBorder(14, 20, 0, 20));

        panel.add(tabButton("Monthly Report"));

        panel.add(tabButton("Purchase History"));

        return panel;
    }

    // Create themed navigation buttons
    private JButton tabButton(String name) {

        JButton button;

        if (selected.equals(name)) {

            button = UIComponents.button(name);

        } else {

            button = UIComponents.button(
                    name,
                    ThemeManager.CARD,
                    ThemeManager.TEXT);
        }

        button.setPreferredSize(
                new Dimension(170, 42));

        button.addActionListener(e -> {

            selected = name;

            refresh();
        });

        return button;
    }
}