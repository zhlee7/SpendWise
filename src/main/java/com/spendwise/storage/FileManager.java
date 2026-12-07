//To store user's savings goals and savings progress
package com.spendwise.storage;

import java.io.File;
import java.io.FileWriter;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.BufferedReader;
import java.io.IOException;
import com.spendwise.transaction.TransactionManager;
import com.spendwise.transaction.TransactionFileStore;
import com.spendwise.history.PurchaseHistoryManager;
import com.spendwise.history.PurchaseRecord;
import java.nio.file.Files;
import java.nio.file.Path;
import com.spendwise.budget.Budget;
import com.spendwise.budget.BudgetManager;
import com.spendwise.budget.FinancialSettings;
import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidBudgetException;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.nio.file.StandardCopyOption;

/**
 * @author eeling
 */
public class FileManager {
    
    //Add instance variables 
    private static final TransactionFileStore transactionStore = new TransactionFileStore();
    private static final String HISTORY_FILE = "data/purchase_history.txt";
    private static final String BUDGET_FILE = "data/budgets.txt";
    private static final String SETTINGS_FILE = "data/settings.txt";
    
    //Write data into a text file
    public static void saveData(String filename, String[] data, int count) throws IOException {

        // Validate the input
        if (data == null || count < 0 || count > data.length) {
            throw new IOException("Invalid data or record count.");
        }

        // Get the destination file path
        Path target = Path.of(filename).toAbsolutePath();

        // Create the parent directory if it does not exist
        Files.createDirectories(target.getParent());

        // Create a temporary file in the same directory
        Path temp = Files.createTempFile(
            target.getParent(),
            "spendwise-",
            ".tmp");

        try {

            // Write all data into the temporary file
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(temp.toFile()))) {
                for (int i = 0; i < count; i++) {
                    if (data[i] == null) {
                        throw new IOException("Missing data at record " + i);
                    }
                    writer.write(data[i]);
                    writer.newLine();
                }
            }

