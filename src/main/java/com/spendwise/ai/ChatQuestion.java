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
 * @author irene
 */
public class ChatQuestion {

    public static final String PURCHASE = "PURCHASE";
    public static final String SPENDING = "SPENDING";
    public static final String WISHLIST = "WISHLIST";
    public static final String GENERAL = "GENERAL";
    public static final String UNCLEAR = "UNCLEAR";   // Mr. Wise asks the user to check the numbers

    // Any decimals are captured, so RM500.999 can be rejected instead of cut to RM500.99.
    // A comma only counts as part of the number when a digit follows it,
    // so "RM1800, with..." reads as RM1800 followed by normal punctuation.
    private static final String NUMBER = "(\\d(?:[\\d,]*\\d)?(?:\\.\\d+)?)";
    private static final int FLAGS = Pattern.CASE_INSENSITIVE;

    // 12 x RM210  /  12x210
    private static final Pattern MONTHS_TIMES_AMOUNT = Pattern.compile(
            "\\b(\\d{1,3})\\s*[x\\u00d7]\\s*(?:rm\\s*)?" + NUMBER, FLAGS);
    // RM210 x 12
    private static final Pattern AMOUNT_TIMES_MONTHS = Pattern.compile(
            "(?:rm\\s*)?" + NUMBER + "\\s*[x\\u00d7]\\s*(\\d{1,3})\\b", FLAGS);
    // RM310/month, RM310 per month, RM310 monthly
    private static final Pattern MONTHLY_AMOUNT = Pattern.compile(
            "(?:rm\\s*)?" + NUMBER + "\\s*(?:/\\s*(?:mo|month)|per\\s+month|a\\s+month|each\\s+month|monthly)", FLAGS);
    // 6 months, 6-month, 6 mo
    private static final Pattern MONTHS = Pattern.compile(
            "\\b(\\d{1,3})\\s*-?\\s*(?:months?|mos?)\\b", FLAGS);
    // RM1800 / 1800 ringgit / 1800rm
    private static final Pattern MONEY = Pattern.compile(
            "rm\\s*" + NUMBER + "|" + NUMBER + "\\s*(?:rm|ringgit)\\b", FLAGS);
    // A number without RM only counts as a price after a price word ("for 500", "costs 500")
    // Other plain numbers ("iPhone 17", "RTX 4060") make Mr. Wise ask first
    private static final Pattern PRICED_NUMBER = Pattern.compile(
            "\\b(?:for|at|costs?|costing|worth|priced|price|is)\\s+" + NUMBER + "\\b", FLAGS);
    private static final Pattern BARE_NUMBER = Pattern.compile("\\b" + NUMBER + "\\b");
    // RM-500, -RM500, -500 (but not "6-month")
    private static final Pattern NEGATIVE = Pattern.compile(
            "rm\\s*-\\s*\\d|(?<![\\w.])-\\s*(?:rm\\s*)?\\d", FLAGS);
    // Words that show the user wants to buy something
    private static final Pattern BUY_WORDS = Pattern.compile(
            "\\b(?:buy|get|purchase|afford|price|cost|costs|rm)\\b", FLAGS);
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
            "^\\s*([a-z][a-z\\- ]{1,30}?)\\s*(?:(?:for|at|costs?)\\s+)?(?:rm|\\d)", FLAGS);

    private final String text;
    private final String type;
    private final String itemName;
    private final double price;
    private final int instalmentMonths;      // 0 = not found
    private final double instalmentPayment;  // 0 = not found
    private final String problem;            // null = numbers are clear

    private ChatQuestion(String text, String type, String itemName, double price,
                         int instalmentMonths, double instalmentPayment, String problem) {
        this.problem = problem;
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
        // "12 x 210" is read as months x amount; if the first number is too big
        // to be months ("210 x 12"), the other order is tried. Months over 60 are
        // kept so InstallmentPlan can reject them with a clear message.
        String problem = null;
        if (NEGATIVE.matcher(text).find()) {
            problem = "Prices and payments can't be negative. Please type a positive amount, like RM500.";
        }

        Matcher m = MONTHS_TIMES_AMOUNT.matcher(rest);
        Matcher other = AMOUNT_TIMES_MONTHS.matcher(rest);
        boolean first = m.find();
        boolean second = other.find();
        if (first && (toInt(m.group(1)) <= 60 || !second || toInt(other.group(2)) > 60)) {
            months = toInt(m.group(1));
            monthly = toAmount(m.group(2));
            problem = checkAmount(m.group(2), problem);
            rest = remove(rest, m);
        } else if (second) {
            monthly = toAmount(other.group(1));
            months = toInt(other.group(2));
            problem = checkAmount(other.group(1), problem);
            rest = remove(rest, other);
        }

        // 2. Instalment written as "RM310/month for 6 months"
        if (months == 0) {
            boolean monthlyFound = false;
            m = MONTHLY_AMOUNT.matcher(rest);
            if (m.find()) {
                monthly = toAmount(m.group(1));
                monthlyFound = true;
                problem = checkAmount(m.group(1), problem);
                rest = remove(rest, m);
            }
            m = MONTHS.matcher(rest);
            if (m.find()) {
                months = toInt(m.group(1));
                rest = remove(rest, m);
            }
            // Incomplete instalment: ask instead of silently ignoring it
            if (problem == null && monthlyFound && monthly <= 0) {
                problem = "The monthly payment must be more than RM0. Try: RM310/month for 6 months.";
            } else if (problem == null && monthlyFound && months == 0) {
                problem = "For how many months is the instalment? Try: RM310/month for 6 months.";
            } else if (problem == null && !monthlyFound && months > 0) {
                problem = "How much is each monthly payment? Try: RM310/month for " + months + " months.";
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
        Matcher priced = PRICED_NUMBER.matcher(rest);
        Matcher bare = BARE_NUMBER.matcher(rest);
        String amount = null;
        if (m.find()) {
            amount = m.group(1) != null ? m.group(1) : m.group(2);
            // Two different prices ("RM500 or RM700"): ask which one
            if (m.find()) {
                String otherPrice = m.group(1) != null ? m.group(1) : m.group(2);
                if (problem == null && toAmount(otherPrice) != toAmount(amount)) {
                    problem = "I see two prices (RM" + amount + " and RM" + otherPrice
                            + "). Which one should I check?";
                }
            }
        } else if (priced.find()) {
            amount = priced.group(1);
        } else if (bare.find()) {
            // A number without RM may be a model number ("RTX 4060", "iPhone 17"),
            // so Mr. Wise asks instead of guessing
            boolean aboutBuying = BUY_WORDS.matcher(text).find()
                    || findItem(ITEM_AT_START, text) != null;
            if (aboutBuying && problem == null) {
                problem = "Is RM" + bare.group(1) + " the price? If so, please type it as RM"
                        + bare.group(1) + ". If it's a model number, tell me the price too.";
            }
        }
        if (amount != null) {
            price = toAmount(amount);
            hasPrice = true;
            problem = checkAmount(amount, problem);
        }

        // 4. Item name
        // Look for the item name with the prices taken out, so "afford a RM250 phone case"
        // gives "phone case" instead of "RM"
        String withoutPrices = MONEY.matcher(text).replaceAll(" ");
        String item = findItem(ITEM, withoutPrices);
        if (item == null) {
            item = findItem(ITEM_AFTER_FOR, withoutPrices);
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
        } else if (problem != null) {
            type = UNCLEAR;
        } else if (hasPrice) {
            type = PURCHASE;   // a price of 0 is still checked, so the user sees why it is invalid
        } else if (containsAny(lower, "spend", "budget", "money", "last", "saving", "save",
                "expense", "how am i doing", "broke", "allowance")) {
            type = SPENDING;
        } else {
            type = GENERAL;
        }

        return new ChatQuestion(text, type, capitalise(item), price, months, monthly, problem);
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

    // What Mr. Wise should ask the user to check (only for UNCLEAR questions)
    public String getProblem() {
        return problem;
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

    // Commas must group thousands (RM1,200 is fine, RM1,2,00 is not)
    // and money has at most 2 decimal places (RM500.999 is not valid)
    private static String checkAmount(String value, String problem) {
        if (problem == null && value.contains(",")
                && !value.matches("\\d{1,3}(,\\d{3})+(\\.\\d+)?")) {
            return "RM" + value + " doesn't look right. Please type the price like RM1,200 or RM1200.";
        }
        int dot = value.indexOf('.');
        if (problem == null && dot >= 0 && value.length() - dot - 1 > 2) {
            return "RM" + value + " has too many decimal places. Please use at most 2, like RM"
                    + value.substring(0, dot + 3) + ".";
        }
        return problem;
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
