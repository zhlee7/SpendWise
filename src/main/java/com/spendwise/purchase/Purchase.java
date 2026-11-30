package com.spendwise.purchase;

import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidPaymentPlanException;

/**
 * Stores the details of an item the user is thinking of buying.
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