/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise;

import java.io.IOException;
import com.spendwise.transaction.TransactionManager;
import com.spendwise.transaction.TransactionFileStore;
import com.spendwise.budget.BudgetManager;
import com.spendwise.budget.FinancialSettings;
import com.spendwise.survival.SurvivalPredictor;
import com.spendwise.survival.PurchaseSimulation;
import com.spendwise.purchase.PurchaseAnalyzer;
import com.spendwise.purchase.WishlistManager;
import com.spendwise.purchase.WishlistPlanner;
import com.spendwise.history.PurchaseHistoryManager;
import com.spendwise.storage.FileManager;
import com.spendwise.ai.AdvisorService;
import com.spendwise.ai.OnlineAIAdvisor;
import com.spendwise.ai.RuleBasedAdvisor;
import com.spendwise.exception.InvalidBudgetException;
/**
 *initialize and manage shared application components
 * @author ziaho
 */
public class AppContext {
    public final TransactionFileStore store;
    public final TransactionManager transactions;
    public final FinancialSettings settings;
    public final BudgetManager budgets;
    public final SurvivalPredictor predictor;
    public final PurchaseSimulation simulation;
    public final PurchaseAnalyzer purchaseAnalyzer;
    public final PurchaseHistoryManager history;
    public final AdvisorService advisor;
    public final WishlistManager wishlist;
    public final WishlistPlanner wishlistPlanner;
    private final int skippedWishlistRecords;

    // Initialize shared application data and backend services
    public AppContext() throws IOException, InvalidBudgetException {

        // Load saved transactions
        store = new TransactionFileStore();
        transactions = store.load();

        // Load financial settings
        settings = FileManager.loadSettings();

        // Load budgets using shared transactions and settings
        budgets = FileManager.loadBudgets(transactions, settings);

        // Load purchase history
        history = FileManager.loadPurchaseHistory();

        // Load saved wishlist items
        wishlist = new WishlistManager();

        skippedWishlistRecords = wishlist.load();

        if (skippedWishlistRecords > 0) {
            System.out.println("Warning: " + skippedWishlistRecords + " invalid wishlist record(s) skipped.");
        }

        // Prepare automatic budget rollover
        if (budgets.prepareCurrentMonth()) {
            FileManager.saveBudgets(budgets);
        }

        // Initialize money survival predictor
        predictor = new SurvivalPredictor(transactions);

        // Initialize purchase impact simulation
        simulation = new PurchaseSimulation(predictor, settings);

        // Initialize purchase advisor
        purchaseAnalyzer = new PurchaseAnalyzer(transactions, predictor, settings);

        // Initialize wishlist planner
        wishlistPlanner = new WishlistPlanner(wishlist, purchaseAnalyzer);

        // Initialize online AI advisor and offline fallback
        advisor = new AdvisorService(new OnlineAIAdvisor(), new RuleBasedAdvisor());
    }

    // Return the number of invalid wishlist records skipped during startup
    public int getSkippedWishlistRecords() {
        return skippedWishlistRecords;
    }

    // Save all application data
    public void saveAll() throws IOException {

        store.save(transactions);
        FileManager.saveBudgets(budgets);
        FileManager.saveSettings(settings);
        FileManager.savePurchaseHistory(history);
        wishlist.save();
    }
}
