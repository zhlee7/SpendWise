/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package com.spendwise;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidBudgetException;
import com.spendwise.exception.InvalidTransactionException;
import com.spendwise.exception.InvalidPaymentPlanException;
import com.spendwise.purchase.WishlistItem;
import com.spendwise.purchase.PurchaseAnalysis;
import com.spendwise.report.ReportGenerator;
/**
 * @author ziaho
 */
public class AppContextTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws IOException, InvalidAmountException, InvalidBudgetException, InvalidTransactionException, InvalidPaymentPlanException {

        // Protect actual application data
        if (args.length != 1 || !args[0].equals("--isolated-test") || Files.exists(Path.of("data"))) {
            throw new IllegalStateException("Run this test in a fresh isolated directory.");
        }

        // Initialize shared backend components
        AppContext context = new AppContext();

        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);

        System.out.println("===== SHARED BACKEND INTEGRATION TEST =====");

        // Prepare sample financial data
        System.out.println("\n--- Preparing sample data ---");

        context.transactions.addTransaction("INCOME", today, "Allowance", 800.00, "Monthly allowance");
        context.transactions.addTransaction("EXPENSE", today, "Food", 80.00, "Food spending");

        context.budgets.setBudget("Food", month, 200.00);
        context.settings.setEmergencyReserve(100.00);

        // Test shared financial data
        checkAmount("Transaction balance", 720.00, context.transactions.getBalance());
        checkAmount("Food budget spending", 80.00, context.budgets.getSpentAmount("Food", month));
        checkAmount("Food budget remaining", 120.00, context.budgets.getRemainingBudget("Food", month));
        checkAmount("Survival predictor balance", 720.00, context.predictor.getBalance());
        checkAmount("Spendable balance", 620.00, context.predictor.getSpendableBalance(context.settings.getEmergencyReserve()));

        // Add another expense
        System.out.println("\n--- Add RM20 food expense ---");

        context.transactions.addTransaction("EXPENSE", today, "Food", 20.00, "Dinner");

        // Verify other features receive updated data
        checkAmount("Updated transaction balance", 700.00, context.transactions.getBalance());
        checkAmount("Updated food spending", 100.00, context.budgets.getSpentAmount("Food", month));
        checkAmount("Updated food budget remaining", 100.00, context.budgets.getRemainingBudget("Food", month));
        checkAmount("Updated predictor balance", 700.00, context.predictor.getBalance());

        // Test purchase impact simulation
        System.out.println("\n--- Simulate RM200 purchase ---");

        checkAmount("Simulated balance", 500.00, context.simulation.getBalanceAfterPurchase(200.00));
        checkAmount("Actual balance unchanged", 700.00, context.transactions.getBalance());

        // Display monthly financial report
        System.out.println("\n--- Monthly financial report ---");

        String[] report = ReportGenerator.generateMonthlyReport(context.transactions, month);

        for (int i = 0; i < report.length; i++) {
            System.out.println(report[i]);
        }

        // Test wishlist integration
        System.out.println("\n--- Wishlist integration ---");

        check("Initial wishlist is empty", context.wishlist.getItemCount() == 0);

        // Create a sample wishlist item
        WishlistItem item = new WishlistItem("Laptop", 1800.00, 6, 310.00, today);

        context.wishlist.addItem(item);

        check("Wishlist item added", context.wishlist.getItemCount() == 1);

        // Retrieve wishlist item
        WishlistItem savedItem = context.wishlist.getItem(0);

        System.out.println("Wishlist item: " + savedItem.getName());

        check("Correct item name", "Laptop".equals(savedItem.getName()));
        checkAmount("Wishlist item price", 1800.00, savedItem.getPrice());

        System.out.println("Instalment duration: " + savedItem.getInstalmentMonths() + " months");
        System.out.printf("Monthly instalment: RM%.2f%n", savedItem.getInstalmentPayment());

        // Analyze wishlist item using shared financial data
        PurchaseAnalysis analysis = context.wishlistPlanner.analyse(savedItem);

        System.out.println("Wishlist status: " + context.wishlistPlanner.getStatus(analysis));
        System.out.println("Recommendation: " + analysis.getRecommendationText());
        System.out.println("Estimated purchase date: " + analysisDate(context.wishlistPlanner.getBuyDate(analysis)));

        check("Purchase analysis generated for wishlist item", "Laptop".equals(analysis.getPurchase().getItemName()));
        check("Purchase analysis has three payment options", analysis.getOptionCount() == 3);

        // Test shared wishlist planner
        int[] order = context.wishlistPlanner.getPriorityOrder();

        check("Planner sees shared wishlist", order.length == 1 && order[0] == 0);

        // Wishlist analysis should not deduct actual money
        checkAmount("Balance unchanged after wishlist analysis", 700.00, context.transactions.getBalance());

        // Save all application data
        System.out.println("\n--- Saving and reloading application data ---");

        context.saveAll();

        // Verify wishlist file
        Path wishlistPath = Path.of("data", "wishlist.txt");

        check("Wishlist file created", Files.exists(wishlistPath));

        System.out.println("Saved wishlist contents:");
        System.out.println(Files.readString(wishlistPath));

        // Create a new context to simulate restarting SpendWise
        AppContext reloaded = new AppContext();

        // Verify restored financial data
        checkAmount("Restored transaction balance", 700.00, reloaded.transactions.getBalance());
        checkAmount("Restored budget remaining", 100.00, reloaded.budgets.getRemainingBudget("Food", month));
        checkAmount("Restored emergency reserve", 100.00, reloaded.settings.getEmergencyReserve());

        // Verify restored wishlist data
        check("Restored wishlist item count", reloaded.wishlist.getItemCount() == 1);

        WishlistItem restoredItem = reloaded.wishlist.getItem(0);

        check("Restored wishlist name", "Laptop".equals(restoredItem.getName()));
        checkAmount("Restored wishlist price", 1800.00, restoredItem.getPrice());
        check("Restored instalment duration", restoredItem.getInstalmentMonths() == 6);
        checkAmount("Restored monthly instalment", 310.00, restoredItem.getInstalmentPayment());
        check("Restored wishlist date", today.equals(restoredItem.getDateAdded()));

        // Verify reloaded planner uses restored wishlist
        int[] restoredOrder = reloaded.wishlistPlanner.getPriorityOrder();

        check("Reloaded planner sees restored wishlist", restoredOrder.length == 1 && restoredOrder[0] == 0);

        // Display final testing summary
        showTestSummary();
    }

    // Format estimated purchase date
    private static String analysisDate(LocalDate date) {
        return date == null ? "Not available" : date.toString();
    }

    // Check whether a condition is true
    private static void check(String name, boolean condition) {

        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }

    // Compare expected and actual financial amounts
    private static void checkAmount(String name, double expected, double actual) {

        if (Math.abs(expected - actual) < 0.0001) {
            passed++;
            System.out.printf("[PASS] %s: RM%.2f%n", name, actual);
        } else {
            failed++;
            System.out.printf("[FAIL] %s: Expected RM%.2f, Actual RM%.2f%n", name, expected, actual);
        }
    }

    // Display final testing summary
    private static void showTestSummary() {

        System.out.println("\n===== TEST SUMMARY =====");
        System.out.println("Total checks: " + (passed + failed));
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);

        if (failed == 0) {
            System.out.println("ALL TESTS PASSED!");
        } else {
            throw new AssertionError("BACKEND INTEGRATION TEST FAILED!");
        }
    }
}
