package com.spendwise.report;

import com.spendwise.transaction.TransactionManager;
import com.spendwise.storage.FileManager;
import java.time.YearMonth;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * @author eeling
 */
public class ReportGenerator {
    
    //Generate monthly financial report
    public static String[] generateMonthlyReport(TransactionManager manager, YearMonth month){
        double income = manager.getMonthlyIncome(month);
        double expenses = manager.getMonthlyExpenses(month);
        double netCashFlow = income - expenses;
        
        String[] categories = manager.getExpenseCategories();
        String[] report = new String[9+categories.length];
        
        int count=0;
        
        report[count++] = "===== SPENDWISE MONTHLY REPORT =====";
        report[count++] = "Month: " + month;
        report[count++] = "";
        report[count++] = String.format(
                Locale.US, "Total Income: RM%.2f", income);

        report[count++] = String.format(
                Locale.US, "Total Expenses: RM%.2f", expenses);

        report[count++] = String.format(
                Locale.US, "Net Cash Flow: RM%.2f", netCashFlow);

        report[count++] = "";
        report[count++] = "===== EXPENSES BY CATEGORY =====";
        
        for (int i = 0; i < categories.length; i++) {

            double spent = manager.getTotalExpensesByCategory(
                    categories[i], month);

            report[count++] = String.format(
                    Locale.US, "%s: RM%.2f", categories[i], spent);
        }

        if (netCashFlow > 0) {
            report[count++] = "Status: Monthly Surplus";
        } else if (netCashFlow < 0) {
            report[count++] = "Status: Monthly Shortfall";
        } else {
            report[count++] = "Status: Balanced";
        }

        return report;
    }

    // Export monthly financial report
    public static String exportMonthlyReport(
            TransactionManager manager, YearMonth month)
            throws IOException {

        String[] report = generateMonthlyReport(manager, month);

        Files.createDirectories(Path.of("data", "reports"));

        String filename = "data/reports/report-" + month + ".txt";

        FileManager.saveData(filename, report, report.length);

        return filename;
    }
}
