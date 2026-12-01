package com.spendwise.ai;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a chat message and works out what the user is asking.
 * Java (not the AI) extracts the numbers, so calculations stay accurate.
 *
 * Examples:
 *   "Can I afford a laptop for RM1800?"          -> PURCHASE, price 1800
 *   "Phone RM2400, or 12 x RM210?"               -> PURCHASE, price 2400, 12 months of 210
 *   "How is my spending this month?"             -> SPENDING
 *   "What should I buy first?"                   -> WISHLIST
 */
public class ChatQuestion {

    public static final String PURCHASE = "PURCHASE";
    public static final String SPENDING = "SPENDING";
    public static final String WISHLIST = "WISHLIST";
    public static final String GENERAL = "GENERAL";

    private static final String NUMBER = "(\\d[\\d,]*(?:\\.\\d{1,2})?)";
    private static final int FLAGS = Pattern.CASE_INSENSITIVE;

    // 12 x RM210  /  12x210
    private static final Pattern MONTHS_TIMES_AMOUNT = Pattern.compile(
            "\\b(\\d{1,2})\\s*[x\\u00d7]\\s*(?:rm\\s*)?" + NUMBER, FLAGS);
    // RM210 x 12
    private static final Pattern AMOUNT_TIMES_MONTHS = Pattern.compile(
            "(?:rm\\s*)?" + NUMBER + "\\s*[x\\u00d7]\\s*(\\d{1,2})\\b", FLAGS);
    // RM310/month, RM310 per month, RM310 monthly
    private static final Pattern MONTHLY_AMOUNT = Pattern.compile(
            "(?:rm\\s*)?" + NUMBER + "\\s*(?:/\\s*(?:mo|month)|per\\s+month|a\\s+month|each\\s+month|monthly)", FLAGS);
    // 6 months, 6-month, 6 mo
    private static final Pattern MONTHS = Pattern.compile(
            "\\b(\\d{1,2})\\s*-?\\s*(?:months?|mos?)\\b", FLAGS);
    // RM1800 / 1800 ringgit / 1800rm
    private static final Pattern MONEY = Pattern.compile(
            "rm\\s*" + NUMBER + "|" + NUMBER + "\\s*(?:rm|ringgit)\\b", FLAGS);
    private static final Pattern BARE_NUMBER = Pattern.compile("\\b" + NUMBER + "\\b");
    // "buy a new laptop for", "afford the phone at"
    private static final Pattern ITEM = Pattern.compile(
            "(?:buy|get|purchase|afford)\\s+(?:a\\s+|an\\s+|the\\s+|some\\s+|my\\s+|this\\s+)?(?:new\\s+)?"
            + "([a-z][a-z0-9\\- ]{1,30}?)(?=\\s+(?:for|at|that|which|costing|worth|priced|with|on|or)\\b|\\s*rm|\\s*\\d|\\s*[?.!,]|$)",
            FLAGS);

    // "for a camera costing RM2400"
    private static final Pattern ITEM_AFTER_FOR = Pattern.compile(
            "(?:for|on)\\s+(?:a|an|the|my)\\s+(?:new\\s+)?([a-z][a-z0-9\\- ]{1,30}?)"
            + "(?=\\s+(?:costing|worth|priced|at|for)\\b|\\s*rm|\\s*\\d|\\s*[?.!,]|$)", FLAGS);
    // "Laptop 1800, ..." (item name written first)
    private static final Pattern ITEM_AT_START = Pattern.compile(
            "^\\s*([a-z][a-z\\- ]{1,30}?)\\s*(?:rm|\\d)", FLAGS);

    private final String text;
    private final String type;
    private final String itemName;
    private final double price;
    private final int instalmentMonths;      // 0 = not found
    private final double instalmentPayment;  // 0 = not found

    private ChatQuestion(String text, String type, String itemName, double price,
                         int instalmentMonths, double instalmentPayment) {
        this.text = text;
        this.type = type;
        this.itemName = itemName;
        this.price = price;
        this.instalmentMonths = instalmentMonths;
        this.instalmentPayment = instalmentPayment;
    }

