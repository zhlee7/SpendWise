/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Scanner;
import com.spendwise.ai.ChatQuestion;
import com.spendwise.ai.SpendingSummary;
import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidPaymentPlanException;
import com.spendwise.purchase.InstallmentPlan;
import com.spendwise.purchase.PaymentOption;
import com.spendwise.purchase.Purchase;
import com.spendwise.purchase.PurchaseAnalysis;
import com.spendwise.purchase.WishlistItem;
import com.spendwise.storage.FileManager;
import com.spendwise.survival.PurchaseSimulation;
import com.spendwise.survival.SurvivalPredictor;
/**
 *
 * @author ziaho
 */

public class ConsoleAdvisorMenu {

    private final AppContext context;

    public ConsoleAdvisorMenu(AppContext context) {
        this.context = context;
    }

    public void survivalMenu(Scanner sc) {
        runMenu(sc, 13);
    }

    public void purchaseMenu(Scanner sc) {
        runMenu(sc, 14);
    }

    public void wishlistMenu(Scanner sc) {
        runMenu(sc, 15);
    }

    // Handle submenu errors without leaving the submenu.
    private void runMenu(Scanner sc, int menu) {
        while (true) {
            if (menu == 13) {
                System.out.println("\n===== FINANCIAL SURVIVAL PREDICTOR =====");
                System.out.println("1. View Financial Survival Prediction");
                System.out.println("2. Simulate Purchase Impact");
            } else if (menu == 14) {
                System.out.println("\n===== PURCHASE ADVISOR =====");
                System.out.println("1. Analyse a Purchase");
                System.out.println("2. Get AI Spending Advice");
                System.out.println("3. Ask Mr. Wise a Question");
            } else {
                System.out.println("\n===== WISHLIST PLANNER =====");
                System.out.println("1. View Wishlist");
                System.out.println("2. Add or Update Wishlist Item");
                System.out.println("3. Remove Wishlist Item");
                System.out.println("4. View Recommended Purchase Order");
                System.out.println("5. Analyse Wishlist Item");
            }
            System.out.println("0. Back to Main Menu");
            String choice = read(sc, "Enter choice: ");
            if (choice.equals("0")) {
                return;
            }
            try {
                if (menu == 13) {
                    switch (choice) {
                        case "1": showSurvival(); break;
                        case "2": simulatePurchase(sc); break;
                        default: System.out.println("Invalid choice.");
                    }
                } else if (menu == 14) {
                    switch (choice) {
                        case "1": analysePurchase(sc); break;
                        case "2": askAI("", true); break;
                        case "3": askQuestion(sc); break;
                        default: System.out.println("Invalid choice.");
                    }
                } else {
                    switch (choice) {
                        case "1": showWishlist(); break;
                        case "2": addWishlistItem(sc); break;
                        case "3": removeWishlistItem(sc); break;
                        case "4": showPurchaseOrder(); break;
                        case "5": analyseWishlistItem(sc); break;
                        default: System.out.println("Invalid choice.");
                    }
                }
            } catch (InvalidAmountException | InvalidPaymentPlanException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            } catch (IOException e) {
                System.out.println("Saving failed: " + e.getMessage());
                System.out.println("The previous records have been restored in memory.");
            }
        }
    }

    private void showSurvival() throws InvalidAmountException {
        SurvivalPredictor p = context.predictor;
        double reserve = context.settings.getEmergencyReserve();
        System.out.println("\n===== SURVIVAL PREDICTION =====");
        System.out.println("Balance: " + money(p.getBalance()));
        System.out.println("Emergency reserve: " + money(reserve));
        System.out.println("Spendable balance: " + money(p.getSpendableBalance(reserve)));
        System.out.println("Days remaining this month: " + p.getDaysRemaining());
        System.out.println("Average daily spending: " + money(p.getAverageDailySpending()));
        System.out.println("Recommended daily limit: " + money(p.getRecommendedDailyLimit(reserve)));
        System.out.println("Estimated survival days: " + number(p.getSurvivalDays(reserve)));
        System.out.println("Estimated survival date: " + date(p.getSurvivalDate(reserve)));
        System.out.println("Projected end-month balance: " + money(p.getProjectedEndMonthBalance()));
        System.out.println("Projected shortfall: " + money(p.getProjectedShortfall()));
        System.out.println("Status: " + p.getFinancialStatus(reserve));
        if (!p.hasSpendingData()) {
            System.out.println("Record expenses this month for more useful predictions.");
        }
    }

