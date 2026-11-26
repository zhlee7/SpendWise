/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.transaction;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import com.spendwise.exception.InvalidTransactionException;
/**
 * Saves and loads transaction data using a text file.
 * @author ziaho
 */
public class TransactionFileStore {
    private final Path path = Path.of("data", "transactions.txt");

    // Save transaction records to a text file.
    public void save(TransactionManager manager) throws IOException {

        // Create the data folder if it does not exist.
        Files.createDirectories(path.getParent());

        Path tempPath = path.resolveSibling("transactions.tmp");

        // Write to a temporary file first.
        try (BufferedWriter writer = Files.newBufferedWriter(tempPath)) {

            writer.write("NEXT_ID|" + manager.getNextId());
            writer.newLine();

            Transaction[] records = manager.getTransactions();

            for (int i = 0; i < records.length; i++) {
                Transaction t = records[i];
                writer.write(t.getId() + "|" + t.getType() + "|" + t.getDate() + "|" + 
                             t.getCategory() + "|" + t.getAmount() + "|" + t.getDescription());
                writer.newLine();
            }
        }

        // Replace the old file after writing successfully.
        Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING);
    }

    // Load transaction records from a text file.
    public TransactionManager load() throws IOException {

        TransactionManager manager = new TransactionManager();

        // Return an empty manager if no saved file exists.
        if (!Files.exists(path)) {
            return manager;
        }

        try (BufferedReader reader = Files.newBufferedReader(path)) {

            String header = reader.readLine();

            if (header == null || !header.startsWith("NEXT_ID|")) {
                throw new IOException("Invalid transaction file header.");
            }

            int savedNextId = Integer.parseInt(header.substring(8));

            String line;

            // Read each transaction line.
            while ((line = reader.readLine()) != null) {

                String[] parts = line.split("\\|", -1);

                if (parts.length != 6) {
                    throw new IOException("Invalid transaction record.");
                }

                int id = Integer.parseInt(parts[0]);
                String type = parts[1];
                LocalDate date = LocalDate.parse(parts[2]);
                String category = parts[3];
                double amount = Double.parseDouble(parts[4]);
                String description = parts[5];

                manager.restoreTransaction(id, type, date, category, amount, description);
            }

            manager.restoreNextId(savedNextId);

        } catch (InvalidTransactionException | RuntimeException e) {
            throw new IOException("Unable to load transaction data.", e);
        }

        return manager;
    }
}
