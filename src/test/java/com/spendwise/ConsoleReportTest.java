package com.spendwise;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Scanner;
import com.spendwise.history.PurchaseRecord;
import com.spendwise.storage.FileManager;

/**
 * Tests report and purchase history integration through the main console.
 * @author ziaho
 */
public class ConsoleReportTest {

    private static int passed;

    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !args[0].equals("--isolated-test") || Files.exists(Path.of("data")) || Files.exists(Path.of("config.txt"))) {
            throw new IllegalStateException("Run in a fresh isolated directory without config.txt.");
        }

        AppContext context = new AppContext();
        ConsoleMenu menu = new ConsoleMenu(context);
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);
        Path report = Path.of("data", "reports", "report-" + month + ".txt");

        check("Empty history handled", run(menu, "8", "2", "1", "2", "3", "0", "0", "0").contains("No purchase history records found."));
        context.transactions.addTransaction("INCOME", today, "Allowance", 1000, "Test income");
        context.transactions.addTransaction("EXPENSE", today, "Food", 100, "Test food");
        context.transactions.addTransaction("EXPENSE", month.minusMonths(1).atDay(1), "Transport", 50, "Previous month");
        context.store.save(context.transactions);

        String preview = run(menu, "8", "1", "1", "", "0", "0", "0");
        check("Report uses selected month", preview.contains("Month: " + month));
        check("Report income", preview.contains("Total Income: RM1000.00"));
        check("Report expenses exclude previous month", preview.contains("Total Expenses: RM100.00"));
        check("Report cash flow and status", preview.contains("Net Cash Flow: RM900.00") && preview.contains("Status: Monthly Surplus"));
        check("Report category breakdown", preview.contains("Food: RM100.00"));
        check("Preview does not export", !Files.exists(report));
        check("Invalid month handled inside submenu", run(menu, "8", "1", "1", "2026-15", "1", "", "0", "0", "0").contains("Invalid month format."));
        check("Export succeeds", run(menu, "8", "1", "2", "", "0", "0", "0").contains("Report exported successfully!"));
        String originalReport = Files.readString(report);
        check("Export contains report data", originalReport.contains("Net Cash Flow: RM900.00"));

        // New transaction must appear in a fresh report, not the earlier export.
        context.transactions.addTransaction("EXPENSE", today, "Food", 20, "New spending");
        context.store.save(context.transactions);
        check("Declined replacement preserves file", run(menu, "8", "1", "2", "", "n", "0", "0", "0").contains("Export cancelled.") && Files.readString(report).equals(originalReport));
        run(menu, "8", "1", "2", "", "y", "0", "0", "0");
        check("Confirmed replacement reflects shared transactions", Files.readString(report).contains("Net Cash Flow: RM880.00"));
        double balance = context.transactions.getBalance();
        int transactionCount = context.transactions.getTransactionCount();

        // Include both legacy and current history record formats.
        PurchaseRecord legacy = new PurchaseRecord(today.toString(), "Book", 30, "Cash result", "Savings result", "No instalments", "Cash");
        PurchaseRecord modern = new PurchaseRecord(today.toString(), "Laptop", 1200, "Cash analysis", "Savings analysis", "Instalment analysis", "Save first", "Others", "Saved advice line 1\nSaved advice line 2 | example", "Offline Advisor");
        PurchaseRecord last = new PurchaseRecord(today.toString(), "Mouse", 50, "Cash", "Savings", "None", "Cash");
        context.history.addRecord(legacy);
        context.history.addRecord(modern);
        context.history.addRecord(last);
        FileManager.savePurchaseHistory(context.history);
        Path history = Path.of("data", "purchase_history.txt");
        String originalHistory = Files.readString(history);

        String list = run(menu, "8", "2", "1", "0", "0", "0");
        check("History list shows all saved records", list.contains("Book") && list.contains("Laptop") && list.contains("Mouse"));
        String details = run(menu, "8", "2", "2", "2", "0", "0", "0");
        check("Saved payment results displayed", details.contains("Cash analysis") && details.contains("Savings analysis") && details.contains("Instalment analysis"));
        check("Saved advice and recommendation displayed", details.contains("Saved advice line 2 | example") && details.contains("Save first") && details.contains("Offline Advisor"));
        check("Legacy record missing advice handled", run(menu, "8", "2", "2", "1", "0", "0", "0").contains("Advisor: N/A"));
        check("Invalid record index handled", run(menu, "8", "2", "2", "99", "0", "0", "0").contains("Invalid record number."));
        check("Non-numeric record index handled", run(menu, "8", "2", "2", "abc", "0", "0", "0").contains("Please enter a valid record number."));
        check("Cancelled deletion preserves history", run(menu, "8", "2", "3", "2", "n", "0", "0", "0").contains("Deletion cancelled.") && context.history.getCount() == 3 && Files.readString(history).equals(originalHistory));

        // Block writes, then restore the test directory even if an assertion fails.
        Path data = Path.of("data");
        Path backup = Path.of("data-backup");
        Files.move(data, backup);
        try {
            Files.createFile(data);
            String failed = run(menu, "8", "2", "3", "2", "y", "0", "0", "0");
            check("Failed deletion reports storage error", failed.contains("Unable to save purchase history"));
            check("Failed deletion preserves records and order", context.history.getCount() == 3 && context.history.getRecord(0) == legacy && context.history.getRecord(1) == modern && context.history.getRecord(2) == last);
            check("Failed export reports storage error", run(menu, "8", "1", "2", "", "0", "0", "0").contains("Unable to export report"));
        } finally {
            Files.deleteIfExists(data);
            Files.move(backup, data);
        }
        check("Failed writes preserve original files", Files.readString(history).equals(originalHistory) && Files.readString(report).contains("Net Cash Flow: RM880.00"));
        check("Successful deletion", run(menu, "8", "2", "3", "2", "y", "0", "0", "0").contains("Purchase record deleted successfully."));
        check("Remaining records keep order", context.history.getCount() == 2 && context.history.getRecord(0) == legacy && context.history.getRecord(1) == last);
        check("Reports and history leave transactions unchanged", context.transactions.getBalance() == balance && context.transactions.getTransactionCount() == transactionCount);

        // Reopen only after all menu operations have exited.
        AppContext restored = new AppContext();
        check("Deletion persisted after reopening", restored.history.getCount() == 2 && restored.history.getRecord(0).getItemName().equals("Book") && restored.history.getRecord(1).getItemName().equals("Mouse"));
        check("Transactions restored unchanged", restored.transactions.getBalance() == balance && restored.transactions.getTransactionCount() == transactionCount);
        System.out.println("\nALL " + passed + " CHECKS PASSED!");
    }

    private static String run(ConsoleMenu menu, String... lines) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (Scanner sc = new Scanner(String.join("\n", lines) + "\n"); PrintStream capture = new PrintStream(output)) {
            System.setOut(capture);
            menu.run(sc);
        } finally {
            System.setOut(original);
        }
        return output.toString();
    }

    private static void check(String name, boolean condition) {
        if (!condition) {
            throw new AssertionError(name);
        }
        passed++;
        System.out.println("[PASS] " + name);
    }
}