    private void simulatePurchase(Scanner sc) throws InvalidAmountException {
        double payment = amount(read(sc, "Hypothetical payment (RM): "));
        double reserve = context.settings.getEmergencyReserve();
        boolean include = context.settings.getIncludeInAverage();
        PurchaseSimulation s = context.simulation;
        System.out.println("\n===== PURCHASE IMPACT =====");
        System.out.println("Include payment in average: " + (include ? "Yes" : "No"));
        System.out.println("Current balance: " + money(context.predictor.getBalance()));
        System.out.println("Balance after purchase: " + money(s.getBalanceAfterPurchase(payment)));
        System.out.println("Spendable balance after purchase: " + money(s.getSpendableBalanceAfterPurchase(payment, reserve)));
        System.out.println("Average daily spending after purchase: " + money(s.getAverageDailySpendingAfterPurchase(payment, include)));
        System.out.println("Survival days after purchase: " + number(s.getSurvivalDaysAfterPurchase(payment, reserve)));
        System.out.println("Survival date after purchase: " + date(s.getSurvivalDateAfterPurchase(payment, reserve)));
        System.out.println("New daily limit: " + money(s.getDailyLimitAfterPurchase(payment, reserve)));
        System.out.println("Projected balance: " + money(s.getProjectedBalanceAfterPurchase(payment)));
        System.out.println("Projected shortfall: " + money(s.getProjectedShortfallAfterPurchase(payment)));
        System.out.println("Projected reserve shortfall: " + money(s.getProjectedReserveShortfall(payment, reserve, include)));
        System.out.println("Affordable purchase amount: " + money(s.getAffordablePurchaseAmount(reserve, include)));
        System.out.println("Status: " + s.getFinancialStatusAfterPurchase(payment, reserve));
        System.out.println(s.getPurchaseSuggestion(payment, reserve, include));
        System.out.println("Simulation only. No transaction was recorded.");
    }

    private void analysePurchase(Scanner sc) throws InvalidAmountException, InvalidPaymentPlanException, IOException {
        String name = read(sc, "Item name: ");
        double price = amount(read(sc, "Cash price (RM): "));
        int months = readMonths(sc);
        double monthly = months == 0 ? 0 : amount(read(sc, "Monthly instalment (RM): "));
        answerPurchase(sc, name, price, months, monthly);
    }

    private void answerPurchase(Scanner sc, String name, double price, int months, double monthly) throws InvalidAmountException, InvalidPaymentPlanException, IOException {
        Purchase purchase = new Purchase(name, "Others", price);
        validatePlan(purchase, months, monthly);
        PurchaseAnalysis analysis = context.purchaseAnalyzer.analyze(purchase, months, monthly, context.purchaseAnalyzer.estimateMonthlyAvailableFunds());
        displayAnalysis(analysis);
        System.out.println("Requesting advice (online if configured, otherwise offline)...");
        String advice = context.advisor.getPurchaseAdvice(analysis);
        String source = context.advisor.getLastAdvisorUsed();
        showAdvice(advice);
        if (yesNo(sc, "Save analysis to purchase history? (y/n): ")) {
            saveHistory(analysis, advice, source);
        }
        if (yesNo(sc, "Add item to wishlist? (y/n): ")) {
            if (name.equals("this item")) {
                name = read(sc, "Wishlist item name: ");
            }
            saveItem(sc, new WishlistItem(name, price, months, monthly, LocalDate.now()));
        }
    }

    private void displayAnalysis(PurchaseAnalysis analysis) {
        System.out.println("\n===== PURCHASE ANALYSIS =====");
        System.out.println("Item: " + analysis.getPurchase().getItemName());
        System.out.println("Cash price: " + money(analysis.getPurchase().getPrice()));
        System.out.println("Available savings estimate: " + money(analysis.getAvailableSavings()));
        System.out.println("Estimated monthly available funds: " + money(analysis.getMonthlyAvailableFunds()));
        System.out.println("Current survival date: " + date(analysis.getCurrentSurvivalDate()));
        for (int i = 0; i < analysis.getOptionCount(); i++) {
            PaymentOption option = analysis.getOption(i);
            System.out.println("\n" + option.getName());
            System.out.println(option.getSummary(analysis.getAvailableSavings(), analysis.getMonthlyAvailableFunds()));
            System.out.println("Total cost: " + money(option.calculateTotalCost()));
            System.out.println("Upfront payment: " + money(option.getUpfrontPayment()));
            System.out.println("Survival date: " + date(analysis.getSurvivalDate(i)));
        }
        System.out.println("\n" + analysis.getRecommendationText());
        System.out.println("Analysis only. No transaction was recorded.");
    }

