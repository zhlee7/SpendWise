package com.spendwise;

import java.util.Scanner;
import java.util.NoSuchElementException;
import java.util.Locale;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.io.IOException;
import com.spendwise.transaction.Transaction;
import com.spendwise.transaction.TransactionManager;
import com.spendwise.budget.Budget;
import com.spendwise.budget.BudgetManager;
import com.spendwise.budget.SmartBudgetAllocator;
import com.spendwise.budget.SavingsGoalProgress;
import com.spendwise.budget.FinancialTips;
import com.spendwise.storage.FileManager;
import com.spendwise.exception.InvalidTransactionException;
import com.spendwise.exception.InvalidBudgetException;
import com.spendwise.exception.InvalidAmountException;

/**
 * Provides a console interface for managing SpendWise features.
 * @author ziaho
 */
public class ConsoleMenu {

    private final AppContext context;
    private final TransactionManager manager;
    private final SmartBudgetAllocator allocator;
    private final SavingsGoalProgress savings;
    private final FinancialTips tips;
    private final ConsoleAdvisorMenu advisorMenu;
    private final ConsoleReportMenu reportMenu;

    private boolean transactionsUnsaved;
    private boolean budgetsUnsaved;
    private boolean settingsUnsaved;

    public ConsoleMenu(AppContext context) {
        this.context = context;
        this.manager = context.transactions;
        allocator = new SmartBudgetAllocator(manager, context.budgets);
        savings = new SavingsGoalProgress(context.predictor, context.settings);
        tips = new FinancialTips(manager, context.budgets, context.predictor, context.settings);
        advisorMenu = new ConsoleAdvisorMenu(context);
        reportMenu = new ConsoleReportMenu(context);
    }

