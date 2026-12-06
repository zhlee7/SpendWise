package com.spendwise.purchase;

import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidPaymentPlanException;

/**
 * Stores the details of an item the user is thinking of buying.
 * @author irene
 */
public class Purchase {

    private final String itemName;
    private final String category;
    private final double price;

    // Constructor
    public Purchase(String itemName, String category, double price)
            throws InvalidAmountException, InvalidPaymentPlanException {

        // Validate item name
        if (itemName == null || itemName.trim().isEmpty()) {
            throw new InvalidPaymentPlanException("Item name cannot be empty.");
        }

        // Prevent breaking the text file format
        if (itemName.contains("|")) {
            throw new InvalidPaymentPlanException("Item name cannot contain '|'.");
        }

        // Validate price
        if (!Double.isFinite(price) || price <= 0) {
            throw new InvalidAmountException("Price must be greater than RM0.");
        }

        this.itemName = itemName.trim();
        this.category = (category == null || category.trim().isEmpty())
                ? "Others" : category.trim();
        this.price = price;
    }

    // Keywords for guessing the category from the item name.
    // Categories match TransactionManager's expense categories.
    private static final String[] CATEGORIES = {"Shopping", "Entertainment", "Transport", "Food"};
    private static final String[][] KEYWORDS = {
        {"laptop", "computer", "pc", "phone", "iphone", "smartphone", "tablet", "ipad", "headphone",
         "headphones", "earphone", "earphones", "earbuds", "airpods", "watch", "smartwatch", "camera",
         "keyboard", "mouse", "monitor", "printer", "speaker", "charger", "shoe", "shoes", "sneaker",
         "sneakers", "bag", "backpack", "clothes", "shirt", "jacket", "dress", "jeans", "book", "books",
         "textbook", "calculator", "chair", "desk", "lamp", "furniture", "perfume", "makeup", "skincare"},
        {"movie", "movies", "cinema", "concert", "ticket", "tickets", "game", "games", "console", "ps5",
         "playstation", "xbox", "nintendo", "netflix", "spotify", "subscription", "trip", "holiday",
         "vacation", "karaoke", "festival", "guitar"},
        {"bike", "bicycle", "motorcycle", "motorbike", "scooter", "car", "grab", "bus", "train", "flight",
         "petrol", "helmet", "taxi"},
        {"food", "meal", "meals", "dinner", "lunch", "breakfast", "buffet", "coffee", "groceries",
         "grocery", "snack", "snacks", "restaurant", "cake"}
    };

    // Guess the category from the item name, e.g. "Gaming laptop" -> "Shopping".
    // Returns "Others" when no keyword matches.
    public static String guessCategory(String itemName) {
        if (itemName == null) {
            return "Others";
        }
        String[] words = itemName.toLowerCase().split("[^a-z0-9]+");
        for (int c = 0; c < KEYWORDS.length; c++) {
            for (int w = 0; w < words.length; w++) {
                for (int k = 0; k < KEYWORDS[c].length; k++) {
                    if (words[w].equals(KEYWORDS[c][k])) {
                        return CATEGORIES[c];
                    }
                }
            }
        }
        return "Others";
    }

    // Getter methods
    public String getItemName() {
        return itemName;
    }

    public String getCategory() {
        return category;
    }

    public double getPrice() {
        return price;
    }

    // Display purchase information
    @Override
    public String toString() {
        return String.format("%s (%s) - RM %.2f", itemName, category, price);
    }
}