    private void saveHistory(PurchaseAnalysis analysis, String advice, String source) throws IOException {
        int index = context.history.getCount();
        try {
            context.history.addRecord(analysis.toPurchaseRecord(advice, source));
        } catch (IllegalStateException e) {
            System.out.println("Unable to add history: " + e.getMessage());
            return;
        }
        try {
            FileManager.savePurchaseHistory(context.history);
        } catch (IOException e) {
            context.history.deteleRecord(index);
            throw e;
        }
        System.out.println("Analysis saved to purchase history.");
    }

    private void askQuestion(Scanner sc) throws InvalidAmountException, InvalidPaymentPlanException, IOException {
        String text = read(sc, "You: ");
        if (text.isEmpty()) {
            System.out.println("Please enter a question.");
            return;
        }
        ChatQuestion question = ChatQuestion.parse(text);
        switch (question.getType()) {
            case ChatQuestion.UNCLEAR:
                System.out.println(question.getProblem());
                break;
            case ChatQuestion.PURCHASE:
                answerPurchase(sc, question.getItemName(), question.getPrice(), question.getInstalmentMonths(), question.getInstalmentPayment());
                break;
            case ChatQuestion.WISHLIST:
                showPurchaseOrder();
                break;
            case ChatQuestion.SPENDING:
                askAI(question.getText(), true);
                break;
            default:
                askAI(question.getText(), false);
        }
    }

    private void askAI(String question, boolean spending) {
        SpendingSummary summary = SpendingSummary.create(context.transactions, context.predictor, context.settings);
        System.out.println("Requesting advice (online if configured, otherwise offline)...");
        String advice = spending ? context.advisor.getSpendingAdvice(summary) : context.advisor.answerQuestion(question, summary);
        showAdvice(advice);
    }

    private void showAdvice(String advice) {
        System.out.println("\nMr. Wise:\n" + advice);
        System.out.println("Advisor: " + context.advisor.getLastAdvisorUsed());
        String error = context.advisor.getLastErrorMessage();
        if (!error.isEmpty()) {
            System.out.println("Online advisor unavailable. Offline fallback used.");
        }
    }

    private void showWishlist() {
        System.out.println("\n===== WISHLIST =====");
        if (context.wishlist.getItemCount() == 0) {
            System.out.println("Your wishlist is empty.");
        }
        for (int i = 0; i < context.wishlist.getItemCount(); i++) {
            WishlistItem item = context.wishlist.getItem(i);
            System.out.println((i + 1) + ". " + item.getName() + " - " + money(item.getPrice()));
            if (item.getInstalmentMonths() > 0) {
                System.out.println("   " + item.getInstalmentMonths() + " months x " + money(item.getInstalmentPayment()));
            }
        }
    }

    private void addWishlistItem(Scanner sc) throws InvalidAmountException, InvalidPaymentPlanException, IOException {
        String name = read(sc, "Item name: ");
        double price = amount(read(sc, "Cash price (RM): "));
        int months = readMonths(sc);
        double monthly = months == 0 ? 0 : amount(read(sc, "Monthly instalment (RM): "));
        validatePlan(new Purchase(name, "Wishlist", price), months, monthly);
        saveItem(sc, new WishlistItem(name, price, months, monthly, LocalDate.now()));
    }

    private void saveItem(Scanner sc, WishlistItem item) throws InvalidPaymentPlanException, IOException {
        if (context.wishlist.findIndex(item.getName()) >= 0 && !yesNo(sc, "Replace existing item? (y/n): ")) {
            System.out.println("Cancelled.");
            return;
        }
        WishlistItem[] previous = copyWishlist();
        context.wishlist.addItem(item);
        saveWishlistOrRestore(previous);
        System.out.println("Wishlist item saved.");
    }

    private void removeWishlistItem(Scanner sc) throws InvalidPaymentPlanException, IOException {
        int index = selectWishlistItem(sc);
        if (!yesNo(sc, "Remove " + context.wishlist.getItem(index).getName() + "? (y/n): ")) {
            System.out.println("Cancelled.");
            return;
        }
        WishlistItem[] previous = copyWishlist();
        context.wishlist.removeItem(index);
        saveWishlistOrRestore(previous);
        System.out.println("Wishlist item removed.");
    }

