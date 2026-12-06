package com.spendwise.ai;

import com.spendwise.purchase.CashPayment;
import com.spendwise.purchase.InstallmentPlan;
import com.spendwise.purchase.PaymentOption;
import com.spendwise.purchase.PurchaseAnalysis;
import com.spendwise.purchase.SavingsPlan;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Offline advisor that gives advice as a short list of key facts.
 * Always works, so it is used when the online AI is unavailable.
 * @author irene
 */
public class RuleBasedAdvisor extends AIAdvisor {

    private static final double DAILY_CUT = 5;   // suggested saving per day

    @Override
    public String getName() {
        return "Offline Advisor";
    }

    @Override
    public String getPurchaseAdvice(PurchaseAnalysis analysis) {

        PaymentOption recommended = analysis.getRecommendedOption();
        double savings = analysis.getAvailableSavings();
        double monthlyFunds = analysis.getMonthlyAvailableFunds();
        String advice = "";

        // 1. Verdict
        if (!analysis.hasEnoughData()) {
            advice += line("Verdict", "Can't tell yet");
            advice += line("Reason", "No spending recorded this month, so I can't predict safely");
            advice += line("Tip", "Add a few expenses first, then ask again");
            return advice.trim();
        } else if (recommended == null) {
            advice += line("Verdict", "Don't buy yet");
            advice += line("Reason", "Not enough savings, and nothing left to save each month");
        } else if (recommended instanceof CashPayment) {
            advice += line("Verdict", "Buy now with cash");
        } else if (recommended instanceof SavingsPlan) {
            advice += line("Verdict", "Save first");
        } else {
            advice += line("Verdict", "Use instalment");
        }

        // 2. Target date and extra cost of the recommended option
        if (recommended instanceof SavingsPlan) {
            SavingsPlan plan = (SavingsPlan) recommended;
            int months = Math.max(1, plan.getMonthsToSave(savings, monthlyFunds));

            advice += line("Target date", formatDate(LocalDate.now().plusMonths(months))
                    + " (save " + money(monthlyFunds) + "/mo for " + plural(months, "month") + ")");
            advice += line("Extra cost", money(0) + " (same as cash price)");

            // 3. Faster goal: spend a little less every day
            int fasterMonths = Math.max(1, plan.getMonthsToSave(savings, monthlyFunds + DAILY_CUT * 30));
            if (fasterMonths < months) {
                advice += line("Faster goal", "Cut " + money(DAILY_CUT) + "/day -> buy "
                        + plural(months - fasterMonths, "month") + " earlier ("
                        + formatDate(LocalDate.now().plusMonths(fasterMonths)) + ")");
            }

        } else if (recommended instanceof InstallmentPlan) {
            InstallmentPlan plan = (InstallmentPlan) recommended;

            advice += line("Target date", "Today (" + money(plan.getMonthlyPayment())
                    + "/mo for " + plural(plan.getMonths(), "month") + ")");
            advice += line("Extra cost", money(plan.getExtraCost()) + " more than cash price");

        } else if (recommended instanceof CashPayment) {
            advice += line("Target date", "Today");
            advice += line("Extra cost", money(0));
        }

        // 4. Money available now (emergency reserve already protected)
        advice += line("Safe to spend", money(savings) + " now (reserve + rest of month kept)");
        advice += line("Monthly spare", "~" + money(monthlyFunds) + " (estimate, not guaranteed)");

        // 5. Instalment check, if the user entered one and it was not chosen
        for (int i = 0; i < analysis.getOptionCount(); i++) {
            PaymentOption option = analysis.getOption(i);

            if (option instanceof InstallmentPlan && option != recommended) {
                InstallmentPlan plan = (InstallmentPlan) option;
                double over = plan.getMonthlyPayment() - monthlyFunds;

                if (plan.getMonthlyPayment() > savings) {
                    advice += line("Instalment", "Can't safely pay the first "
                            + money(plan.getMonthlyPayment()) + " now");
                } else if (over > 0) {
                    advice += line("Instalment", money(over) + "/mo over your budget");
                } else if (plan.getExtraCost() > 0.01) {
                    advice += line("Instalment", "Fits budget, but costs "
                            + money(plan.getExtraCost()) + " more");
                } else {
                    advice += line("Instalment", "Fits budget, but leaves you short this month");
                }
            }
        }

        return advice.trim();
    }

