package com.spendwise;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Scanner;
import com.spendwise.history.PurchaseHistoryManager;
import com.spendwise.history.PurchaseRecord;
import com.spendwise.report.ReportGenerator;
import com.spendwise.storage.FileManager;

/**
 * Console presentation for reports and saved purchase analyses.
 * @author ziaho
 */
public class ConsoleReportMenu {

    private final AppContext context;

    public ConsoleReportMenu(AppContext context) {
        this.context = context;
    }

    public void reportMenu(Scanner sc) {
        while (true) {
            System.out.println("\n===== MONTHLY FINANCIAL REPORTS =====");
            System.out.println("1. Preview Monthly Report");
            System.out.println("2. Export Monthly Report");
            System.out.println("0. Back to Reports and Purchase History");

            try {
                switch (read(sc, "Enter choice: ")) {
                    case "1":
                        previewReport(readMonth(sc));
                        break;
                    case "2":
                        exportReport(sc, readMonth(sc));
                        break;
                    case "0":
                        return;
                    default:
                        System.out.println("Invalid choice.");
                }
            } catch (DateTimeParseException e) {
                System.out.println("Invalid month format. Use YYYY-MM.");
            } catch (IOException e) {
                System.out.println("Unable to export report: " + e.getMessage());
            }
        }
    }

    private void previewReport(YearMonth month) {
        String[] report = ReportGenerator.generateMonthlyReport(context.transactions, month);
        System.out.println();
        for (String line : report) {
            System.out.println(line);
        }
    }

    private void exportReport(Scanner sc, YearMonth month) throws IOException {
        Path destination = Path.of("data", "reports", "report-" + month + ".txt");

        if (Files.exists(destination) && !readYesNo(sc, "A report already exists. Replace it? (y/n): ")) {
            System.out.println("Export cancelled.");
            return;
        }

        String filename = ReportGenerator.exportMonthlyReport(context.transactions, month);
        System.out.println("Report exported successfully!");
        System.out.println(Path.of(filename).toAbsolutePath());
    }

    public void historyMenu(Scanner sc) {
        while (true) {
            System.out.println("\n===== PURCHASE HISTORY =====");
            System.out.println("1. View All Records");
            System.out.println("2. View Record Details");
            System.out.println("3. Delete Record");
            System.out.println("0. Back to Reports and Purchase History");

            try {
                switch (read(sc, "Enter choice: ")) {
                    case "1":
                        showRecords();
                        break;
                    case "2":
                        int index = selectRecord(sc);
                        if (index != -1) {
                            showDetails(context.history.getRecord(index));
                        }
                        break;
                    case "3":
                        deleteRecord(sc);
                        break;
                    case "0":
                        return;
                    default:
                        System.out.println("Invalid choice.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid record number.");
            } catch (IOException e) {
                System.out.println("Unable to save purchase history: " + e.getMessage());
                System.out.println("Original purchase history retained.");
            }
        }
    }

    private void showRecords() {
        PurchaseRecord[] records = context.history.getRecords();
        if (records.length == 0) {
            System.out.println("No purchase history records found.");
            return;
        }

        System.out.println("\n===== SAVED PURCHASE ANALYSES =====");
        for (int i = 0; i < records.length; i++) {
            PurchaseRecord record = records[i];
            System.out.printf(Locale.ROOT, "%d. %s | %s | RM%.2f%n", i + 1, record.getDate(), record.getItemName(), record.getPrice());
        }
    }

    private int selectRecord(Scanner sc) {
        showRecords();
        if (context.history.getCount() == 0) {
            return -1;
        }

        int number = Integer.parseInt(read(sc, "Select record number (0 to cancel): "));
        if (number == 0) {
            return -1;
        }
        if (number < 1 || number > context.history.getCount()) {
            System.out.println("Invalid record number.");
            return -1;
        }
        return number - 1;
    }

    private void showDetails(PurchaseRecord record) {
        System.out.println("\n===== PURCHASE ANALYSIS DETAILS =====");
        System.out.println("Date: " + display(record.getDate()));
        System.out.println("Item: " + display(record.getItemName()));
        System.out.println("Category: " + display(record.getCategory()));
        System.out.printf(Locale.ROOT, "Price: RM%.2f%n", record.getPrice());
        System.out.println("Cash payment: " + display(record.cashResult()));
        System.out.println("Savings plan: " + display(record.savingResult()));
        System.out.println("Instalment plan: " + display(record.installmentResult()));
        System.out.println("Recommendation: " + display(record.recommendation()));
        System.out.println("Advisor: " + display(record.getAdvisorUsed()));
        System.out.println("Saved AI advice:\n" + display(record.getAiAdvice()));
    }

    // Save first, following the existing PurchaseHistoryPage approach.
    private void deleteRecord(Scanner sc) throws IOException {
        int index = selectRecord(sc);
        if (index == -1) {
            return;
        }

        PurchaseRecord record = context.history.getRecord(index);
        if (!readYesNo(sc, "Delete analysis for " + record.getItemName() + "? No transactions will be deleted. (y/n): ")) {
            System.out.println("Deletion cancelled.");
            return;
        }

        PurchaseHistoryManager updated = new PurchaseHistoryManager();
        PurchaseRecord[] records = context.history.getRecords();
        for (int i = 0; i < records.length; i++) {
            if (i != index) {
                updated.addRecord(records[i]);
            }
        }

        FileManager.savePurchaseHistory(updated);
        context.history.deteleRecord(index);
        System.out.println("Purchase record deleted successfully.");
    }

    private YearMonth readMonth(Scanner sc) {
        String value = read(sc, "Month (YYYY-MM, blank for current): ");
        return value.isEmpty() ? YearMonth.now() : YearMonth.parse(value);
    }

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

    private String display(String value) {
        return value == null || value.trim().isEmpty() ? "N/A" : value;
    }
}
