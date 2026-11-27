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

public class FileManager {
    
    //Add instance variables 
    private static final TransactionFileStore transactionStore = new TransactionFileStore();
    private static final String HISTORY_FILE = "data/purchase_history.txt";
    
    //Write data into a text file
    public static void saveData(String filename, String[] data, int count) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename))){
            for (int i = 0; i<count; i++){
                writer.write(data[i]);
                writer.newLine();
            }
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
    public static void savePurchaseHistory(PurchaseHistoryManager manager) throws IOException{
        
        PurchaseRecord[] records = manager.getRecords();
        int count = manager.getCount();
        String[] data = new String[count];
        
        for (int i = 0; i<count; i++){
            PurchaseRecord r = records[i];
            data[i] = encodeField(r.getDate()) + "|" 
                    + encodeField(r.getItemName()) + "|" 
                    + r.getPrice() + "|" 
                    + encodeField(r.cashResult()) + "|" 
                    + encodeField(r.savingResult()) + "|" 
                    + encodeField(r.installmentResult()) + "|" 
                    + encodeField(r.recommendation());
        }
        
        Files.createDirectories(Path.of("data"));
        saveData(HISTORY_FILE, data, count);
    }
    
    //Load purchase history 
    public static PurchaseHistoryManager loadPurchaseHistory() throws IOException{
        
        PurchaseHistoryManager manager = new PurchaseHistoryManager();
        String[] data = new String[100];
        int count = loadData(HISTORY_FILE, data);
        
        for (int i = 0; i<count; i++){
            String[] parts = data[i].split("\\|", -1);
            
            if (parts.length!=7){
                throw new IOException("Invalid purchase history format.");
            }
            
            try {
                String date = decodeField(parts[0]);
                String itemName = decodeField(parts[1]);
                double price = Double.parseDouble(parts[2]);
                String cashResult = decodeField(parts[3]);
                String savingsResult = decodeField(parts[4]);
                String installmentResult = decodeField(parts[5]);
                String recommendation = decodeField(parts[6]);

                if (!Double.isFinite(price) || price <= 0) {
                    throw new IllegalArgumentException("Invalid purchase price.");
                }
                
                PurchaseRecord record = new PurchaseRecord(
                    date,
                    itemName,
                    price,
                    cashResult,
                    savingsResult,
                    installmentResult,
                    recommendation
                );
                
                manager.addRecord(record);
            } catch (IllegalArgumentException | IllegalStateException e){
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
}