    @Override
    public String getSpendingAdvice(SpendingSummary summary) {

        // Not enough data
        if (summary.getAverageDailySpending() <= 0) {
            return line("Status", "Not enough data yet")
                 + line("Tip", "Record a few days of expenses first").trim();
        }

        String advice = "";
        LocalDate survivalDate = summary.getSurvivalDate();

        // 1. Status
        if (survivalDate.isBefore(YearMonth.now().atEndOfMonth())) {
            advice += line("Status", "Money runs out on " + formatDate(survivalDate));
        } else {
            advice += line("Status", "On track this month");
        }

        // 2. Daily budget and actual spending
        advice += line("Daily budget", money(summary.getRecommendedDailyLimit())
                + "/day (" + plural(summary.getDaysRemaining(), "day") + " left)");
        advice += line("Avg spending", money(summary.getAverageDailySpending()) + "/day");

        // 3. Biggest category, compared with last month
        int top = summary.getTopCategoryIndex();
        if (top != -1 && summary.getMonthlyExpenses() > 0) {
            String category = summary.getCategory(top);
            double percent = summary.getCategoryTotal(top)
                    / summary.getMonthlyExpenses() * 100;
            String details = String.format("%.0f%% of total", percent);

            double lastMonth = summary.getLastMonthTotal(top);
            if (lastMonth > 0) {
                double change = summary.getCategoryTotal(top) - lastMonth;
                String sign = change >= 0 ? "+" : "-";
                details += ", " + sign + money(Math.abs(change)) + " vs last month";
            }

            advice += line("Top category", category + " (" + details + ")");

            // 4. Tip
            advice += line("Tip", getTipForCategory(category));
        }

        return advice.trim();
    }

    @Override
    public String answerQuestion(String question, SpendingSummary summary) {
        // Purchases, spending and the wishlist are handled by Java, so they still work offline.
        // Only open questions like this one need the online AI.
        return line("Offline mode", "Online AI is not available, but I can still help with:")
             + line("Purchases", "Any question with a price, e.g. \"Can I afford a laptop for RM1800?\" "
                     + "or \"Phone RM2400 or 12 x RM210\"")
             + line("Spending", "e.g. \"How is my spending?\", \"Will my allowance last?\", "
                     + "\"Am I over budget?\"")
             + line("Wishlist", "e.g. \"What should I buy first?\"")
             + line("Other", "General money questions need the online AI (internet + API key)").trim();
    }

    // One row of the list, e.g. "Verdict      : Save first"
    private String line(String label, String value) {
        return String.format("%-13s: %s%n", label, value);
    }

    // Same format as the Dashboard (RM1,234.56) so numbers match on every page
    private String money(double amount) {
        return String.format(java.util.Locale.ROOT, "RM%,.2f", amount);
    }

    // e.g. plural(1, "month") -> "1 month", plural(4, "month") -> "4 months"
    private String plural(int count, String word) {
        return count + " " + word + (count == 1 ? "" : "s");
    }

    // Short date such as "29 Nov 2026"
    private String formatDate(LocalDate date) {
        String month = date.getMonth().toString();   // e.g. NOVEMBER
        return date.getDayOfMonth() + " "
                + month.charAt(0) + month.substring(1, 3).toLowerCase()
                + " " + date.getYear();
    }

    // One short saving tip for each spending category
    private String getTipForCategory(String category) {

        if (category.equalsIgnoreCase("Food")) {
            return "Pack meals a few times a week to cut food costs";
        } else if (category.equalsIgnoreCase("Transport")) {
            return "Use campus buses or carpool to cut transport costs";
        } else if (category.equalsIgnoreCase("Shopping")) {
            return "Wait 24 hours before buying non-essential items";
        } else if (category.equalsIgnoreCase("Entertainment")) {
            return "Look for free campus events instead of paid outings";
        }

        return "Review these expenses and cut what you don't need";
    }
}