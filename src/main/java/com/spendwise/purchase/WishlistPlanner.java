package com.spendwise.purchase;

import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidPaymentPlanException;
import java.time.LocalDate;

/**
 * Works out when each wishlist item can be bought and which to buy first.
 * Each item is checked on its own against the current finances.
 * @author irene
 */
public class WishlistPlanner {

    private final WishlistManager wishlist;
    private final PurchaseAnalyzer analyzer;

    public WishlistPlanner(WishlistManager wishlist, PurchaseAnalyzer analyzer) {
        this.wishlist = wishlist;
        this.analyzer = analyzer;
    }

    // Run the normal purchase analysis for one wishlist item
    public PurchaseAnalysis analyse(WishlistItem item)
            throws InvalidAmountException, InvalidPaymentPlanException {
        Purchase purchase = new Purchase(item.getName(), Purchase.guessCategory(item.getName()), item.getPrice());
        return analyzer.analyze(purchase, item.getInstalmentMonths(),
                item.getInstalmentPayment(), analyzer.estimateMonthlyAvailableFunds());
    }

    // Earliest date the item can be bought sensibly (null = not possible yet)
    public LocalDate getBuyDate(PurchaseAnalysis analysis) {
        PaymentOption best = analysis.getRecommendedOption();
        if (best == null) {
            return null;
        }
        if (best instanceof SavingsPlan) {
            int months = ((SavingsPlan) best).getMonthsToSave(
                    analysis.getAvailableSavings(), analysis.getMonthlyAvailableFunds());
            if (months < 0) {
                return null;
            }
            // "Save first" was chosen because buying today is not safe,
            // so the earliest buy date is at least one month away
            return LocalDate.now().plusMonths(Math.max(1, months));
        }
        return LocalDate.now();
    }

    // Short status shown next to each item
    public String getStatus(PurchaseAnalysis analysis) {
        PaymentOption best = analysis.getRecommendedOption();
        if (!analysis.hasEnoughData()) {
            return "Need data";
        }
        if (best == null) {
            return "Not yet";
        }
        if (best instanceof CashPayment) {
            return "Buy now";
        }
        if (best instanceof InstallmentPlan) {
            return "Instalment";
        }
        return "Save first";
    }

    // Item positions sorted by buy date (earliest first), cheaper first on ties.
    // Items that cannot be bought yet go last. Uses a simple selection sort.
    public int[] getPriorityOrder() throws InvalidAmountException, InvalidPaymentPlanException {
        int count = wishlist.getItemCount();
        int[] order = new int[count];
        LocalDate[] dates = new LocalDate[count];

        for (int i = 0; i < count; i++) {
            order[i] = i;
            dates[i] = getBuyDate(analyse(wishlist.getItem(i)));
        }

        for (int i = 0; i < count - 1; i++) {
            int best = i;
            for (int j = i + 1; j < count; j++) {
                if (comesBefore(order[j], order[best], dates)) {
                    best = j;
                }
            }
            int temp = order[i];
            order[i] = order[best];
            order[best] = temp;
        }
        return order;
    }

    private boolean comesBefore(int a, int b, LocalDate[] dates) {
        LocalDate dateA = dates[a];
        LocalDate dateB = dates[b];
        if (dateA == null && dateB == null) {
            return wishlist.getItem(a).getPrice() < wishlist.getItem(b).getPrice();
        }
        if (dateA == null) {
            return false;
        }
        if (dateB == null) {
            return true;
        }
        if (!dateA.equals(dateB)) {
            return dateA.isBefore(dateB);
        }
        return wishlist.getItem(a).getPrice() < wishlist.getItem(b).getPrice();
    }
}
