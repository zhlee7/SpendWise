package com.spendwise.gui;

import com.spendwise.AppContext;
import com.spendwise.storage.FileManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.YearMonth;
import javax.swing.*;

/**
 * @author ziaho
 */
public class MainFrame extends JFrame {

    private final AppContext context;
    private final String[] pages = {"Overview", "Transactions", "Budgets", "Savings", "Purchase Advisor", "Reports", "Settings"};

    private final DashboardPage dashboardPage;
    private final TransactionPage transactionPage;
    private final BudgetPage budgetPage;
    private final SavingsPage savingsPage;
    private final PurchaseAdvisorPage purchaseAdvisorPage;
    private final MainReportPage mainReportPage;
    private final FinancialSettingsPage settingsPage;

    private final JPanel content = new JPanel(new BorderLayout());

    private SidebarPanel sidebar;
    private String selectedPage = "Overview";
    private boolean transactionsUnsaved;
    private boolean budgetsUnsaved;
    private boolean settingsUnsaved;

    public MainFrame(AppContext context) {
        super("SpendWise");
        this.context = context;

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeWindow();
            }
        });
        ImageIcon windowIcon=UIComponents.resourceIcon("/images/mascot/welcome.png",48);
        if(windowIcon!=null) setIconImage(windowIcon.getImage());
        setSize(1240, 820);
        setMinimumSize(new Dimension(980, 620));

        // Initialize all pages using the shared backend
        dashboardPage = new DashboardPage(context.transactions, context.budgets, context.settings);
        transactionPage = new TransactionPage(context.transactions, this::onTransactionsChanged);
        budgetPage = new BudgetPage(context.transactions, context.budgets, this::onBudgetsChanged);
        savingsPage = new SavingsPage(context.transactions, context.settings, this::onSettingsChanged);
        purchaseAdvisorPage = new PurchaseAdvisorPage(context);
        mainReportPage = new MainReportPage(context.transactions, context.history, true);
        settingsPage = new FinancialSettingsPage(context.settings, this::onSettingsChanged, this::rebuildWindow);

        dashboardPage.setTransactionNavigator(this::openDashboardTransactions);

        rebuildWindow();
        setLocationRelativeTo(null);
    }

    // Build the main application window
    private void rebuildWindow() {
        JPanel root = WonderlandDecor.frame();
        sidebar = new SidebarPanel(pages, selectedPage, e -> showPage(e.getActionCommand()), e -> toggleTheme());

        root.add(sidebar, BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        content.setOpaque(false);
        setContentPane(root);
        showPage(selectedPage);
    }

    // Connect Dashboard chart selections to the existing Transactions page.
    private void openDashboardTransactions(YearMonth month, String[] categories) {
        transactionPage.showDashboardExpenses(month, categories);
        displayPage("Transactions", transactionPage);
    }

    // Display and refresh the selected page
    private void showPage(String page) {
        switch (page) {
            case "Overview":
                dashboardPage.refresh();
                displayPage(page, dashboardPage);
                break;
            case "Transactions":
                transactionPage.refresh();
                displayPage(page, transactionPage);
                break;
            case "Budgets":
                budgetPage.refresh();
                displayPage(page, budgetPage);
                break;
            case "Savings":
                savingsPage.refresh();
                displayPage(page, savingsPage);
                break;
            case "Purchase Advisor":
                purchaseAdvisorPage.refresh();
                displayPage(page, purchaseAdvisorPage);
                break;
            case "Reports":
                mainReportPage.refresh();
                displayPage(page, mainReportPage);
                break;
            case "Settings":
                settingsPage.refresh();
                displayPage(page, settingsPage);
                break;
            default:
                throw new IllegalArgumentException("Unknown page: " + page);
        }

    }

    // Display a prepared page and update the sidebar selection.
    private void displayPage(String page, JPanel panel) {
        selectedPage = page;
        sidebar.setSelectedPage(page);
        content.removeAll();
        content.add(panel, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Save only the type of data that has changed.
    private void onTransactionsChanged() {
        transactionsUnsaved = true;
        savePendingChanges();
    }

    private void onBudgetsChanged() {
        budgetsUnsaved = true;
        savePendingChanges();
    }

    private void onSettingsChanged() {
        settingsUnsaved = true;
        savePendingChanges();
    }

    // Retry any pending files without rewriting files already saved.
    private boolean savePendingChanges() {
        String errors = "";

        if (transactionsUnsaved) {
            try {
                context.store.save(context.transactions);
                transactionsUnsaved = false;
            } catch (IOException ex) {
                errors += "Transactions: " + ex.getMessage() + "\n";
            }
        }

        if (budgetsUnsaved) {
            try {
                FileManager.saveBudgets(context.budgets);
                budgetsUnsaved = false;
            } catch (IOException ex) {
                errors += "Budgets: " + ex.getMessage() + "\n";
            }
        }

        if (settingsUnsaved) {
            try {
                FileManager.saveSettings(context.settings);
                settingsUnsaved = false;
            } catch (IOException ex) {
                errors += "Settings: " + ex.getMessage() + "\n";
            }
        }

        boolean saved = !transactionsUnsaved && !budgetsUnsaved && !settingsUnsaved;
        setTitle(saved ? "SpendWise" : "SpendWise - Unsaved changes");

        if (!saved) {
            JOptionPane.showMessageDialog(this, "Some changes are applied in memory but could not be saved.\n" + errors + "Fix the storage problem, then make another change or close the window to retry.\nKeep SpendWise open until saving succeeds.", "Storage Error", JOptionPane.ERROR_MESSAGE);
        }

        return saved;
    }

    // Do not close the window while financial changes remain unsaved.
    private void closeWindow() {
        if (savePendingChanges()) {
            dispose();
        }
    }

    // Switch between Ocean Frost and Deep Ocean
    private void toggleTheme() {
        ThemeManager.setDarkMode(!ThemeManager.isDarkMode());
        rebuildWindow();
    }
}