    // Display the final main menu. Submenus reuse the same Scanner.
    public void run(Scanner sc) throws IOException {
        try {
            while (true) {
                System.out.println("\n==========================================");
                System.out.println("                SPENDWISE");
                System.out.println(" AI Student Financial Survival Assistant");
                System.out.println("==========================================");
                System.out.println("1. Financial Overview");
                System.out.println("2. Transaction Management");
                System.out.println("3. Budget Management");
                System.out.println("4. Savings and Financial Tips");
                System.out.println("5. Financial Survival Predictor");
                System.out.println("6. Purchase Advisor and AI Assistant");
                System.out.println("7. Wishlist Planner");
                System.out.println("8. Reports and Purchase History");
                System.out.println("9. Financial Settings");
                System.out.println("0. Save and Exit");
                showPendingWarning();
                switch (read(sc, "Enter choice: ")) {
                    case "1": overviewMenu(sc); break;
                    case "2": transactionMenu(sc); break;
                    case "3": budgetMenu(sc); break;
                    case "4": savingsMenu(sc); break;
                    case "5": advisorMenu.survivalMenu(sc); break;
                    case "6": advisorMenu.purchaseMenu(sc); break;
                    case "7": advisorMenu.wishlistMenu(sc); break;
                    case "8": reportsMenu(sc); break;
                    case "9": settingsMenu(sc); break;
                    case "0":
                        try {
                            savePendingChanges();
                            System.out.println("All financial changes saved. Goodbye!");
                            return;
                        } catch (IOException e) {
                            showOperationError(e);
                        }
                        break;
                    default: System.out.println("Invalid choice.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nConsole input ended. Retrying pending saves.");
        }
        // If input is closed, report a final save failure to the caller.
        savePendingChanges();
        System.out.println("All financial changes saved. Goodbye!");
    }

    private void overviewMenu(Scanner sc) {
        while (true) {
            System.out.println("\n===== FINANCIAL OVERVIEW =====");
            System.out.println("1. Financial Summary");
            System.out.println("2. Monthly Summary");
            System.out.println("0. Back to Main Menu");
            try {
                switch (read(sc, "Enter choice: ")) {
                    case "1": showSummary(); break;
                    case "2": showMonthlySummary(sc); break;
                    case "0": return;
                    default: System.out.println("Invalid choice.");
                }
            } catch (DateTimeParseException e) {
                showOperationError(e);
            }
        }
    }

    private void transactionMenu(Scanner sc) {
        while (true) {
            System.out.println("\n===== TRANSACTION MANAGEMENT =====");
            System.out.println("1. Add Income");
            System.out.println("2. Add Expense");
            System.out.println("3. View Transactions");
            System.out.println("4. Search Transaction");
            System.out.println("5. Edit Transaction");
            System.out.println("6. Delete Transaction");
            System.out.println("0. Back to Main Menu");
            showPendingWarning();
            try {
                switch (read(sc, "Enter choice: ")) {
                    case "1":
                        enterTransaction(sc, "INCOME", 0);
                        saveTransactionChange("Income saved.");
                        break;
                    case "2":
                        enterTransaction(sc, "EXPENSE", 0);
                        saveTransactionChange("Expense saved.");
                        break;
                    case "3": viewTransactions(); break;
                    case "4": searchTransaction(sc); break;
                    case "5":
                        editTransaction(sc);
                        saveTransactionChange("Transaction saved.");
                        break;
                    case "6":
                        deleteTransaction(sc);
                        break;
                    case "0": return;
                    default: System.out.println("Invalid choice.");
                }
            } catch (InvalidTransactionException | InvalidAmountException | NumberFormatException | DateTimeParseException | IOException e) {
                showOperationError(e);
            }
        }
    }

    private void reportsMenu(Scanner sc) {
        while (true) {
            System.out.println("\n===== REPORTS AND PURCHASE HISTORY =====");
            System.out.println("1. Monthly Financial Reports");
            System.out.println("2. Purchase History");
            System.out.println("0. Back to Main Menu");
            switch (read(sc, "Enter choice: ")) {
                case "1": reportMenu.reportMenu(sc); break;
                case "2": reportMenu.historyMenu(sc); break;
                case "0": return;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    private void showPendingWarning() {
        if (transactionsUnsaved || budgetsUnsaved || settingsUnsaved) {
            System.out.println("Warning: There are unsaved financial changes.");
        }
    }

    private void showOperationError(Exception e) {
        if (e instanceof NumberFormatException) {
            System.out.println("Please enter a valid number.");
        } else if (e instanceof DateTimeParseException) {
            System.out.println("Invalid date or month format.");
        } else if (e instanceof IOException) {
            System.out.println("Saving failed: " + e.getMessage());
            System.out.println("Unsaved changes are retained in memory. Fix the storage problem and retry.");
        } else {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ==================================================
    // FILE PERSISTENCE
    // ==================================================

    private void saveTransactionChange(String message) throws IOException {
        transactionsUnsaved = true;
        savePendingChanges();
        System.out.println(message);
    }

    private void saveTransactions() throws IOException {
        if (transactionsUnsaved) {
            context.store.save(manager);
            transactionsUnsaved = false;
        }
    }

    private void saveBudgets() throws IOException {
        if (budgetsUnsaved) {
            FileManager.saveBudgets(context.budgets);
            budgetsUnsaved = false;
        }
    }

    private void saveSettings() throws IOException {
        if (settingsUnsaved) {
            FileManager.saveSettings(context.settings);
            settingsUnsaved = false;
        }
    }

    private void savePendingChanges() throws IOException {
        try {
            saveTransactions();
        } catch (IOException e) {
            System.out.println("Transactions: " + e.getMessage());
        }
        try {
            saveBudgets();
        } catch (IOException e) {
            System.out.println("Budgets: " + e.getMessage());
        }
        try {
            saveSettings();
        } catch (IOException e) {
            System.out.println("Settings: " + e.getMessage());
        }
        if (transactionsUnsaved || budgetsUnsaved || settingsUnsaved) {
            throw new IOException("Some financial changes could not be saved.");
        }
    }

    private void prepareBudgets() throws InvalidBudgetException, IOException {
        YearMonth last = context.budgets.getLastPreparedMonth();
        if (last == null || YearMonth.now().isAfter(last)) {
            budgetsUnsaved = true;
            context.budgets.prepareCurrentMonth();
            saveBudgets();
        }
    }

    // ==================================================
    // BUDGET MANAGEMENT
    // ==================================================

    private void budgetMenu(Scanner sc) {
        while (true) {
            System.out.println("\n===== BUDGET MANAGEMENT =====");
            System.out.println("1. View Monthly Budgets");
            System.out.println("2. Set or Edit Budget");
            System.out.println("3. Remove Budget");
            System.out.println("4. Smart Budget Allocation");
            System.out.println("0. Back to Main Menu");
            showPendingWarning();
            try {
                String choice = read(sc, "Enter choice: ");
                if (!choice.equals("0")) {
                    prepareBudgets();
                }
                switch (choice) {
                    case "1":
                        showBudgets(readMonth(sc));
                        break;
                    case "2":
                        editBudget(sc);
                        break;
                    case "3":
                        removeBudget(sc);
                        break;
                    case "4":
                        planBudget(sc);
                        break;
                    case "0":
                        return;
                    default:
                        System.out.println("Invalid choice.");
                }
            } catch (InvalidAmountException | InvalidBudgetException | NumberFormatException | DateTimeParseException | IOException e) {
                showOperationError(e);
            }
        }
    }

    private YearMonth readMonth(Scanner sc) {
        String value = read(sc, "Month (YYYY-MM, blank for current): ");
        return value.isEmpty() ? YearMonth.now() : YearMonth.parse(value);
    }

    private String readBudgetCategory(Scanner sc) throws InvalidBudgetException {
        String[] categories = manager.getExpenseCategories();
        System.out.println("1. " + BudgetManager.TOTAL);
        for (int i = 0; i < categories.length; i++) {
            System.out.println((i + 2) + ". " + categories[i]);
        }
        int choice = Integer.parseInt(read(sc, "Select category: "));
        if (choice < 1 || choice > categories.length + 1) {
            throw new InvalidBudgetException("Invalid category selection.");
        }
        return choice == 1 ? BudgetManager.TOTAL : categories[choice - 2];
    }

    private void showBudgets(YearMonth month) throws InvalidBudgetException {
        System.out.println("\n===== BUDGETS: " + month + " =====");
        showBudget(BudgetManager.TOTAL, month);
        for (String category : manager.getExpenseCategories()) {
            showBudget(category, month);
        }
        System.out.println(context.budgets.getAllocationWarning(month));
        System.out.println(context.budgets.getBudgetBalanceWarning(month));
    }

    private void showBudget(String category, YearMonth month) throws InvalidBudgetException {
        Budget budget = context.budgets.getBudget(category, month);
        System.out.println("\n" + category + " - " + context.budgets.getBudgetStatus(category, month));
        System.out.println("Spent: " + money(context.budgets.getSpentAmount(category, month)));
        if (budget != null) {
            System.out.println("Base: " + money(budget.getAmount()) + " | Carried: " + money(budget.getCarriedAmount()));
            System.out.println("Total allowance: " + money(budget.getTotalBudget()));
            System.out.println("Remaining: " + money(context.budgets.getRemainingBudget(category, month)));
            System.out.println("Overspent: " + money(context.budgets.getOverspentAmount(category, month)));
            System.out.println("Usage: " + percent(context.budgets.getUsagePercentage(category, month)));
            System.out.println("Rollover: " + (budget.isRollover() ? "On" : "Off"));
        }
        System.out.println(context.budgets.getBudgetAlert(category, month));
    }

    private void editBudget(Scanner sc) throws InvalidBudgetException, InvalidAmountException, IOException {
        YearMonth month = readMonth(sc);
        String category = readBudgetCategory(sc);
        double amount = readAmount(read(sc, "Base monthly budget (RM): "));
        boolean rollover = readYesNo(sc, "Carry unused allowance into next month? (y/n): ");
        context.budgets.setBudget(category, month, amount);
        context.budgets.getBudget(category, month).setRollover(rollover);
        budgetsUnsaved = true;
        savePendingChanges();
        System.out.println("Budget saved.");
    }

    private void removeBudget(Scanner sc) throws InvalidBudgetException, IOException {
        YearMonth month = readMonth(sc);
        String category = readBudgetCategory(sc);
        if (readYesNo(sc, "Remove budget? Transactions will not be deleted. (y/n): ")) {
            context.budgets.removeBudget(category, month);
            budgetsUnsaved = true;
            savePendingChanges();
            System.out.println("Budget removed.");
        } else {
            System.out.println("Cancelled.");
        }
    }

    private void planBudget(Scanner sc) throws InvalidBudgetException, InvalidAmountException, IOException {
        YearMonth month = readMonth(sc);
        double total = readAmount(read(sc, "Total base budget (RM): "));
        double[] amounts = allocator.getRecommendedAmounts(month, total);
        double[] previous = allocator.getPreviousSpending(month);
        String[] categories = allocator.getCategories();
        System.out.println("\n===== SMART BUDGET PREVIEW =====");
        for (int i = 0; i < categories.length; i++) {
            System.out.println(categories[i] + ": Last month " + money(previous[i]) + ", recommended " + money(amounts[i]));
            String value = read(sc, "New base amount (blank to keep): ");
            if (!value.isEmpty()) {
                amounts[i] = readAmount(value);
            }
        }
        System.out.println(allocator.getOptimizationTip(month));
        System.out.println(allocator.getAllocationWarning(month, total, amounts));
        boolean confirmed = readYesNo(sc, "Apply this allocation? (y/n): ");
        if (allocator.applyAllocation(month, total, amounts, confirmed)) {
            budgetsUnsaved = true;
            savePendingChanges();
            System.out.println("Budget allocation saved.");
        } else {
            System.out.println("Cancelled. No budgets changed.");
        }
    }

    // ==================================================
    // SAVINGS AND FINANCIAL TIPS
    // ==================================================

    private void savingsMenu(Scanner sc) {
        while (true) {
            System.out.println("\n===== SAVINGS AND FINANCIAL TIPS =====");
            System.out.println("1. View Savings Progress");
            System.out.println("2. Set Savings Goal");
            System.out.println("3. Clear Savings Goal");
            System.out.println("4. View Financial Tips");
            System.out.println("0. Back to Main Menu");
            showPendingWarning();
            try {
                switch (read(sc, "Enter choice: ")) {
                    case "1":
                        showSavings();
                        break;
                    case "2":
                        setSavingsGoal(readAmount(read(sc, "Monthly savings goal (RM): ")));
                        break;
                    case "3":
                        if (readYesNo(sc, "Clear savings goal? (y/n): ")) {
                            setSavingsGoal(0);
                        }
                        break;
                    case "4":
                        prepareBudgets();
                        for (String tip : tips.getTips()) {
                            System.out.println("- " + tip);
                        }
                        break;
                    case "0":
                        return;
                    default:
                        System.out.println("Invalid choice.");
                }
            } catch (InvalidAmountException | InvalidBudgetException | NumberFormatException | DateTimeParseException | IOException e) {
                showOperationError(e);
            }
        }
    }

    private void showSavings() throws InvalidAmountException {
        System.out.println("\n===== SAVINGS PROGRESS =====");
        System.out.println("Goal: " + money(savings.getSavingsGoal()));
        System.out.println("Emergency reserve: " + money(context.settings.getEmergencyReserve()));
        System.out.println("Estimated savings: " + money(savings.getEstimatedSavings()));
        System.out.println("Progress: " + percent(savings.getProgressPercentage()));
        System.out.println("Shortfall: " + money(savings.getSavingsShortfall()));
        System.out.println("Required daily reduction: " + money(savings.getRequiredDailyReduction()));
        System.out.println("Additional funds needed: " + money(savings.getAdditionalFundsNeeded()));
        if (savings.hasSavingsGoal()) {
            double protectedAmount = context.settings.getEmergencyReserve() + savings.getSavingsGoal();
            System.out.println("Daily spending limit to meet goal: " + money(context.predictor.getRecommendedDailyLimit(protectedAmount)));
        }
        System.out.println("Status: " + savings.getSavingsStatus());
        System.out.println(savings.getSavingsTip());
    }

    private void setSavingsGoal(double amount) throws InvalidAmountException, IOException {
        context.settings.setSavingsGoal(amount);
        settingsChanged();
    }

    // ==================================================
    // FINANCIAL SETTINGS
    // ==================================================

    private void settingsChanged() throws IOException {
        settingsUnsaved = true;
        savePendingChanges();
        System.out.println("Financial settings saved.");
    }

    private void settingsMenu(Scanner sc) {
        while (true) {
            System.out.println("\n===== FINANCIAL SETTINGS =====");
            System.out.println("1. View Financial Settings");
            System.out.println("2. Set Emergency Reserve");
            System.out.println("3. Set Savings Goal");
            System.out.println("4. Set Budget Warning Percentage");
            System.out.println("5. Include Simulated Purchase in Average");
            System.out.println("0. Back to Main Menu");
            showPendingWarning();
            try {
                switch (read(sc, "Enter choice: ")) {
                    case "1":
                        showSettings();
                        break;
                    case "2":
                        context.settings.setEmergencyReserve(readAmount(read(sc, "Emergency reserve (RM): ")));
                        settingsChanged();
                        break;
                    case "3":
                        setSavingsGoal(readAmount(read(sc, "Monthly savings goal (RM): ")));
                        break;
                    case "4":
                        context.settings.setBudgetWarningPercentage(readAmount(read(sc, "Warning percentage (1-100): ")));
                        settingsChanged();
                        break;
                    case "5":
                        context.settings.setIncludeInAverage(readYesNo(sc, "Include simulated purchase? (y/n): "));
                        settingsChanged();
                        break;
                    case "0":
                        return;
                    default:
                        System.out.println("Invalid choice.");
                }
            } catch (InvalidAmountException | InvalidBudgetException | NumberFormatException | IOException e) {
                showOperationError(e);
            }
        }
    }

    private void showSettings() {
        System.out.println("Emergency reserve: " + money(context.settings.getEmergencyReserve()));
        System.out.println("Savings goal: " + money(context.settings.getSavingsGoal()));
        System.out.println("Budget warning: " + percent(context.settings.getBudgetWarningPercentage()));
        System.out.println("Include simulated purchase: " + (context.settings.getIncludeInAverage() ? "Yes" : "No"));
    }

    // ==================================================
    // INPUT AND DISPLAY HELPERS
    // ==================================================

    private String read(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private boolean readYesNo(Scanner sc, String prompt) {
        while (true) {
            String answer = read(sc, prompt);
            if (answer.equalsIgnoreCase("y")) {
                return true;
            }
            if (answer.equalsIgnoreCase("n")) {
                return false;
            }
            System.out.println("Please enter y or n.");
        }
    }

    private double readAmount(String value) throws InvalidAmountException {
        if (!value.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new InvalidAmountException("Enter a non-negative number with up to two decimal places.");
        }
        double amount = Double.parseDouble(value);
        if (!Double.isFinite(amount) || amount > 1000000000000.0) {
            throw new InvalidAmountException("Enter an amount up to RM1 trillion.");
        }
        return amount;
    }

    private String money(double value) {
        return Double.isFinite(value) ? String.format(Locale.ROOT, "RM%.2f", value) : "N/A";
    }

    private String percent(double value) {
        return Double.isFinite(value) ? String.format(Locale.ROOT, "%.2f%%", value) : "N/A";
    }

    // ==================================================
    // TRANSACTION MANAGEMENT
    // ==================================================

    private void enterTransaction(Scanner sc, String type, int editId) throws InvalidTransactionException, InvalidAmountException {
        System.out.print("Date (YYYY-MM-DD): ");
        LocalDate date = LocalDate.parse(sc.nextLine().trim());
        String[] categories;
        if (type.equals("INCOME")) {
            categories = manager.getIncomeCategories();
        } else {
            categories = manager.getExpenseCategories();
        }
        System.out.println("\nAvailable categories:");
        for (int i = 0; i < categories.length; i++) {
            System.out.println((i + 1) + ". " + categories[i]);
        }
        System.out.print("Select category: ");
        int categoryChoice = Integer.parseInt(sc.nextLine().trim());
        if (categoryChoice < 1 || categoryChoice > categories.length) {
            throw new InvalidTransactionException("Invalid category selection.");
        }
        String category = categories[categoryChoice - 1];
        System.out.print("Amount (RM): ");
        double amount = readAmount(sc.nextLine().trim());
        System.out.print("Description: ");
        String description = sc.nextLine();
        if (editId == 0) {
            manager.addTransaction(type, date, category, amount, description);
        } else {
            manager.editTransaction(editId, type, date, category, amount, description);
        }
    }

    private void viewTransactions() {
        Transaction[] records = manager.getTransactions();
        if (records.length == 0) {
            System.out.println("No transactions found.");
            return;
        }
        System.out.println("\n===== TRANSACTION HISTORY =====");
        for (int i = 0; i < records.length; i++) {
            System.out.println(records[i]);
        }
    }

    private void searchTransaction(Scanner sc) {
        System.out.print("Enter transaction ID: ");
        int id = Integer.parseInt(sc.nextLine().trim());
        Transaction transaction = manager.findTransactionById(id);
        if (transaction == null) {
            System.out.println("Transaction not found.");
        } else {
            System.out.println(transaction);
        }
    }

    private void editTransaction(Scanner sc) throws InvalidTransactionException, InvalidAmountException {
        System.out.print("Enter transaction ID: ");
        int id = Integer.parseInt(sc.nextLine().trim());
        Transaction existing = manager.findTransactionById(id);
        if (existing == null) {
            throw new InvalidTransactionException("Transaction ID not found.");
        }
        System.out.println("Current transaction:");
        System.out.println(existing);
        System.out.println("\nEnter updated information:");
        enterTransaction(sc, existing.getType(), id);
    }

    private void deleteTransaction(Scanner sc) throws InvalidTransactionException, IOException {
        int id = Integer.parseInt(read(sc, "Enter transaction ID: "));
        Transaction existing = manager.findTransactionById(id);
        if (existing == null) {
            throw new InvalidTransactionException("Transaction ID not found.");
        }
        System.out.println(existing);
        if (readYesNo(sc, "Delete this transaction? (y/n): ")) {
            manager.deleteTransaction(id);
            saveTransactionChange("Transaction deleted.");
        } else {
            System.out.println("Deletion cancelled.");
        }
    }

    private void showSummary() {
        System.out.println("\n===== FINANCIAL SUMMARY =====");
        System.out.printf("Total Income: RM%.2f%n", manager.getTotalIncome());
        System.out.printf("Total Expenses: RM%.2f%n", manager.getTotalExpenses());
        System.out.printf("Remaining Balance: RM%.2f%n", manager.getBalance());
        System.out.println("Total Transactions: " + manager.getTransactionCount());
    }

    private void showMonthlySummary(Scanner sc) {
        YearMonth month = readMonth(sc);
        double income = manager.getMonthlyIncome(month);
        double expenses = manager.getMonthlyExpenses(month);
        System.out.println("\n===== MONTHLY SUMMARY =====");
        System.out.println("Month: " + month);
        System.out.printf("Monthly Income: RM%.2f%n", income);
        System.out.printf("Monthly Expenses: RM%.2f%n", expenses);
        System.out.printf("Monthly Net Cash Flow: RM%.2f%n", income - expenses);
        System.out.println("\nExpenses by category:");
        String[] categories = manager.getExpenseCategories();
        for (int i = 0; i < categories.length; i++) {
            double spent = manager.getTotalExpensesByCategory(categories[i], month);
            System.out.printf("%s: RM%.2f%n", categories[i], spent);
        }
    }
}
