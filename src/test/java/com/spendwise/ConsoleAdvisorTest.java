/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package com.spendwise;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Scanner;
import java.util.function.Consumer;
/**
 *Tests the survival purchase advisor console features in an isolated directory
 * @author ziaho
 */

public class ConsoleAdvisorTest {

    private static int passed;

    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !args[0].equals("--isolated-test") || Files.exists(Path.of("data")) || Files.exists(Path.of("config.txt"))) {
            throw new IllegalStateException("Run in a fresh isolated directory without config.txt.");
        }

        AppContext context = new AppContext();
        ConsoleAdvisorMenu menu = new ConsoleAdvisorMenu(context);

        String empty = run(menu::survivalMenu, "1", "0");
        check("No spending data handled", empty.contains("N/A") && empty.contains("Record expenses"));

        LocalDate today = LocalDate.now();
        context.transactions.addTransaction("INCOME", today, "Allowance", 1000, "Test income");
        context.transactions.addTransaction("EXPENSE", today, "Food", 50, "Test food");
        context.settings.setEmergencyReserve(100);
        context.store.save(context.transactions);
        double balance = context.transactions.getBalance();

        String prediction = run(menu::survivalMenu, "1", "2", "200", "0");
        check("Survival prediction displayed", prediction.contains("Balance: RM950.00") && prediction.contains("Recommended daily limit:"));
        check("Simulation uses shared balance", prediction.contains("Balance after purchase: RM750.00"));
        check("Simulation leaves balance unchanged", context.transactions.getBalance() == balance);
        context.settings.setIncludeInAverage(true);
        check("Simulation reads shared setting", run(menu::survivalMenu, "2", "200", "0").contains("Include payment in average: Yes"));
        context.settings.setIncludeInAverage(false);

        String analysis = run(menu::purchaseMenu, "1", "Headphones", "120", "3", "40", "y", "y", "0");
        check("Payment options displayed", analysis.contains("Cash Payment") && analysis.contains("Savings Plan") && analysis.contains("Instalment Plan"));
        check("Offline AI fallback works", analysis.contains("Advisor: Offline Advisor"));
        check("Purchase history added", context.history.getCount() == 1 && context.history.getRecord(0).getItemName().equals("Headphones"));
        check("Saved advisor source", context.history.getRecord(0).getAdvisorUsed().equals("Offline Advisor"));
        check("Wishlist added from analysis", context.wishlist.getItemCount() == 1 && context.wishlist.getItem(0).getName().equals("Headphones"));
        check("Analysis leaves transactions unchanged", context.transactions.getTransactionCount() == 2 && context.transactions.getBalance() == balance);

        String chat = run(menu::purchaseMenu, "3", "Can I afford a laptop for RM1800?", "n", "n", "2", "3", "What should I buy first?", "0");
        check("Natural language purchase analysed", chat.contains("Cash price: RM1800.00"));
        check("Spending advice and wishlist route", chat.contains("Advisor: Offline Advisor") && chat.contains("RECOMMENDED PURCHASE ORDER"));
        check("Declined saves leave records unchanged", context.history.getCount() == 1 && context.wishlist.getItemCount() == 1);

        String invalid = run(menu::wishlistMenu, "2", "Bad plan", "100", "2", "10", "0");
        check("Invalid instalment rejected", invalid.contains("Total instalments cannot be lower") && context.wishlist.getItemCount() == 1);
        run(menu::wishlistMenu, "2", "Headphones", "150", "0", "n", "0");
        check("Cancelled replacement leaves original", context.wishlist.getItem(0).getPrice() == 120);
        run(menu::wishlistMenu, "2", "Headphones", "150", "0", "y", "2", "Book", "30", "0", "0");
        check("Wishlist replacement and addition", context.wishlist.getItemCount() == 2 && context.wishlist.getItem(0).getPrice() == 150);
        check("Planner order displayed", run(menu::wishlistMenu, "4", "0").contains("Estimated buy date:"));
        run(menu::wishlistMenu, "5", "1", "n", "n", "0");
        check("Wishlist analysis does not add history", context.history.getCount() == 1);

        // Temporarily block data writes to test rollback.
        Path data = Path.of("data");
        Path backup = Path.of("data-backup");
        Files.move(data, backup);
        try {
            Files.createFile(data);
            String failed = run(menu::wishlistMenu, "2", "Headphones", "999", "0", "y", "0");
            check("Failed replacement restored", failed.contains("Saving failed") && context.wishlist.getItem(0).getPrice() == 150);
            run(menu::wishlistMenu, "3", "1", "y", "0");
            check("Failed removal restored original order", context.wishlist.getItemCount() == 2 && context.wishlist.getItem(0).getName().equals("Headphones"));
            run(menu::wishlistMenu, "2", "New item", "20", "0", "0");
            check("Failed addition rolled back", context.wishlist.getItemCount() == 2);
            run(menu::purchaseMenu, "1", "Failed history", "20", "0", "y", "0");
            check("Failed history save rolled back", context.history.getCount() == 1);
        } finally {
            Files.deleteIfExists(data);
            Files.move(backup, data);
        }

        run(menu::wishlistMenu, "3", "2", "y", "0");
        check("Successful removal", context.wishlist.getItemCount() == 1);
        AppContext restored = new AppContext();
        check("Wishlist persisted", restored.wishlist.getItemCount() == 1 && restored.wishlist.getItem(0).getPrice() == 150);
        check("History persisted", restored.history.getCount() == 1 && restored.history.getRecord(0).getAdvisorUsed().equals("Offline Advisor"));
        check("Original balance persisted", restored.transactions.getBalance() == balance && restored.transactions.getTransactionCount() == 2);
        System.out.println("\nALL " + passed + " CHECKS PASSED!");
    }

    private static String run(Consumer<Scanner> menu, String... lines) {
        PrintStream original = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (Scanner sc = new Scanner(String.join("\n", lines) + "\n"); PrintStream capture = new PrintStream(output)) {
            System.setOut(capture);
            menu.accept(sc);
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