            // Replace the original file after successful writing
            Files.move(
                temp,
                target,
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE);

        } catch (IOException | RuntimeException e) {

            // Remove the temporary file if saving fails
            try {
                Files.deleteIfExists(temp);
            } catch (IOException cleanupError) {
                e.addSuppressed(cleanupError);
            }
            
            // Pass the exception back to the calling method
            throw e;
        }
    }
    
    //Load data from a texts file 
    public static int loadData(String filename, String[] data) throws IOException {
        File file = new File(filename);
        int count = 0;
        
        //First time using the application
        if (!file.exists()){
            return 0;
        }
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))){
            String line;
            while ((line = reader.readLine()) != null){
                if (count >= data.length){
                    throw new IOException("Storage array is full.");
                }
                
                data[count] = line;
                count++;
            }
        }
        return count;
    }
    
    //Save transaction records
    public static void saveTransactions(TransactionManager manager) throws IOException{
        transactionStore.save(manager);
    }
    
    //Load transaction records
    public static TransactionManager loadTransactions() throws IOException{
        return transactionStore.load();
    }
    
    //Save purchase history
    public static void savePurchaseHistory(PurchaseHistoryManager manager) throws IOException {

        PurchaseRecord[] records = manager.getRecords();
        int count = manager.getCount();
        String[] data = new String[count];

        for (int i = 0; i < count; i++) {
            PurchaseRecord r = records[i];
            
            data[i] = encodeField(r.getDate()) + "|"
                + encodeField(r.getItemName()) + "|"
                + r.getPrice() + "|"
                + encodeField(r.cashResult()) + "|"
                + encodeField(r.savingResult()) + "|"
                + encodeField(r.installmentResult()) + "|"
                + encodeField(r.recommendation()) + "|"
                + encodeField(r.getCategory()) + "|"
                + encodeField(r.getAiAdvice()) + "|"
                + encodeField(r.getAdvisorUsed());
        }

        Files.createDirectories(Path.of("data"));
        saveData(HISTORY_FILE, data, count);
    }
    
    //Load purchase history 
    public static PurchaseHistoryManager loadPurchaseHistory() throws IOException {

        PurchaseHistoryManager manager = new PurchaseHistoryManager();
        String[] data = new String[100];
        int count = loadData(HISTORY_FILE, data);

        for (int i = 0; i < count; i++) {
            String[] parts = data[i].split("\\|", -1);

            // Accept both old and new file formats
            if (parts.length != 7 && parts.length != 10) {
                throw new IOException("Invalid purchase history format.");
            }

            try {

                // Existing fields
                String date = decodeField(parts[0]);
                String itemName = decodeField(parts[1]);
                double price = Double.parseDouble(parts[2]);
                String cashResult = decodeField(parts[3]);
                String savingResult = decodeField(parts[4]);
                String installmentResult = decodeField(parts[5]);
                String recommendation = decodeField(parts[6]);
                String category = "Unknown";
                String aiAdvice = "";
                String advisorUsed = "";
                
                if (parts.length == 10) {
                    category = decodeField(parts[7]);
                    aiAdvice = decodeField(parts[8]);
                    advisorUsed = decodeField(parts[9]);
                }

                // Validate purchase price
                if (!Double.isFinite(price) || price <= 0) {
                    throw new IllegalArgumentException("Invalid purchase price.");
                }

                PurchaseRecord record = new PurchaseRecord(
                    date,
                    itemName,
                    price,
                    cashResult,
                    savingResult,
                    installmentResult,
                    recommendation,
                    category,
                    aiAdvice,
                    advisorUsed
                );

                manager.addRecord(record);

            } catch (IllegalArgumentException | IllegalStateException e) {
                throw new IOException("Unable to load purchase record.", e);
            }
        }

        return manager;
    }
    
    //encodeField method
    private static String encodeField(String text) throws IOException{
        if (text==null){
            throw new IOException("Missing purchase history field.");
        }
        
        return text.replace("%", "%25")
               .replace("|", "%7C")
               .replace("\n", "%0A")
               .replace("\r", "%0D");
    }
    
    //decodeField method
    private static String decodeField(String text){
        return text.replace("%0D", "\r")
               .replace("%0A", "\n")
               .replace("%7C", "|")
               .replace("%25", "%");
    }
    
    //Save budget records
    public static void saveBudgets(BudgetManager manager) throws IOException {

        Budget[] budgets = manager.getBudgets();
        int count = manager.getBudgetCount();
        String[] data = new String[count + 1];

        //Save the last prepared month
        YearMonth lastMonth = manager.getLastPreparedMonth();

        if (lastMonth == null) {
            data[0] = "LAST_PREPARED_MONTH|";
        } else {
            data[0] = "LAST_PREPARED_MONTH|" + lastMonth;
        }

        // Save budget records
        for (int i = 0; i < count; i++) {
            Budget b = budgets[i];

            data[i + 1] = b.getCategory() + "|"
                + b.getMonth() + "|"
                + b.getAmount() + "|"
                + b.getCarriedAmount() + "|"
                + b.isRollover();
        }

        Files.createDirectories(Path.of("data"));
        saveData(BUDGET_FILE, data, count + 1);
    }
    
    //Load budget records
    public static BudgetManager loadBudgets(TransactionManager transactionManager,FinancialSettings settings) throws IOException {

        BudgetManager manager = new BudgetManager(transactionManager, settings);
        String[] data = new String[1001];
        int count = loadData(BUDGET_FILE, data);
        int startIndex = 0;
        YearMonth lastMonth = null;

        try {

            // Read the header if it exists
            if (count > 0 && data[0].startsWith("LAST_PREPARED_MONTH|")) {
                String[] header = data[0].split("\\|", -1);

                if (header.length != 2) {
                    throw new IOException("Invalid budget header.");
                }

                if (!header[1].isEmpty()) {
                    lastMonth = YearMonth.parse(header[1]);
                }

                startIndex = 1;
            }

            // Restore budget records
            for (int i = startIndex; i < count; i++) {
                String[] parts = data[i].split("\\|", -1);

                if (parts.length != 5) {
                    throw new IOException("Invalid budget file format.");
                }

                String category = parts[0];
                YearMonth month = YearMonth.parse(parts[1]);
                double amount = Double.parseDouble(parts[2]);
                double carriedAmount = Double.parseDouble(parts[3]);
                boolean rollover = parseBoolean(parts[4]);
                manager.restoreBudget(category, month, amount, carriedAmount, rollover);
            }

            // Restore the last prepared month
            if (lastMonth != null) {
                manager.restoreLastPreparedMonth(lastMonth);
            }

        } catch (InvalidBudgetException | NumberFormatException | DateTimeParseException e) {
            throw new IOException("Unable to load budget data.", e);
        }

        return manager;
    }
    
    //Save financial settings
    public static void saveSettings(FinancialSettings settings) throws IOException {

        String[] data = new String[4];
        data[0] = "EmergencyReserve|" + settings.getEmergencyReserve();
        data[1] = "SavingsGoal|" + settings.getSavingsGoal();
        data[2] = "IncludeInAverage|" + settings.getIncludeInAverage();
        data[3] = "BudgetWarningPercentage|" + settings.getBudgetWarningPercentage();
        Files.createDirectories(Path.of("data"));

        saveData(SETTINGS_FILE, data, data.length);
    }
    
    //Load financial settings
    public static FinancialSettings loadSettings() throws IOException {

        FinancialSettings settings = new FinancialSettings();

        //First time using the application
        if (Files.notExists(Path.of(SETTINGS_FILE))) {
            return settings;
        }

        String[] data = new String[4];

        int count = loadData(SETTINGS_FILE, data);

        if (count != 4) {
            throw new IOException("Invalid settings file format.");
        }

        String[] expectedKeys = {
            "EmergencyReserve",
            "SavingsGoal",
            "IncludeInAverage",
            "BudgetWarningPercentage"
        };

        try {

            for (int i = 0; i < count; i++) {

                String[] parts = data[i].split("\\|", -1);

                if (parts.length != 2 || !parts[0].equals(expectedKeys[i])) {

                    throw new IOException("Invalid financial setting.");
                }

                switch (parts[0]) {

                    case "EmergencyReserve":

                        settings.setEmergencyReserve(Double.parseDouble(parts[1]));
                        break;

                    case "SavingsGoal":

                        settings.setSavingsGoal(Double.parseDouble(parts[1]));
                        break;

                    case "IncludeInAverage":

                        settings.setIncludeInAverage(parseBoolean(parts[1]));
                        break;

                    case "BudgetWarningPercentage":

                        settings.setBudgetWarningPercentage(Double.parseDouble(parts[1]));
                        break;
                }
            }

        } catch (InvalidAmountException | InvalidBudgetException | NumberFormatException e) {

            throw new IOException("Unable to load financial settings.", e);
        }

        return settings;
    }
    
    // Convert saved text into a valid boolean
    private static boolean parseBoolean(String value) throws IOException {

        if (value.equalsIgnoreCase("true")) {
            return true;
        } else if (value.equalsIgnoreCase("false")) {
            return false;
        } else {
            throw new IOException("Invalid boolean value.");
        }
    }
}
