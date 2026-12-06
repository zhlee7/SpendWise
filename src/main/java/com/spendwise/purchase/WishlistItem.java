package com.spendwise.purchase;

import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidPaymentPlanException;
import java.time.LocalDate;

/**
 * An item the user wants to buy later.
 * @author irene
 */
public class WishlistItem {

    private final String name;
    private final double price;
    private final int instalmentMonths;          // 0 = no instalment offer
    private final double instalmentPayment;
    private final LocalDate dateAdded;

    // Constructor
    public WishlistItem(String name, double price, int instalmentMonths,
                        double instalmentPayment, LocalDate dateAdded)
            throws InvalidAmountException, InvalidPaymentPlanException {

        if (name == null || name.trim().isEmpty()) {
            throw new InvalidPaymentPlanException("Item name cannot be empty.");
        }
        if (name.contains("|") || name.contains("\n")) {
            throw new InvalidPaymentPlanException("Item name cannot contain '|' or line breaks.");
        }
        if (!Double.isFinite(price) || price <= 0) {
            throw new InvalidAmountException("Price must be greater than RM0.");
        }
        if (instalmentMonths < 0 || instalmentMonths > 60) {
            throw new InvalidPaymentPlanException("Instalment duration must be between 1 and 60 months.");
        }
        if (instalmentMonths > 0 && (!Double.isFinite(instalmentPayment) || instalmentPayment <= 0)) {
            throw new InvalidPaymentPlanException("Monthly instalment must be greater than RM0.");
        }

        this.name = name.trim();
        this.price = price;
        this.instalmentMonths = instalmentMonths;
        this.instalmentPayment = instalmentMonths > 0 ? instalmentPayment : 0;
        this.dateAdded = dateAdded == null ? LocalDate.now() : dateAdded;
    }

    // Getter methods
    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }

    public int getInstalmentMonths() {
        return instalmentMonths;
    }

    public double getInstalmentPayment() {
        return instalmentPayment;
    }

    public LocalDate getDateAdded() {
        return dateAdded;
    }

    // One line in wishlist.txt, e.g. Laptop|1800.0|6|310.0|2026-12-01
    public String toFileLine() {
        return name + "|" + price + "|" + instalmentMonths + "|"
                + instalmentPayment + "|" + dateAdded;
    }

    // Rebuild an item from one line of wishlist.txt
    public static WishlistItem fromFileLine(String line)
            throws InvalidAmountException, InvalidPaymentPlanException {

        String[] parts = line.split("\\|");
        if (parts.length != 5) {
            throw new InvalidPaymentPlanException("Invalid wishlist record: " + line);
        }
        try {
            return new WishlistItem(parts[0],
                    Double.parseDouble(parts[1]),
                    Integer.parseInt(parts[2]),
                    Double.parseDouble(parts[3]),
                    LocalDate.parse(parts[4]));
        } catch (NumberFormatException | java.time.format.DateTimeParseException e) {
            throw new InvalidPaymentPlanException("Invalid wishlist record: " + line);
        }
    }
}
