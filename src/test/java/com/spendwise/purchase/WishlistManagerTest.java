package com.spendwise.purchase;

import java.io.File;
import java.io.FileWriter;
import java.time.LocalDate;

/**
 * Checks saving, loading and removing wishlist items (run this file directly).
 * @author irene
 */
public class WishlistManagerTest {

    public static void main(String[] args) throws Exception {
        File temp = File.createTempFile("wishlist-test", ".txt");
        temp.deleteOnExit();

        WishlistManager wishlist = new WishlistManager(temp.getPath());
        wishlist.addItem(new WishlistItem("Laptop", 1800, 6, 310, LocalDate.now()));
        wishlist.addItem(new WishlistItem("Headphones", 250, 0, 0, LocalDate.now()));
        wishlist.addItem(new WishlistItem("laptop", 1700, 0, 0, LocalDate.now())); // replaces Laptop
        wishlist.save();
        System.out.println("Saved items: " + wishlist.getItemCount() + " (expected 2)");

        // Add a broken line to the file to test error handling
        try (FileWriter writer = new FileWriter(temp, true)) {
            writer.write("Broken line without enough fields\n");
        }

        WishlistManager reloaded = new WishlistManager(temp.getPath());
        int skipped = reloaded.load();
        System.out.println("Loaded items: " + reloaded.getItemCount() + ", skipped: " + skipped
                + " (expected 2, 1)");
        System.out.println("First item: " + reloaded.getItem(0).getName() + " RM"
                + reloaded.getItem(0).getPrice() + " (expected laptop RM1700.0)");

        reloaded.removeItem(0);
        System.out.println("After remove: " + reloaded.getItemCount() + " -> "
                + reloaded.getItem(0).getName() + " (expected 1 -> Headphones)");

        try {
            new WishlistItem("Bad|Name", 100, 0, 0, null);
        } catch (Exception e) {
            System.out.println("Caught: " + e.getMessage());
        }
        try {
            reloaded.removeItem(5);
        } catch (Exception e) {
            System.out.println("Caught: " + e.getMessage());
        }
    }
}
