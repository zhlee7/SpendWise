package com.spendwise.gui;

import com.spendwise.budget.FinancialSettings;
import com.spendwise.history.PurchaseHistoryManager;
import com.spendwise.purchase.WishlistItem;
import com.spendwise.purchase.WishlistManager;
import com.spendwise.transaction.TransactionManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.File;
import java.time.LocalDate;
import java.time.YearMonth;
import javax.swing.*;

/**
 * Test window for Member D's "Ask Mr. Wise" page (sample data only).
 * The wishlist is saved to a temporary file, not data/wishlist.txt,
 * and purchase history is kept in memory only.
 * @author irene
 */
public class PurchaseAdvisorPageDemo {

    private final TransactionManager transactions = new TransactionManager();
    private final FinancialSettings settings = new FinancialSettings();
    private final String[] pages = {"Overview", "Transactions", "Budgets", "Savings",
            "Purchase Advisor", "Reports", "Settings"};
    private JFrame frame;
    private PurchaseAdvisorPage page;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PurchaseAdvisorPageDemo().show());
    }

    private void show() {
        WishlistManager wishlist = createSampleWishlist();
        addSampleData();
        frame = new JFrame("SpendWise | Member D Test (sample data)");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(1240, 820);
        frame.setMinimumSize(new Dimension(980, 620));
        page = new PurchaseAdvisorPage(transactions, settings, wishlist,
                new PurchaseHistoryManager(), false);
        rebuild();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void rebuild() {
        JPanel root = new JPanel(new BorderLayout());
        SidebarPanel sidebar = new SidebarPanel(pages, "Purchase Advisor", e -> {
            JOptionPane.showMessageDialog(frame,
                    e.getActionCommand() + " will be connected during integration.");
        }, e -> {
            ThemeManager.setDarkMode(!ThemeManager.isDarkMode());
            rebuild();
        });
        root.add(sidebar, BorderLayout.WEST);
        page.refresh();
        root.add(page, BorderLayout.CENTER);
        frame.setContentPane(root);
        frame.revalidate();
        frame.repaint();
    }

    // Two sample items saved in a temporary file
    private WishlistManager createSampleWishlist() {
        try {
            File temp = File.createTempFile("spendwise-wishlist", ".txt");
            temp.deleteOnExit();
            WishlistManager wishlist = new WishlistManager(temp.getPath());
            wishlist.addItem(new WishlistItem("Headphones", 250, 0, 0, LocalDate.now()));
            wishlist.addItem(new WishlistItem("Phone", 4500, 12, 400, LocalDate.now()));
            wishlist.save();
            return wishlist;
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot create sample wishlist", ex);
        }
    }

    // Temporary records only, no real files are touched
    private void addSampleData() {
        LocalDate today = LocalDate.now();
        YearMonth previous = YearMonth.from(today).minusMonths(1);
        try {
            transactions.addTransaction("INCOME", previous.atDay(1), "Allowance", 1200, "Sample previous income");
            transactions.addTransaction("EXPENSE", previous.atEndOfMonth(), "Food", 450, "Sample previous food");
            transactions.addTransaction("EXPENSE", previous.atEndOfMonth(), "Transport", 120, "Sample previous transport");
            transactions.addTransaction("INCOME", today.withDayOfMonth(1), "Allowance", 1200, "Sample income");
            for (LocalDate d = today.withDayOfMonth(1); !d.isAfter(today); d = d.plusDays(1)) {
                transactions.addTransaction("EXPENSE", d, "Food", 18, "Sample meals");
                if (d.getDayOfMonth() % 4 == 0) {
                    transactions.addTransaction("EXPENSE", d, "Transport", 8, "Sample bus");
                }
            }
            settings.setEmergencyReserve(300);
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot create sample data", ex);
        }
    }
}