    private int selectWishlistItem(Scanner sc) throws InvalidPaymentPlanException {
        showWishlist();
        if (context.wishlist.getItemCount() == 0) {
            throw new InvalidPaymentPlanException("Wishlist is empty.");
        }
        int index = Integer.parseInt(read(sc, "Select item number: ")) - 1;
        if (index < 0 || index >= context.wishlist.getItemCount()) {
            throw new InvalidPaymentPlanException("Invalid wishlist item number.");
        }
        return index;
    }

    private WishlistItem[] copyWishlist() {
        WishlistItem[] previous = new WishlistItem[context.wishlist.getItemCount()];
        for (int i = 0; i < previous.length; i++) {
            previous[i] = context.wishlist.getItem(i);
        }
        return previous;
    }

    private void saveWishlistOrRestore(WishlistItem[] previous) throws IOException, InvalidPaymentPlanException {
        try {
            context.wishlist.save();
        } catch (IOException e) {
            while (context.wishlist.getItemCount() > 0) {
                context.wishlist.removeItem(context.wishlist.getItemCount() - 1);
            }
            for (WishlistItem item : previous) {
                context.wishlist.addItem(item);
            }
            throw e;
        }
    }

    private void showPurchaseOrder() throws InvalidAmountException, InvalidPaymentPlanException {
        if (context.wishlist.getItemCount() == 0) {
            System.out.println("Your wishlist is empty.");
            return;
        }
        System.out.println("\n===== RECOMMENDED PURCHASE ORDER =====");
        int[] order = context.wishlistPlanner.getPriorityOrder();
        for (int i = 0; i < order.length; i++) {
            WishlistItem item = context.wishlist.getItem(order[i]);
            PurchaseAnalysis analysis = context.wishlistPlanner.analyse(item);
            LocalDate buyDate = context.wishlistPlanner.getBuyDate(analysis);
            System.out.println((i + 1) + ". " + item.getName() + " - " + money(item.getPrice()));
            System.out.println("   " + context.wishlistPlanner.getStatus(analysis) + " | Estimated buy date: " + date(buyDate));
        }
        System.out.println("Each item is evaluated independently, not as a combined shopping plan.");
    }

    private void analyseWishlistItem(Scanner sc) throws InvalidAmountException, InvalidPaymentPlanException, IOException {
        WishlistItem item = context.wishlist.getItem(selectWishlistItem(sc));
        answerPurchase(sc, item.getName(), item.getPrice(), item.getInstalmentMonths(), item.getInstalmentPayment());
    }

    private int readMonths(Scanner sc) throws InvalidPaymentPlanException {
        int months = Integer.parseInt(read(sc, "Instalment months (0 for none): "));
        if (months < 0 || months > 60) {
            throw new InvalidPaymentPlanException("Enter 0 to 60 months.");
        }
        return months;
    }

    private void validatePlan(Purchase purchase, int months, double monthly) throws InvalidPaymentPlanException {
        if (months < 0 || months > 60) {
            throw new InvalidPaymentPlanException("Enter 0 to 60 months.");
        }
        if (months > 0) {
            new InstallmentPlan(purchase, months, monthly);
        }
    }

    private String read(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private boolean yesNo(Scanner sc, String prompt) {
        while (true) {
            String value = read(sc, prompt);
            if (value.equalsIgnoreCase("y")) return true;
            if (value.equalsIgnoreCase("n")) return false;
            System.out.println("Please enter y or n.");
        }
    }

    private double amount(String value) throws InvalidAmountException {
        if (!value.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new InvalidAmountException("Enter a non-negative number with up to two decimal places.");
        }
        double result = Double.parseDouble(value);
        if (!Double.isFinite(result) || result > 1000000000000.0) {
            throw new InvalidAmountException("Enter an amount up to RM1 trillion.");
        }
        return result;
    }

    private String money(double value) {
        return Double.isFinite(value) ? String.format(Locale.ROOT, "RM%.2f", value) : "N/A";
    }

    private String number(double value) {
        return Double.isFinite(value) ? String.format(Locale.ROOT, "%.2f", value) : "N/A";
    }

    private String date(LocalDate value) {
        return value == null ? "N/A" : value.toString();
    }
}
