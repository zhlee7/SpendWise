package com.spendwise.purchase;

import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidPaymentPlanException;
import com.spendwise.storage.FileManager;
import java.io.File;
import java.io.IOException;

/**
 * Stores the user's wishlist in a plain array and saves it to a text file.
 * @author irene
 */
public class WishlistManager {

    public static final String DEFAULT_FILE = "data/wishlist.txt";
    private static final int MAX_ITEMS = 50;

    private final WishlistItem[] items = new WishlistItem[MAX_ITEMS];
    private int itemCount = 0;
    private final String fileName;

    public WishlistManager() {
        this(DEFAULT_FILE);
    }

    public WishlistManager(String fileName) {
        this.fileName = fileName;
    }

    // Add a new item, or replace an item with the same name
    public void addItem(WishlistItem item) throws InvalidPaymentPlanException {
        int existing = findIndex(item.getName());
        if (existing != -1) {
            items[existing] = item;
            return;
        }
        if (itemCount >= items.length) {
            throw new InvalidPaymentPlanException("Your wishlist is full (" + MAX_ITEMS + " items).");
        }
        items[itemCount] = item;
        itemCount++;
    }

    // Remove the item at this position and shift the rest left
    public void removeItem(int index) throws InvalidPaymentPlanException {
        if (index < 0 || index >= itemCount) {
            throw new InvalidPaymentPlanException("Wishlist item not found.");
        }
        for (int i = index; i < itemCount - 1; i++) {
            items[i] = items[i + 1];
        }
        itemCount--;
        items[itemCount] = null;
    }

    public WishlistItem getItem(int index) {
        if (index < 0 || index >= itemCount) {
            throw new IndexOutOfBoundsException("Invalid wishlist index.");
        }
        return items[index];
    }

    public int getItemCount() {
        return itemCount;
    }

    // Find an item by name (not case-sensitive), -1 if not found
    public int findIndex(String name) {
        for (int i = 0; i < itemCount; i++) {
            if (items[i].getName().equalsIgnoreCase(name.trim())) {
                return i;
            }
        }
        return -1;
    }

    // Save all items using Member B's FileManager
    public void save() throws IOException {
        File parent = new File(fileName).getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create folder for " + fileName);
        }
        String[] lines = new String[itemCount];
        for (int i = 0; i < itemCount; i++) {
            lines[i] = items[i].toFileLine();
        }
        FileManager.saveData(fileName, lines, itemCount);
    }

    // Load items saved earlier; invalid lines are skipped. Returns the number skipped.
    public int load() throws IOException {
        String[] lines = new String[MAX_ITEMS];
        int count = FileManager.loadData(fileName, lines);
        int skipped = 0;
        itemCount = 0;

        for (int i = 0; i < count; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                addItem(WishlistItem.fromFileLine(lines[i]));
            } catch (InvalidAmountException | InvalidPaymentPlanException e) {
                skipped++;
            }
        }
        return skipped;
    }
}