    // Read a message typed by the user
    public static ChatQuestion parse(String message) {
        String text = message == null ? "" : message.trim();
        String rest = text;   // the message with instalment parts removed

        int months = 0;
        double monthly = 0;

        // 1. Instalment written as "12 x RM210" or "RM210 x 12"
        Matcher m = MONTHS_TIMES_AMOUNT.matcher(rest);
        if (m.find() && toInt(m.group(1)) <= 60) {
            months = toInt(m.group(1));
            monthly = toAmount(m.group(2));
            rest = remove(rest, m);
        } else {
            m = AMOUNT_TIMES_MONTHS.matcher(rest);
            if (m.find() && toInt(m.group(2)) <= 60) {
                monthly = toAmount(m.group(1));
                months = toInt(m.group(2));
                rest = remove(rest, m);
            }
        }

        // 2. Instalment written as "RM310/month for 6 months"
        if (months == 0) {
            m = MONTHLY_AMOUNT.matcher(rest);
            if (m.find()) {
                monthly = toAmount(m.group(1));
                rest = remove(rest, m);
            }
            m = MONTHS.matcher(rest);
            if (m.find()) {
                months = toInt(m.group(1));
                rest = remove(rest, m);
            }
            if (monthly == 0 || months == 0) {
                months = 0;
                monthly = 0;
            }
        }

        // 3. Price: first RM amount, otherwise the first plain number
        double price = 0;
        boolean hasPrice = false;
        m = MONEY.matcher(rest);
        if (m.find()) {
            price = toAmount(m.group(1) != null ? m.group(1) : m.group(2));
            hasPrice = true;
        } else {
            m = BARE_NUMBER.matcher(rest);
            if (m.find()) {
                price = toAmount(m.group(1));
                hasPrice = true;
            }
        }

        // 4. Item name
        String item = findItem(ITEM, text);
        if (item == null) {
            item = findItem(ITEM_AFTER_FOR, text);
        }
        if (item == null) {
            item = findItem(ITEM_AT_START, text);
        }
        if (item == null) {
            item = "this item";
        }

        // 5. What kind of question is it?
        String lower = text.toLowerCase();
        String type;
        if (containsAny(lower, "wishlist", "wish list", "buy first", "what should i buy", "priority")) {
            type = WISHLIST;
        } else if (hasPrice) {
            type = PURCHASE;   // a price of 0 is still checked, so the user sees why it is invalid
        } else if (containsAny(lower, "spend", "budget", "money", "last", "saving", "save",
                "expense", "how am i doing", "broke", "allowance")) {
            type = SPENDING;
        } else {
            type = GENERAL;
        }

        return new ChatQuestion(text, type, capitalise(item), price, months, monthly);
    }

    // Getter methods
    public String getText() {
        return text;
    }

    public String getType() {
        return type;
    }

    public String getItemName() {
        return itemName;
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

    // ---------- Helpers ----------

    // Return the item name found by this pattern, or null
    private static String findItem(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text);
        if (!m.find()) {
            return null;
        }
        String item = m.group(1).trim();
        String lower = item.toLowerCase();
        if (lower.isEmpty() || lower.equals("it") || lower.equals("this") || lower.equals("that")
                || lower.equals("something") || lower.equals("one") || lower.startsWith("i ")) {
            return null;
        }
        return item;
    }

    private static String remove(String text, Matcher m) {
        return text.substring(0, m.start()) + " " + text.substring(m.end());
    }

    private static boolean containsAny(String text, String... words) {
        for (int i = 0; i < words.length; i++) {
            if (text.contains(words[i])) {
                return true;
            }
        }
        return false;
    }

    private static double toAmount(String value) {
        try {
            return Double.parseDouble(value.replace(",", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static int toInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String capitalise(String value) {
        if (value.equals("this item") || value.isEmpty()) {
            return value;
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }
}
