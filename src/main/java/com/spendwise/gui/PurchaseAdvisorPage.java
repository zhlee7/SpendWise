package com.spendwise.gui;

import com.spendwise.AppContext;
import com.spendwise.ai.AdvisorService;
import com.spendwise.ai.ChatQuestion;
import com.spendwise.ai.OnlineAIAdvisor;
import com.spendwise.ai.RuleBasedAdvisor;
import com.spendwise.ai.SpendingSummary;
import com.spendwise.budget.FinancialSettings;
import com.spendwise.exception.AIServiceException;
import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidPaymentPlanException;
import com.spendwise.history.PurchaseHistoryManager;
import com.spendwise.history.PurchaseRecord;
import com.spendwise.purchase.CashPayment;
import com.spendwise.purchase.InstallmentPlan;
import com.spendwise.purchase.PaymentOption;
import com.spendwise.purchase.Purchase;
import com.spendwise.purchase.PurchaseAnalysis;
import com.spendwise.purchase.PurchaseAnalyzer;
import com.spendwise.purchase.SavingsPlan;
import com.spendwise.purchase.WishlistItem;
import com.spendwise.purchase.WishlistManager;
import com.spendwise.purchase.WishlistPlanner;
import com.spendwise.storage.FileManager;
import com.spendwise.survival.SurvivalPredictor;
import com.spendwise.transaction.TransactionManager;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.io.IOException;
import java.net.URI;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Member D's page: chat with Mr. Wise plus a wishlist.
 * Java parses each question and calculates every number;
 * the AI only explains the result in plain words.
 * @author irene
 */
public class PurchaseAdvisorPage extends JPanel {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final int MAX_MESSAGES = 100;
    private static final int WISHLIST_WIDTH = 320;
    private static final int MAX_BUBBLE_WIDTH = 760;   // Mr. Wise bubbles stop growing here
    private static final String PLACEHOLDER = "Ask about a price, your spending or your wishlist";
    private static final String KEY_PAGE = "https://aistudio.google.com/app/apikey";
    private static final String CHAT_NOTE = "Chats aren't kept after you close SpendWise. "
            + "Tap \"Save to history\" to keep a result.";
    // One example for each kind of question (short label, full question it sends)
    private static final String[] SUGGESTION_LABELS = {
        "RM1,800 laptop?", "Cash or instalment?", "How's my spending?",
        "Wishlist priorities"
    };
    private static final String[] SUGGESTIONS = {
        "Can I afford a laptop for RM1800?",
        "Phone RM2400 or 12 x RM210?",
        "How is my spending this month?",
        "What should I buy first?"
    };

    // Shared backend objects
    private final TransactionManager transactions;
    private final FinancialSettings settings;
    private final SurvivalPredictor predictor;
    private final PurchaseAnalyzer analyzer;
    private final AdvisorService advisor;
    private final WishlistManager wishlist;
    private final WishlistPlanner planner;
    private final PurchaseHistoryManager history;   // Member B's purchase history
    private final boolean saveHistoryToFile;

    // Chat history: plain array with a counter
    private final ChatMessage[] messages = new ChatMessage[MAX_MESSAGES];
    private int messageCount = 0;
    private boolean busy = false;
    private boolean checkingKey = false;   // testing a key saved in config.txt
    private boolean scrollToBottom = true;
    private boolean wishlistOpen = false;
    private boolean narrow = false;        // chat area too small for side-by-side tiles
    private boolean twoRowChips = false;   // chat area too small for one row of suggestions
    private boolean sideBySide = true;     // room for chat and wishlist next to each other
    private String draft = "";
    private LocalDate chatStarted = LocalDate.now();

    // Swing components rebuilt on every refresh
    private JTextField input;
    private JScrollPane chatScroll;

    // Uses data/wishlist.txt and data/purchase_history.txt
    public PurchaseAdvisorPage(TransactionManager transactions, FinancialSettings settings) {
        this(transactions, settings, new WishlistManager(), loadHistory(), true);
    }

    // For the main window: share the same wishlist and history objects with other pages.
    // saveHistoryToFile = false keeps history in memory only (useful for demos).
    public PurchaseAdvisorPage(TransactionManager transactions, FinancialSettings settings,
                               WishlistManager wishlist, PurchaseHistoryManager history,
                               boolean saveHistoryToFile) {
        this(transactions, settings, wishlist, history, saveHistoryToFile, null);
    }

    // Integrated application: reuse already initialized managers and services.
    public PurchaseAdvisorPage(AppContext context) {
        this(context.transactions, context.settings, context.wishlist, context.history, true, context);
    }

    private PurchaseAdvisorPage(TransactionManager transactions, FinancialSettings settings, WishlistManager wishlist, PurchaseHistoryManager history, boolean saveHistoryToFile, AppContext context) {
        super(new BorderLayout());
        this.transactions = transactions;
        this.settings = settings;
        this.wishlist = wishlist;
        this.history = history;
        this.saveHistoryToFile = saveHistoryToFile;
        if (context == null) {
            this.predictor = new SurvivalPredictor(transactions);
            this.analyzer = new PurchaseAnalyzer(transactions, predictor, settings);
            this.planner = new WishlistPlanner(wishlist, analyzer);
            this.advisor = new AdvisorService(new OnlineAIAdvisor(), new RuleBasedAdvisor());
        } else {
            this.predictor = context.predictor;
            this.analyzer = context.purchaseAnalyzer;
            this.planner = context.wishlistPlanner;
            this.advisor = context.advisor;
        }
        checkSavedKey();

        ChatMessage welcome = ChatMessage.fromWise("welcome",
                "Hi, I'm Mr. Wise! Ask me if you can afford something, how your spending "
                + "is going, or what to buy first from your wishlist.");
        welcome.note = CHAT_NOTE;
        addMessage(welcome);
        if (context == null) {
            loadWishlist();
        } else {
            showWishlistLoadWarning(context.getSkippedWishlistRecords());
        }
        refresh();

        // Switch to stacked layouts when the window becomes small
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                int width = chatWidth();
                if ((width < 620) != narrow || (width < 930) != twoRowChips
                        || hasRoomForBoth() != sideBySide) {
                    refresh();
                }
            }
        });
    }

    // Load Member B's saved purchase history (empty if the file cannot be read)
    private static PurchaseHistoryManager loadHistory() {
        try {
            return FileManager.loadPurchaseHistory();
        } catch (IOException ex) {
            return new PurchaseHistoryManager();
        }
    }

    // Approximate width of the chat column (large before the page is shown)
    private int chatWidth() {
        if (getWidth() <= 0) {
            return 1000;
        }
        return getWidth() - 40 - (wishlistOpen && hasRoomForBoth() ? WISHLIST_WIDTH + 12 : 0);
    }

    // Chat needs about 420 px next to the wishlist; otherwise the wishlist covers the chat
    private boolean hasRoomForBoth() {
        return getWidth() <= 0 || getWidth() >= 40 + WISHLIST_WIDTH + 12 + 420;
    }

    // In a small window the wishlist hides the chat, so go back to the chat for the answer
    private void closeWishlistIfCovering() {
        if (!hasRoomForBoth()) {
            wishlistOpen = false;
        }
    }

    // Open the wishlist only when it will not hide the chat
    private void showWishlistBesideChat() {
        if (hasRoomForBoth()) {
            wishlistOpen = true;
        }
    }

    // Lets another page (e.g. the Dashboard simulation) open this page with a price
    public void setItemPrice(double price) {
        if (Double.isFinite(price) && price > 0) {
            ask(String.format(Locale.ROOT, "Can I afford something for RM%.2f?", price));
        }
    }

    // Rebuild the page with the current theme and data
    public void refresh() {
        if (input != null) {
            draft = input.getText();
        }
        removeAll();
        sideBySide = hasRoomForBoth();
        boolean wishlistOnly = wishlistOpen && !sideBySide;
        narrow = chatWidth() < 620;
        twoRowChips = chatWidth() < 930;

        JPanel content = AdvisorUI.panel(new BorderLayout(0, 12));
        content.setBorder(new EmptyBorder(16, 20, 20, 20));

        JPanel header = AdvisorUI.panel(new BorderLayout(12, 0));
        JPanel titles = vertical();
        titles.add(AdvisorUI.caption("SPENDWISE  /  PURCHASE ADVISOR"));
        titles.add(AdvisorUI.label("Ask Mr. Wise", AdvisorTheme.TITLE, AdvisorTheme.TEXT));
        header.add(titles, BorderLayout.CENTER);
        header.add(AdvisorUI.caption("Check if you can afford something, review your spending and plan your wishlist."),BorderLayout.SOUTH);

        JPanel buttons = AdvisorUI.panel(new FlowLayout(FlowLayout.RIGHT, 6, 12));
        buttons.add(connectionStatus());
        JButton clear = AdvisorUI.button("New chat", AdvisorTheme.companionBackground(),
                AdvisorTheme.TEXT);
        clear.setEnabled(!busy);
        clear.addActionListener(e -> clearChat());
        buttons.add(clear);
        String toggleText = "My wishlist (" + wishlist.getItemCount() + ")";
        if (wishlistOnly) {
            toggleText = "Back to chat";
        } else if (wishlistOpen) {
            toggleText = "Hide wishlist";
        }
        JButton toggle = AdvisorUI.button(toggleText);
        toggle.addActionListener(e -> {
            wishlistOpen = !wishlistOpen;
            refresh();
        });
        buttons.add(toggle);
        header.add(buttons, BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);

        JPanel body = AdvisorUI.panel(new BorderLayout(12, 0));
        if (wishlistOnly) {
            // Small window: the wishlist takes the whole area instead of squeezing the chat
            body.add(wishlistCard(), BorderLayout.CENTER);
        } else {
            body.add(chatCard(), BorderLayout.CENTER);
            if (wishlistOpen) {
                body.add(wishlistCard(), BorderLayout.EAST);
            }
        }
        content.add(body, BorderLayout.CENTER);

        JPanel background = AdvisorUI.pageBackground(new BorderLayout());
        background.add(content, BorderLayout.CENTER);
        add(background, BorderLayout.CENTER);
        revalidate();
        repaint();
        // Second layout pass so wrapped text uses its real width
        SwingUtilities.invokeLater(() -> {
            revalidate();
            repaint();
        });

        if (scrollToBottom) {
            SwingUtilities.invokeLater(() -> {
                JScrollBar bar = chatScroll.getVerticalScrollBar();
                bar.setValue(bar.getMaximum());
            });
            scrollToBottom = false;
        }
    }

    // ================= Chat =================

    private JPanel chatCard() {
        JPanel card = AdvisorUI.card(new BorderLayout(0, 10));

        JPanel list = vertical();
        list.add(centered(AdvisorUI.caption(chatStarted.equals(LocalDate.now())
                ? "Today" : chatStarted.format(DATE))));
        gap(list, 8);
        for (int i = 0; i < messageCount; i++) {
            list.add(messages[i].fromUser ? userBubble(messages[i]) : wiseBubble(messages[i]));
            gap(list, 10);
        }
        JPanel top = new ScrollContent();
        top.add(list, BorderLayout.NORTH);
        chatScroll = scroll(top);
        card.add(chatScroll, BorderLayout.CENTER);

        // Suggested questions (one row of small buttons) + text box
        JPanel composer = vertical();
        JPanel chips = twoRowChips
                ? AdvisorUI.panel(new GridLayout(2, 2, 6, 6))
                : AdvisorUI.panel(new GridLayout(1, SUGGESTIONS.length, 6, 0));
        for (int i = 0; i < SUGGESTIONS.length; i++) {
            String question = SUGGESTIONS[i];
            JButton chip = AdvisorUI.button(SUGGESTION_LABELS[i], AdvisorTheme.companionBackground(), AdvisorTheme.TEXT);
            chip.setFont(AdvisorTheme.BODY.deriveFont(Font.BOLD, 13f));
            chip.setIcon(AdvisorDecor.icon(new String[]{"Budgets", "Purchase Advisor", "Transactions", "Savings"}[i], 23).getIcon());
            chip.setBorder(new EmptyBorder(12, 10, 12, 10));   // a little bigger than list buttons
            chip.setToolTipText(question);
            chip.setEnabled(!busy);
            chip.addActionListener(e -> ask(question));
            chips.add(chip);
        }
        composer.add(chips);
        gap(composer, 8);

        JPanel row = AdvisorUI.panel(new BorderLayout(8, 0));
        input = placeholderInput(draft);
        input.addActionListener(e -> ask(input.getText()));
        row.add(input, BorderLayout.CENTER);
        JButton send = AdvisorUI.button(busy ? "Thinking..." : "Send");
        send.setEnabled(!busy);
        send.addActionListener(e -> ask(input.getText()));
        row.add(send, BorderLayout.EAST);
        composer.add(row);
        if (messageCount == 1 && !busy) {
            card.remove(chatScroll);
            JPanel welcome = vertical();
            JPanel portrait = centered(AdvisorDecor.mascotScene("welcome", 152));
            portrait.setMinimumSize(new Dimension(160,160));
            portrait.setPreferredSize(new Dimension(160,160));
            portrait.setMaximumSize(new Dimension(Integer.MAX_VALUE,160));
            welcome.add(portrait);
            gap(welcome, 12);
            welcome.add(centered(AdvisorUI.label("What are you wishing for?", AdvisorTheme.TITLE, AdvisorTheme.TEXT)));
            welcome.add(centered(AdvisorUI.caption("A little wisdom before your next purchase.")));
            gap(welcome, 14);
            welcome.add(centered(AdvisorUI.caption(CHAT_NOTE)));
            gap(welcome, 20);
            welcome.add(composer);
            JPanel middle = AdvisorUI.panel(new GridBagLayout());
            GridBagConstraints c = new GridBagConstraints();
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(10, 12, 10, 12);
            middle.add(welcome, c);
            card.add(middle, BorderLayout.CENTER);
        } else {
            card.add(composer, BorderLayout.SOUTH);
        }

        if (!busy) {
            SwingUtilities.invokeLater(() -> input.requestFocusInWindow());
        }
        return card;
    }

    private JPanel userBubble(ChatMessage msg) {
        JPanel row = AdvisorUI.panel(new BorderLayout());
        JPanel bubble = AdvisorUI.card(new BorderLayout(), AdvisorTheme.SECONDARY);
        bubble.setBorder(new EmptyBorder(8, 12, 8, 12));
        JTextArea text = new JTextArea(msg.text);
        styleText(text, Color.WHITE);
        // Bubble is as wide as the text, up to 420 px, then wraps
        int width = Math.min(420, text.getFontMetrics(text.getFont()).stringWidth(msg.text) + 6);
        text.setSize(new Dimension(width, Short.MAX_VALUE));
        text.setPreferredSize(new Dimension(width, text.getPreferredSize().height));
        bubble.add(text, BorderLayout.CENTER);
        row.add(bubble, BorderLayout.EAST);
        return row;
    }

    private JPanel wiseBubble(ChatMessage msg) {
        JPanel row = AdvisorUI.panel(new BorderLayout(8, 0));
        JPanel face = AdvisorUI.panel(new BorderLayout());
        face.add(MascotManager.getMascot(msg.mascot, 50), BorderLayout.NORTH);
        row.add(face, BorderLayout.WEST);

        JPanel bubble = AdvisorUI.card(new BorderLayout(), AdvisorTheme.CARD);
        bubble.setBorder(new EmptyBorder(10, 14, 10, 14));
        JPanel body = vertical();

        if (msg.analysis != null) {
            body.add(purchaseSummary(msg.analysis));
            gap(body, 8);
        }
        if (msg.text != null) {
            body.add(message(msg.text, msg.error ? AdvisorTheme.DANGER_TEXT : AdvisorTheme.TEXT));
        }
        if (msg.note != null) {
            gap(body, 4);
            body.add(message(msg.note, AdvisorTheme.MUTED, AdvisorTheme.SMALL));
        }
        if (msg.rows != null) {
            body.add(adviceTable(msg.rows));
        }

        // Footer: actions on the left, a small "who answered" tag on the right
        JPanel footer = AdvisorUI.panel(new BorderLayout(8, 0));
        if (msg.question != null && !busy) {
            JPanel actions = AdvisorUI.panel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            if (msg.addedToWishlist) {
                actions.add(AdvisorUI.caption("In your wishlist  "));
            } else {
                JButton add = smallButton("+ Add to wishlist", true);
                add.addActionListener(e -> addToWishlist(msg));
                actions.add(add);
            }
            if (msg.savedToHistory) {
                actions.add(AdvisorUI.caption("  Saved to history"));
            } else {
                JButton save = smallButton("Save to history", false);
                save.setToolTipText("Save this analysis to your purchase history");
                save.addActionListener(e -> saveToHistory(msg));
                actions.add(save);
            }
            footer.add(actions, BorderLayout.WEST);
        }
        if (msg.source != null) {
            footer.add(sourceTag(msg), BorderLayout.EAST);
        }
        if (footer.getComponentCount() > 0) {
            gap(body, 8);
            body.add(footer);
        }
        bubble.add(body, BorderLayout.CENTER);
        row.add(new CappedWidth(bubble, MAX_BUBBLE_WIDTH), BorderLayout.CENTER);
        return row;
    }

    // Verdict + one small tile per payment option (numbers from Java)
    private JPanel purchaseSummary(PurchaseAnalysis analysis) {
        JPanel box = vertical();
        PaymentOption best = analysis.getRecommendedOption();
        box.add(AdvisorUI.caption(analysis.getPurchase().getItemName().toUpperCase(Locale.ROOT)
                + "  ·  " + analysis.getPurchase().getCategory().toUpperCase(Locale.ROOT)
                + "  ·  " + money(analysis.getPurchase().getPrice())));
        String headline = analysis.hasEnoughData() ? verdict(best) + "  ·  " + buyDateText(analysis)
                : "Can't tell yet  ·  add some expenses first";
        box.add(AdvisorUI.label(headline,
                AdvisorTheme.HEADING, AdvisorTheme.TEXT));
        gap(box, 8);

        JPanel tiles = narrow
                ? AdvisorUI.panel(new GridLayout(analysis.getOptionCount(), 1, 0, 6))
                : AdvisorUI.panel(new GridLayout(1, analysis.getOptionCount(), 8, 0));
        for (int i = 0; i < analysis.getOptionCount(); i++) {
            tiles.add(optionTile(analysis, i));
        }
        box.add(tiles);
        return box;
    }

    // One payment option. The recommended one gets a blue outline and a "Best" tag;
    // colour is only used where something needs attention.
    private JPanel optionTile(PurchaseAnalysis analysis, int index) {
        PaymentOption option = analysis.getOption(index);
        boolean affordable = option.isAffordable(analysis.getAvailableSavings(),
                analysis.getMonthlyAvailableFunds());
        boolean best = option == analysis.getRecommendedOption();

        JPanel tile = roundedPanel(new BorderLayout(), AdvisorTheme.BACKGROUND,
                best ? AdvisorTheme.SECONDARY : AdvisorTheme.BORDER, best ? 2 : 1);
        tile.setBorder(new EmptyBorder(8, 10, 8, 10));
        JPanel body = vertical();

        JPanel titleRow = AdvisorUI.panel(new BorderLayout(6, 0));
        titleRow.add(AdvisorUI.label(shortName(option), AdvisorTheme.BODY.deriveFont(Font.BOLD),
                AdvisorTheme.TEXT), BorderLayout.WEST);
        if (best) {
            titleRow.add(badge("Best"), BorderLayout.EAST);
        }
        body.add(titleRow);
        gap(body, 4);
        body.add(AdvisorUI.label(tileDetail(option, analysis), AdvisorTheme.SMALL, AdvisorTheme.TEXT));
        if (!affordable) {
            body.add(AdvisorUI.label("Not affordable now", AdvisorTheme.SMALL, AdvisorTheme.DANGER_TEXT));
        }
        if (option.getExtraCost() > 0.01) {
            body.add(AdvisorUI.label("+" + money(option.getExtraCost()) + " extra",
                    AdvisorTheme.SMALL, AdvisorTheme.WARNING_TEXT));
        }

        LocalDate date = analysis.getSurvivalDate(index);
        boolean early = date != null && date.isBefore(YearMonth.now().atEndOfMonth());
        String lasts = date != null ? "Lasts to " + shortDate(date)
                : analysis.hasEnoughData() ? "Lasts: no limit" : "Lasts: no data yet";
        body.add(AdvisorUI.label(lasts, AdvisorTheme.SMALL,
                early ? AdvisorTheme.DANGER_TEXT : AdvisorTheme.MUTED));
        tile.add(body, BorderLayout.NORTH);   // keep text at the top when tiles differ in height
        return tile;
    }

    // ================= Wishlist =================

    private JPanel wishlistCard() {
        JPanel card = AdvisorUI.card(new BorderLayout(0, 10));
        if (sideBySide) {
            card.setPreferredSize(new Dimension(WISHLIST_WIDTH, 100));
        }

        JPanel head = vertical();
        JPanel titleRow = AdvisorUI.panel(new BorderLayout());
        titleRow.add(AdvisorUI.heading("My wishlist"), BorderLayout.WEST);
        JButton addItem = smallButton("+ Add item", true);
        addItem.addActionListener(e -> addItemManually());
        JPanel addHolder = AdvisorUI.panel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        addHolder.add(addItem);
        titleRow.add(addHolder, BorderLayout.EAST);
        head.add(titleRow);
        gap(head, 8);

        // Three summary tiles (numbers from Java)
        double safe = Double.NaN;
        JPanel tiles = AdvisorUI.panel(new GridLayout(1, 3, 6, 0));
        try {
            safe = analyzer.getSafeToSpendNow();
            tiles.add(statTile("Safe now", Double.isNaN(safe) ? "No data" : moneyShort(safe)));
            tiles.add(statTile("Per month", "~" + moneyShort(analyzer.estimateMonthlyAvailableFunds())));
            tiles.add(statTile("Lasts to", compactDate(analyzer.predictSurvivalDate(0))));
            head.add(tiles);
        } catch (InvalidAmountException ex) {
            head.add(AdvisorUI.caption(ex.getMessage()));
        }
        if (wishlist.getItemCount() > 1) {
            gap(head, 8);
            head.add(AdvisorUI.caption("Sorted by when you can buy"));
        }
        card.add(head, BorderLayout.NORTH);

        JPanel list = vertical();
        if (wishlist.getItemCount() == 0) {
            list.add(centered(AdvisorDecor.icon("key", 72)));
            list.add(message("Your wishlist is empty. Ask Mr. Wise about an item, then tap "
                    + "\"Add to wishlist\".", AdvisorTheme.MUTED));
        }
        int[] order = priorityOrder();
        for (int rank = 0; rank < order.length; rank++) {
            list.add(wishlistRow(order[rank], rank + 1, Double.isNaN(safe) ? 0 : safe));
            gap(list, 8);
        }
        JPanel top = new ScrollContent();
        top.add(list, BorderLayout.NORTH);
        card.add(scroll(top), BorderLayout.CENTER);

        JButton plan = AdvisorUI.button("What should I buy first?");
        plan.setEnabled(!busy);
        plan.addActionListener(e -> ask("What should I buy first?"));
        card.add(plan, BorderLayout.SOUTH);
        return card;
    }

    // Item indexes ordered by earliest buy date (falls back to the saved order)
    private int[] priorityOrder() {
        try {
            return planner.getPriorityOrder();
        } catch (InvalidAmountException | InvalidPaymentPlanException ex) {
            int[] order = new int[wishlist.getItemCount()];
            for (int i = 0; i < order.length; i++) {
                order[i] = i;
            }
            return order;
        }
    }

    // Bar colour matches the status pill under it
    private Color progressColor(String status) {
        switch (status) {
            case "Buy now": return AdvisorTheme.SUCCESS;
            case "Instalment": return AdvisorTheme.SECONDARY;
            case "Save first": return AdvisorTheme.WARNING;
            case "Not yet": return AdvisorTheme.DANGER;
            default: return AdvisorTheme.MUTED;
        }
    }

    private JPanel statTile(String label, String value) {
        JPanel tile = roundedPanel(null, AdvisorTheme.BACKGROUND, null, 0);
        tile.setLayout(new BoxLayout(tile, BoxLayout.Y_AXIS));
        tile.setBorder(new EmptyBorder(6, 8, 6, 8));
        tile.add(AdvisorUI.label(label, AdvisorTheme.SMALL, AdvisorTheme.MUTED));
        tile.add(AdvisorUI.label(value, AdvisorTheme.SMALL.deriveFont(Font.BOLD), AdvisorTheme.TEXT));
        return tile;
    }

    private JPanel wishlistRow(int index, int rank, double safe) {
        WishlistItem item = wishlist.getItem(index);
        JPanel row = roundedPanel(new BorderLayout(0, 4), AdvisorTheme.BACKGROUND, null, 0);
        row.setBorder(new EmptyBorder(10, 12, 10, 8));

        // Top line: rank + name, small remove button on the right
        JPanel top = AdvisorUI.panel(new BorderLayout(8, 0));
        JLabel name = AdvisorUI.label("<html><span style='color:" + hex(AdvisorTheme.MUTED) + "'>#"
                + rank + "</span>&nbsp; " + escapeHtml(item.getName()) + "</html>",
                AdvisorTheme.BODY.deriveFont(Font.BOLD), AdvisorTheme.TEXT);
        top.add(name, BorderLayout.CENTER);
        JButton remove = iconButton("\u00D7", "Remove " + item.getName());
        remove.addActionListener(e -> removeFromWishlist(index));
        top.add(remove, BorderLayout.EAST);
        row.add(top, BorderLayout.NORTH);

        // Price, progress bar, then status and "Ask"
        JPanel info = vertical();
        String price = money(item.getPrice());
        if (item.getInstalmentMonths() > 0) {
            price += "  or  " + item.getInstalmentMonths() + " x " + money(item.getInstalmentPayment());
        }
        info.add(AdvisorUI.caption(price));
        gap(info, 6);
        try {
            PurchaseAnalysis analysis = planner.analyse(item);
            String status = planner.getStatus(analysis);

            // Same progress style as the Reports page: label left, amount right, blue bar
            double percent = Math.min(100, safe / item.getPrice() * 100);
            JPanel progressRow = AdvisorUI.panel(new BorderLayout(8, 0));
            progressRow.add(AdvisorUI.label(status.equals("Buy now") ? "Ready to buy" : "Available now",
                    AdvisorTheme.SMALL, AdvisorTheme.MUTED), BorderLayout.WEST);
            progressRow.add(AdvisorUI.label(moneyShort(Math.min(safe, item.getPrice())) + " of "
                    + moneyShort(item.getPrice()) + "  \u00B7  " + Math.round(percent) + "%",
                    AdvisorTheme.SMALL, AdvisorTheme.MUTED), BorderLayout.EAST);
            info.add(progressRow);
            gap(info, 4);
            JProgressBar bar = AdvisorUI.progress(percent, progressColor(status));
            bar.setPreferredSize(new Dimension(100, 9));   // a bit slimmer than Reports (14 px)
            bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 9));
            info.add(bar);
            gap(info, 8);

            JPanel bottom = AdvisorUI.panel(new BorderLayout(8, 0));
            if (status.equals("Save first")) {
                bottom.add(pill("From " + shortDate(planner.getBuyDate(analysis)), "At Risk"),
                        BorderLayout.WEST);
            } else {
                bottom.add(pill(status, status.equals("Not yet") ? "High Risk"
                        : status.equals("Need data") ? "At Risk" : "On Track"), BorderLayout.WEST);
            }
            JButton askButton = linkButton("Ask \u203A");
            askButton.setEnabled(!busy);
            askButton.setToolTipText("Ask Mr. Wise about " + item.getName());
            askButton.addActionListener(e -> askAboutItem(item));
            bottom.add(askButton, BorderLayout.EAST);
            info.add(bottom);
        } catch (InvalidAmountException | InvalidPaymentPlanException ex) {
            info.add(AdvisorUI.caption(ex.getMessage()));
        }
        row.add(info, BorderLayout.CENTER);
        return row;
    }

    // Compact button for lists (primary = filled blue, otherwise light)
    private JButton smallButton(String text, boolean primary) {
        JButton button = primary ? AdvisorUI.button(text)
                : AdvisorUI.button(text, AdvisorTheme.companionBackground(), AdvisorTheme.TEXT);
        button.setFont(AdvisorTheme.SMALL);
        button.setBorder(new EmptyBorder(5, 10, 5, 10));
        return button;
    }

    // ================= Actions =================

    // Handle a question typed by the user or picked from the suggestions
    private void ask(String text) {
        if (busy || text == null || text.trim().isEmpty()) {
            return;
        }
        draft = "";
        if (input != null) {
            input.setText("");
        }
        closeWishlistIfCovering();
        addMessage(ChatMessage.fromUser(text.trim()));
        ChatQuestion question = ChatQuestion.parse(text);

        if (question.getType().equals(ChatQuestion.UNCLEAR)) {
            // Numbers were not clear: ask the user to check instead of guessing
            addMessage(ChatMessage.fromWise("thinking", question.getProblem()));
            refresh();
        } else if (question.getType().equals(ChatQuestion.PURCHASE)) {
            answerPurchase(question.getItemName(), question.getPrice(),
                    question.getInstalmentMonths(), question.getInstalmentPayment());
        } else if (question.getType().equals(ChatQuestion.WISHLIST)) {
            answerWishlist();
        } else if (question.getType().equals(ChatQuestion.SPENDING)) {
            askAI(question.getText(), true);
        } else {
            askAI(question.getText(), false);
        }
    }

    private void askAboutItem(WishlistItem item) {
        if (busy) {
            return;
        }
        String text = "Can I buy the " + item.getName() + " for " + money(item.getPrice()) + "?";
        closeWishlistIfCovering();
        addMessage(ChatMessage.fromUser(text));
        answerPurchase(item.getName(), item.getPrice(), item.getInstalmentMonths(),
                item.getInstalmentPayment());
    }

    // Java analyses the purchase straight away; the AI then adds one sentence
    private void answerPurchase(String name, double price, int months, double monthly) {
        final PurchaseAnalysis analysis;
        try {
            Purchase purchase = new Purchase(name, Purchase.guessCategory(name), price);
            analysis = analyzer.analyze(purchase, months, monthly,
                    analyzer.estimateMonthlyAvailableFunds());
        } catch (InvalidAmountException | InvalidPaymentPlanException ex) {
            addMessage(ChatMessage.error("I couldn't check that: " + ex.getMessage()));
            refresh();
            return;
        }

        ChatMessage reply = ChatMessage.fromWise(mascotFor(analysis.getRecommendedOption()),
                "Mr. Wise is thinking...");
        reply.analysis = analysis;
        reply.question = new double[] {price, months, monthly};
        reply.itemName = name;
        addMessage(reply);
        busy = true;
        refresh();

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return advisor.getPurchaseAdvice(analysis);
            }

            @Override
            protected void done() {
                String why = null;
                try {
                    why = findLine(get(), "Why");
                } catch (Exception ex) {
                    // keep the Java explanation below
                }
                reply.text = why != null ? why : javaReason(analysis);
                reply.source = advisor.getLastAdvisorUsed();
                reply.onlineError = advisor.getLastErrorMessage();
                finish();
            }
        }.execute();
    }

    // Spending check-up or any other money question (answered in the background)
    private void askAI(String question, boolean spending) {
        final SpendingSummary summary = SpendingSummary.create(transactions, predictor, settings);
        ChatMessage reply = ChatMessage.fromWise("thinking", "Mr. Wise is thinking...");
        addMessage(reply);
        busy = true;
        refresh();

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return spending ? advisor.getSpendingAdvice(summary)
                                : advisor.answerQuestion(question, summary);
            }

            @Override
            protected void done() {
                try {
                    reply.rows = get();
                    reply.text = null;
                    reply.mascot = spending ? "tracking" : "happy";
                } catch (Exception ex) {
                    reply.text = "Sorry, I couldn't answer that right now.";
                    reply.error = true;
                }
                reply.source = advisor.getLastAdvisorUsed();
                reply.onlineError = advisor.getLastErrorMessage();
                finish();
            }
        }.execute();
    }

    // Order the wishlist by earliest buy date (calculated in Java)
    private void answerWishlist() {
        if (wishlist.getItemCount() == 0) {
            addMessage(ChatMessage.fromWise("thinking",
                    "Your wishlist is empty. Ask me about an item first, then tap \"Add to wishlist\"."));
            refresh();
            return;
        }
        try {
            int[] order = planner.getPriorityOrder();
            String rows = "";
            for (int i = 0; i < order.length; i++) {
                WishlistItem item = wishlist.getItem(order[i]);
                PurchaseAnalysis analysis = planner.analyse(item);
                rows += (i + 1) + ". " + item.getName() + ": " + buyDateText(analysis)
                        + " (" + money(item.getPrice()) + ")\n";
            }
            showWishlistBesideChat();
            ChatMessage reply = ChatMessage.fromWise("budgeting",
                    "Here's the order I suggest, checking each item against your money today:");
            reply.rows = rows.trim();
            addMessage(reply);
        } catch (InvalidAmountException | InvalidPaymentPlanException ex) {
            addMessage(ChatMessage.error("I couldn't plan your wishlist: " + ex.getMessage()));
        }
        refresh();
    }

    private void addToWishlist(ChatMessage msg) {
        String name = msg.itemName;
        if (name == null || name.equals("this item")) {
            name = JOptionPane.showInputDialog(this, "What is this item called?",
                    "Add to wishlist", JOptionPane.QUESTION_MESSAGE);
            if (name == null || name.trim().isEmpty()) {
                return;
            }
        }
        try {
            WishlistItem[] previous = copyWishlist();
            wishlist.addItem(new WishlistItem(name, msg.question[0], (int) msg.question[1],
                    msg.question[2], LocalDate.now()));
            saveWishlistOrRestore(previous);
            msg.addedToWishlist = true;
            showWishlistBesideChat();
            addMessage(ChatMessage.fromWise("success", "Added " + name.trim() + " to your wishlist."));
        } catch (InvalidAmountException | InvalidPaymentPlanException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Wishlist", JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "The wishlist could not be saved: " + ex.getMessage(),
                    "Wishlist", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    // Save the analysis and the advice the user saw to Member B's purchase history
    private void saveToHistory(ChatMessage msg) {
        if (alreadySavedToday(msg.analysis)) {
            int answer = JOptionPane.showConfirmDialog(this, "You already saved "
                    + msg.analysis.getPurchase().getItemName() + " ("
                    + money(msg.analysis.getPurchase().getPrice()) + ") today. Save it again?",
                    "Purchase history", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            PurchaseRecord record = msg.analysis.toPurchaseRecord(msg.text, msg.source);
            int index = history.getCount();
            history.addRecord(record);
            if (saveHistoryToFile) {
                try {
                    FileManager.savePurchaseHistory(history);
                } catch (IOException ex) {
                    history.deteleRecord(index);
                    throw ex;
                }
            }
            msg.savedToHistory = true;
            addMessage(ChatMessage.fromWise("success", "Saved " + msg.itemName
                    + " to your purchase history. You can find it in Reports \u2192 Purchase History."));
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Purchase history",
                    JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "The purchase history could not be saved: "
                    + ex.getMessage(), "Purchase history", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    // Same item, same price, saved today? (reads Member B's history, does not change it)
    private boolean alreadySavedToday(PurchaseAnalysis analysis) {
        String today = LocalDate.now().toString();
        for (int i = 0; i < history.getCount(); i++) {
            PurchaseRecord record = history.getRecord(i);
            if (record != null && today.equals(record.getDate())
                    && record.getItemName().equalsIgnoreCase(analysis.getPurchase().getItemName())
                    && Math.abs(record.getPrice() - analysis.getPurchase().getPrice()) < 0.005) {
                return true;
            }
        }
        return false;
    }

    // "+ Add item": type the details yourself
    private void addItemManually() {
        JTextField name = AdvisorUI.input("", 14);
        JTextField price = AdvisorUI.input("", 10);
        JTextField months = AdvisorUI.input("", 4);
        JTextField monthly = AdvisorUI.input("", 8);

        JPanel form = new JPanel(new GridLayout(4, 2, 8, 6));
        form.add(new JLabel("Item name"));
        form.add(name);
        form.add(new JLabel("Price (RM)"));
        form.add(price);
        form.add(new JLabel("Instalment months (optional)"));
        form.add(months);
        form.add(new JLabel("Monthly instalment (optional)"));
        form.add(monthly);

        int answer = JOptionPane.showConfirmDialog(this, form, "Add to wishlist",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            double itemPrice = parseNumber(price.getText(), "Price");
            int itemMonths = months.getText().trim().isEmpty() ? 0
                    : (int) parseNumber(months.getText(), "Instalment months");
            double itemMonthly = monthly.getText().trim().isEmpty() ? 0
                    : parseNumber(monthly.getText(), "Monthly instalment");
            if (itemMonths > 0 && itemMonthly * itemMonths < itemPrice - 0.01) {
                throw new InvalidPaymentPlanException("Total instalments cannot be lower than the item price.");
            }
            WishlistItem[] previous = copyWishlist();
            wishlist.addItem(new WishlistItem(name.getText(), itemPrice, itemMonths, itemMonthly,
                    LocalDate.now()));
            saveWishlistOrRestore(previous);
            addMessage(ChatMessage.fromWise("success",
                    "Added " + name.getText().trim() + " to your wishlist."));
        } catch (InvalidAmountException | InvalidPaymentPlanException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Wishlist", JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "The wishlist could not be saved: " + ex.getMessage(),
                    "Wishlist", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    private double parseNumber(String text, String field) throws InvalidAmountException {
        String value = text.trim().replace(",", "");
        if (!value.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new InvalidAmountException(field + ": enter a number with up to two decimal places.");
        }
        return Double.parseDouble(value);
    }

    // Start a fresh conversation (the wishlist is kept)
    private void clearChat() {
        for (int i = 0; i < messageCount; i++) {
            messages[i] = null;
        }
        messageCount = 0;
        ChatMessage welcome = ChatMessage.fromWise("welcome",
                "New chat started. What would you like to check?");
        welcome.note = CHAT_NOTE;
        addMessage(welcome);
        chatStarted = LocalDate.now();
        refresh();
    }

    private void removeFromWishlist(int index) {
        String name = wishlist.getItem(index).getName();
        int answer = JOptionPane.showConfirmDialog(this, "Remove " + name + " from your wishlist?",
                "Wishlist", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            WishlistItem[] previous = copyWishlist();
            wishlist.removeItem(index);
            saveWishlistOrRestore(previous);
        } catch (InvalidPaymentPlanException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Wishlist", JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "The wishlist could not be saved: " + ex.getMessage(),
                    "Wishlist", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    // Keep a copy of the current wishlist so a failed save can be undone.
    private WishlistItem[] copyWishlist() {
        WishlistItem[] previous = new WishlistItem[wishlist.getItemCount()];
        for (int i = 0; i < previous.length; i++) {
            previous[i] = wishlist.getItem(i);
        }
        return previous;
    }

    private void saveWishlistOrRestore(WishlistItem[] previous) throws IOException, InvalidPaymentPlanException {
        try {
            wishlist.save();
        } catch (IOException ex) {
            // Restore the same manager and the original order, including replaced items.
            while (wishlist.getItemCount() > 0) {
                wishlist.removeItem(wishlist.getItemCount() - 1);
            }
            for (WishlistItem item : previous) {
                wishlist.addItem(item);
            }
            throw ex;
        }
    }

    // Display the same warning for standalone and shared-context loading.
    private void showWishlistLoadWarning(int skipped) {
        if (skipped > 0) {
            addMessage(ChatMessage.error(skipped + " wishlist record(s) could not be read and were skipped."));
        }
    }

    private void loadWishlist() {
        try {
            int skipped = wishlist.load();
            showWishlistLoadWarning(skipped);
        } catch (IOException ex) {
            addMessage(ChatMessage.error("Your wishlist could not be loaded: " + ex.getMessage()));
        }
    }

    private void finish() {
        busy = false;
        scrollToBottom = true;
        refresh();
    }

    // Add to the chat history; drop the oldest message when the array is full
    private void addMessage(ChatMessage msg) {
        if (messageCount == messages.length) {
            for (int i = 1; i < messages.length; i++) {
                messages[i - 1] = messages[i];
            }
            messageCount--;
        }
        messages[messageCount] = msg;
        messageCount++;
        scrollToBottom = true;
    }

    // ================= Helpers =================

    private String verdict(PaymentOption best) {
        if (best == null) {
            return "Don't buy yet";
        } else if (best instanceof CashPayment) {
            return "Buy now with cash";
        } else if (best instanceof SavingsPlan) {
            return "Save first";
        }
        return "Use the instalment";
    }

    private String buyDateText(PurchaseAnalysis analysis) {
        LocalDate date = planner.getBuyDate(analysis);
        if (date == null) {
            return "can't afford it right now";
        }
        return date.isAfter(LocalDate.now()) ? "buy on " + date.format(DATE) : "buy today";
    }

    private String javaReason(PurchaseAnalysis analysis) {
        PaymentOption best = analysis.getRecommendedOption();
        if (!analysis.hasEnoughData()) {
            return "You haven't recorded any spending this month, so I can't predict if your money will last.";
        } else if (best == null) {
            return "None of the options fit your budget right now, so it's safer to wait.";
        } else if (best instanceof CashPayment) {
            return "You can pay it now and still have enough for the rest of the month.";
        } else if (best instanceof SavingsPlan) {
            return "Saving first avoids extra cost and keeps your emergency reserve safe.";
        }
        return "The monthly payment fits your budget without running out this month.";
    }

    private String mascotFor(PaymentOption best) {
        if (best == null) {
            return "low-balance";
        } else if (best instanceof CashPayment) {
            return "success";
        } else if (best instanceof SavingsPlan) {
            return "save";
        }
        return "thinking";
    }

    private String shortName(PaymentOption option) {
        if (option instanceof CashPayment) {
            return "Buy now";
        } else if (option instanceof SavingsPlan) {
            return "Save first";
        }
        return "Instalment";
    }

    private String tileDetail(PaymentOption option, PurchaseAnalysis analysis) {
        if (option instanceof SavingsPlan) {
            int months = ((SavingsPlan) option).getMonthsToSave(analysis.getAvailableSavings(),
                    analysis.getMonthlyAvailableFunds());
            if (months < 0) {
                return "Can't save yet";
            }
            months = Math.max(1, months);   // saving takes at least one month
            return months + (months == 1 ? " month" : " months");
        } else if (option instanceof InstallmentPlan) {
            InstallmentPlan plan = (InstallmentPlan) option;
            return plan.getMonths() + " x " + money(plan.getMonthlyPayment());
        }
        return money(option.getUpfrontPayment()) + " now";
    }

    // Find "Label : value" in an advice text and return the value
    private String findLine(String advice, String label) {
        String[] lines = advice.split("\n");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().startsWith(label)) {
                int colon = lines[i].indexOf(':');
                return colon > 0 ? lines[i].substring(colon + 1).trim() : null;
            }
        }
        return null;
    }

    // Show "Label : value" lines as a two-column list
    private JPanel adviceTable(String advice) {
        JPanel table = AdvisorUI.panel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(2, 0, 2, 12);
        String[] lines = advice.split("\n");

        for (int i = 0; i < lines.length; i++) {
            int colon = lines[i].indexOf(':');
            String label = colon > 0 ? lines[i].substring(0, colon).trim() : "";
            String value = colon > 0 ? lines[i].substring(colon + 1).trim() : lines[i].trim();

            c.gridy = i;
            c.gridx = 0;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            table.add(AdvisorUI.label(label, AdvisorTheme.SMALL.deriveFont(Font.BOLD),
                    AdvisorTheme.MUTED), c);

            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            table.add(message(value, AdvisorTheme.TEXT), c);
        }
        return table;
    }

    // Coloured pill with custom text (colour taken from a shared status name)
    private JLabel pill(String text, String colourStatus) {
        JLabel label = AdvisorUI.status(colourStatus);
        label.setText("●  " + text);
        return label;
    }

    private JScrollPane scroll(JPanel view) {
        JScrollPane pane = new JScrollPane(view);
        AdvisorDecor.styleScroll(pane);
        pane.setBorder(null);
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        JScrollBar bar = pane.getVerticalScrollBar();
        // The shared Wonderland scrollbar is applied above.
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(10, 0));
        bar.setUnitIncrement(18);
        return pane;
    }

    // A key saved in config.txt is only shown as Online after it passes a quick test
    private void checkSavedKey() {
        if (!advisor.hasOnlineKey() || advisor.isOnlineVerified()) {
            return;
        }
        checkingKey = true;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                advisor.verifyOnline();
                return null;
            }

            @Override
            protected void done() {
                checkingKey = false;
                refresh();
            }
        }.execute();
    }

    // Header: "● Online AI · Change key" or "● Offline · Connect AI"
    private JPanel connectionStatus() {
        boolean online = advisor.isOnlineVerified();
        JPanel row = AdvisorUI.panel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        String state = checkingKey ? "Checking…" : (online ? "Online AI" : "Offline");
        JLabel tag = AdvisorUI.label("● " + state,
                AdvisorTheme.SMALL, online ? AdvisorTheme.SUCCESS : AdvisorTheme.MUTED);
        String reason = advisor.getLastErrorMessage();
        tag.setToolTipText(checkingKey ? "Checking your saved Gemini key"
                : online ? "Mr. Wise is using Google Gemini"
                : "Mr. Wise is using offline advice." + (reason.isEmpty() ? "" : " Reason: " + reason));
        row.add(tag);
        row.add(Box.createHorizontalStrut(8));
        JButton connect = AdvisorUI.button(advisor.hasOnlineKey() ? "Change key" : "Connect AI",
                AdvisorTheme.companionBackground(), AdvisorTheme.TEXT);
        connect.setToolTipText(online ? "Change or remove your Gemini API key"
                : "Add a Google Gemini API key to use online AI");
        connect.setEnabled(!busy);
        connect.addActionListener(e -> showConnectDialog());
        row.add(connect);
        return row;
    }

    // ================= Connect AI window =================

    private void showConnectDialog() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Connect AI", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);   // X really closes it
        boolean connected = advisor.hasOnlineKey();     // a key is set (show Disconnect)
        boolean online = advisor.isOnlineVerified();    // and it has worked

        JPanel root = AdvisorUI.panel(null);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setOpaque(true);
        root.setBackground(AdvisorTheme.CARD);
        root.setBorder(new EmptyBorder(18, 20, 16, 20));

        root.add(left(AdvisorUI.label("Connect AI", AdvisorTheme.HEADING, AdvisorTheme.TEXT)));
        gap(root, 2);
        root.add(left(AdvisorUI.label("<html>Current status: <span style='color:"
                + hex(online ? AdvisorTheme.SUCCESS : AdvisorTheme.MUTED) + "'>● "
                + (online ? "Online AI" : "Offline") + "</span> · Supports Google Gemini</html>",
                AdvisorTheme.SMALL, AdvisorTheme.MUTED)));
        gap(root, 12);

        // Step-by-step guide (from Google AI Studio's own steps)
        JPanel guide = roundedPanel(null, AdvisorTheme.BACKGROUND, null, 0);
        guide.setLayout(new BoxLayout(guide, BoxLayout.Y_AXIS));
        guide.setBorder(new EmptyBorder(10, 12, 10, 12));
        guide.add(left(AdvisorUI.label("How to get a key (about 1 minute)",
                AdvisorTheme.SMALL.deriveFont(Font.BOLD), AdvisorTheme.TEXT)));
        gap(guide, 4);
        guide.add(left(dialogText("1. Open Google AI Studio and sign in with your Google account "
                + "(accept the terms if asked).\n"
                + "2. Click \"Get API key\", then \"Create API key\".\n"
                + "3. Choose an existing project or create a new one, then click \"Create key\".\n"
                + "4. Copy the whole key and paste it below.",
                AdvisorTheme.TEXT)));
        gap(guide, 6);
        JButton open = smallButton("Open Google AI Studio ↗", false);
        open.addActionListener(e -> openKeyPage(dialog));
        guide.add(left(open));
        gap(guide, 6);
        guide.add(left(dialogText("Free tier available, subject to Google's eligibility and usage "
                + "limits. On the free tier, Google may use what you send to improve its products.",
                AdvisorTheme.MUTED)));
        root.add(left(guide));
        gap(root, 12);

        // Key box with Paste and Show
        root.add(left(AdvisorUI.label("API key", AdvisorTheme.SMALL.deriveFont(Font.BOLD),
                AdvisorTheme.TEXT)));
        gap(root, 4);
        JPasswordField keyField = new JPasswordField(24);
        keyField.setFont(AdvisorTheme.BODY);
        keyField.setForeground(AdvisorTheme.TEXT);
        keyField.setCaretColor(AdvisorTheme.TEXT);
        keyField.setBackground(AdvisorTheme.BACKGROUND);
        keyField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AdvisorTheme.BORDER),
                new EmptyBorder(7, 9, 7, 9)));
        char hiddenChar = keyField.getEchoChar();
        JButton paste = smallButton("Paste", false);
        JButton show = smallButton("Show", false);
        JPanel keyRow = AdvisorUI.panel(new BorderLayout(6, 0));
        keyRow.add(keyField, BorderLayout.CENTER);
        JPanel keyButtons = AdvisorUI.panel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        keyButtons.add(paste);
        keyButtons.add(show);
        keyRow.add(keyButtons, BorderLayout.EAST);
        root.add(left(keyRow));
        gap(root, 6);

        JTextArea result = dialogText(" ", AdvisorTheme.MUTED);
        root.add(left(result));
        gap(root, 6);

        JCheckBox remember = new JCheckBox("Remember on this device");
        remember.setSelected(!connected || OnlineAIAdvisor.hasSavedKey());
        remember.setFont(AdvisorTheme.SMALL);
        remember.setForeground(AdvisorTheme.TEXT);
        remember.setOpaque(false);
        remember.setToolTipText("Ticked: saved in config.txt on this computer. "
                + "Unticked: used until you close SpendWise.");
        root.add(left(remember));
        gap(root, 4);
        root.add(left(dialogText("Your questions and money totals are sent to Google Gemini. "
                + "All calculations stay in SpendWise.", AdvisorTheme.MUTED)));
        gap(root, 14);

        // Buttons
        JButton disconnect = smallButton("Disconnect", false);
        JButton cancel = smallButton("Cancel", false);
        JButton test = smallButton("Test", false);
        JButton save = smallButton("Save and connect", true);
        JPanel actions = AdvisorUI.panel(new BorderLayout());
        JPanel rightButtons = AdvisorUI.panel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightButtons.add(cancel);
        rightButtons.add(test);
        rightButtons.add(save);
        if (connected) {
            JPanel leftButtons = AdvisorUI.panel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            leftButtons.add(disconnect);
            actions.add(leftButtons, BorderLayout.WEST);
        }
        actions.add(rightButtons, BorderLayout.EAST);
        root.add(left(actions));

        paste.addActionListener(e -> {
            try {
                Object text = Toolkit.getDefaultToolkit().getSystemClipboard()
                        .getData(DataFlavor.stringFlavor);
                keyField.setText(OnlineAIAdvisor.cleanKey(String.valueOf(text)));
                showResult(result, " ", AdvisorTheme.MUTED);
            } catch (Exception ex) {
                showResult(result, "Nothing to paste. Copy the key first.", AdvisorTheme.DANGER_TEXT);
            }
        });
        show.addActionListener(e -> {
            boolean hidden = keyField.getEchoChar() != 0;
            keyField.setEchoChar(hidden ? (char) 0 : hiddenChar);
            show.setText(hidden ? "Hide" : "Show");
        });
        cancel.addActionListener(e -> dialog.dispose());
        disconnect.addActionListener(e -> {
            advisor.disconnectOnline();
            String note = "Disconnected. I'll give offline advice from now on.";
            try {
                OnlineAIAdvisor.removeSavedKey();
            } catch (IOException ex) {
                note += " (The key could not be removed from config.txt: " + ex.getMessage() + ")";
            }
            dialog.dispose();
            addMessage(ChatMessage.fromWise("happy", note));
            refresh();
        });

        JButton[] all = {paste, show, test, save, disconnect};
        test.addActionListener(e -> runKeyTest(dialog, keyField, result, all, test, false, remember));
        save.addActionListener(e -> runKeyTest(dialog, keyField, result, all, save, true, remember));

        dialog.setContentPane(root);
        dialog.pack();
        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                dialog.pack();          // wrapped text knows its width now, so fit it fully
            }
        });
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    // Test the key in the background ("Connecting..."); if connect = true, switch on success
    private void runKeyTest(JDialog dialog, JPasswordField keyField, JTextArea result, JButton[] all,
                            JButton pressed, boolean connect, JCheckBox remember) {
        String key = OnlineAIAdvisor.cleanKey(new String(keyField.getPassword()));
        String problem = OnlineAIAdvisor.checkKeyFormat(key);
        if (problem != null) {
            showResult(result, problem, AdvisorTheme.DANGER_TEXT);
            return;
        }

        String label = pressed.getText();
        for (JButton b : all) {
            b.setEnabled(false);
        }
        pressed.setText("Connecting…");
        showResult(result, "Checking the key with Google Gemini…", AdvisorTheme.MUTED);
        OnlineAIAdvisor online = new OnlineAIAdvisor(key);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                try {
                    online.testConnection();
                    return null;                        // null = it worked
                } catch (AIServiceException ex) {
                    return friendlyKeyError(ex.getMessage());
                }
            }

            @Override
            protected void done() {
                String error;
                try {
                    error = get();
                } catch (Exception ex) {
                    error = "Something went wrong. Please try again.";
                }
                if (!dialog.isDisplayable()) {
                    return;                             // window was closed while testing
                }
                pressed.setText(label);
                for (JButton b : all) {
                    b.setEnabled(true);
                }
                if (error != null) {
                    showResult(result, error + (advisor.hasOnlineKey()
                            ? " Your current key is still being used." : " Mr. Wise stays offline."),
                            AdvisorTheme.DANGER_TEXT);
                    return;
                }
                if (!connect) {
                    showResult(result, "✓ This key works. Click \"Save and connect\" to use it.",
                            AdvisorTheme.SUCCESS);
                    return;
                }
                advisor.connectOnline(online);
                String note = "Connected! I'm now using Google Gemini to explain my answers.";
                try {
                    if (remember.isSelected()) {
                        OnlineAIAdvisor.saveKey(key);
                    } else {
                        OnlineAIAdvisor.removeSavedKey();   // keep it for this session only
                        note += " The key is only kept until you close SpendWise.";
                    }
                } catch (IOException ex) {
                    note += " (The key could not be saved to config.txt, so it is only kept "
                            + "until you close SpendWise.)";
                }
                dialog.dispose();
                addMessage(ChatMessage.fromWise("happy", note));
                refresh();
            }
        }.execute();
    }

    // Turn the technical error into plain words
    static String friendlyKeyError(String message) {
        String text = message == null ? "" : message;
        if (text.contains("HTTP 400") || text.contains("HTTP 401") || text.contains("HTTP 403")) {
            return "This key doesn't work. Check that you copied all of it.";
        } else if (text.contains("HTTP 429")) {
            return "This key has reached its free limit. Try again later.";
        } else if (text.contains("HTTP 404")) {
            return "The Gemini model in config.txt was not found.";
        } else if (text.startsWith("Gemini is busy")) {
            return "Google Gemini is busy right now. Try again in a minute.";
        } else if (text.startsWith("Cannot connect")) {
            return "Couldn't reach Google Gemini. Check your internet connection.";
        }
        return "Couldn't connect to Google Gemini.";
    }

    private void openKeyPage(Component parent) {
        try {
            Desktop.getDesktop().browse(new URI(KEY_PAGE));
        } catch (Exception | Error ex) {
            JOptionPane.showMessageDialog(parent, "Open this page in your browser:\n" + KEY_PAGE,
                    "Google AI Studio", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void showResult(JTextArea area, String text, Color color) {
        area.setText(text.isBlank() ? " " : text);
        area.setForeground(color);
        Window window = SwingUtilities.getWindowAncestor(area);
        if (window != null) {
            window.pack();              // grow if the message needs two lines
            window.pack();
        }
    }

    private JTextArea dialogText(String value, Color color) {
        JTextArea text = message(value, color, AdvisorTheme.SMALL);
        text.setColumns(36);
        return text;
    }

    private static <T extends JComponent> T left(T component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }

    // "Who answered" tag; hover to see the full reason
    private JLabel sourceTag(ChatMessage msg) {
        boolean online = msg.source.startsWith("Online");
        JLabel tag = AdvisorUI.label("\u25CF " + (online ? "Online AI" : "Offline"),
                AdvisorTheme.SMALL, online ? AdvisorTheme.SUCCESS : AdvisorTheme.MUTED);
        String tip = "Answered by: " + msg.source;
        if (msg.onlineError != null && !msg.onlineError.isEmpty()) {
            tip += ". Online AI unavailable: " + msg.onlineError;
        }
        tag.setToolTipText(tip);
        return tag;
    }

    private JLabel badge(String text) {
        JLabel label = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        label.setFont(AdvisorTheme.SMALL.deriveFont(Font.BOLD));
        label.setForeground(AdvisorTheme.PRIMARY);
        label.setBackground(AdvisorTheme.companionBackground());
        label.setBorder(new EmptyBorder(1, 8, 1, 8));
        return label;
    }

    // Rounded panel with an optional outline (border = null for none)
    private JPanel roundedPanel(LayoutManager layout, Color background, Color border, int stroke) {
        JPanel panel = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(background);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                if (border != null && stroke > 0) {
                    g2.setColor(border);
                    g2.setStroke(new BasicStroke(stroke));
                    int inset = stroke / 2;
                    g2.drawRoundRect(inset, inset, getWidth() - 1 - stroke + 1, getHeight() - 1 - stroke + 1,
                            14, 14);
                }
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }

    // Text field that shows a grey hint while it is empty
    private JTextField placeholderInput(String text) {
        JTextField field = new JTextField(text, 20) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(AdvisorTheme.MUTED);
                    g2.setFont(getFont());
                    Insets in = getInsets();
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(PLACEHOLDER, in.left,
                            (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                    g2.dispose();
                }
            }
        };
        JTextField style = AdvisorUI.input("", 20);   // copy the shared input style
        field.setFont(style.getFont());
        field.setForeground(style.getForeground());
        field.setCaretColor(style.getCaretColor());
        field.setBackground(style.getBackground());
        field.setBorder(style.getBorder());
        return field;
    }

    // Small text-only button, e.g. "Ask >"
    private JButton linkButton(String text) {
        JButton button = new JButton(text);
        button.setFont(AdvisorTheme.SMALL.deriveFont(Font.BOLD));
        button.setForeground(AdvisorTheme.SECONDARY);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setBorder(new EmptyBorder(2, 6, 2, 4));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    // Small icon-only button with a tooltip (e.g. remove)
    private JButton iconButton(String symbol, String tooltip) {
        JButton button = linkButton(symbol);
        button.setFont(AdvisorTheme.BODY.deriveFont(16f));
        button.setForeground(AdvisorTheme.MUTED);
        button.setToolTipText(tooltip);
        button.getAccessibleContext().setAccessibleName(tooltip);
        return button;
    }

    private JPanel centered(JComponent component) {
        JPanel panel = AdvisorUI.panel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        panel.add(component);
        return panel;
    }

    // "30 Dec" this year, "Feb 2027" for later years (fits the small tile)
    private String compactDate(LocalDate value) {
        if (value == null) {
            return "N/A";
        }
        String pattern = value.getYear() == LocalDate.now().getYear() ? "d MMM" : "MMM yyyy";
        return value.format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH));
    }

    private String moneyShort(double value) {
        return Double.isFinite(value) ? String.format(Locale.ROOT, "RM%,.0f", value) : "N/A";
    }

    private static String hex(Color color) {
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private JPanel vertical() {
        JPanel p = AdvisorUI.panel(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    private void gap(JPanel p, int h) {
        p.add(Box.createVerticalStrut(h));
    }

    private String money(double value) {
        return Double.isFinite(value) ? String.format(Locale.ROOT, "RM%,.2f", value) : "N/A";
    }

    private String shortDate(LocalDate value) {
        return value == null ? "N/A" : value.format(DATE);
    }

    private JTextArea message(String value, Color color) {
        JTextArea text = new JTextArea(value, 1, 20);
        styleText(text, color);
        return text;
    }

    private JTextArea message(String value, Color color, Font font) {
        JTextArea text = message(value, color);
        text.setFont(font);
        return text;
    }

    private void styleText(JTextArea text, Color color) {
        text.setFont(AdvisorTheme.BODY);
        text.setForeground(color);
        text.setEditable(false);
        text.setOpaque(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.setBorder(null);
    }

    // One chat message (from the user or from Mr. Wise)
    private static class ChatMessage {
        boolean fromUser;
        boolean error;
        String text;
        String rows;                 // "Label : value" lines
        String mascot = "happy";
        String source;               // which advisor answered
        String onlineError;          // why the online AI failed (empty if it worked)
        String note;                 // small grey line under the text
        PurchaseAnalysis analysis;   // purchase result card
        double[] question;           // price, months, monthly (for "Add to wishlist")
        String itemName;
        boolean addedToWishlist;
        boolean savedToHistory;

        static ChatMessage fromUser(String text) {
            ChatMessage m = new ChatMessage();
            m.fromUser = true;
            m.text = text;
            return m;
        }

        static ChatMessage fromWise(String mascot, String text) {
            ChatMessage m = new ChatMessage();
            m.mascot = mascot;
            m.text = text;
            return m;
        }

        static ChatMessage error(String text) {
            ChatMessage m = fromWise("surprised", text);
            m.error = true;
            return m;
        }
    }

    // Keeps its child at most maxWidth wide (left aligned) so long answers stay readable
    private static class CappedWidth extends JPanel {
        private final int maxWidth;

        CappedWidth(Component child, int maxWidth) {
            super(null);
            this.maxWidth = maxWidth;
            setOpaque(false);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            add(child);
        }

        private int innerWidth() {
            return Math.min(getWidth() > 0 ? getWidth() : maxWidth, maxWidth);
        }

        @Override
        public Dimension getPreferredSize() {
            Component child = getComponent(0);
            int width = innerWidth();
            child.setSize(width, child.getHeight() > 0 ? child.getHeight() : 10);
            child.doLayout();
            return new Dimension(width, child.getPreferredSize().height);
        }

        @Override
        public void doLayout() {
            getComponent(0).setBounds(0, 0, innerWidth(), getHeight());
        }
    }

    // Thin, theme-coloured scroll bar without arrow buttons
    private static class ThinScrollBarUI extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override
        protected JButton createDecreaseButton(int orientation) {
            return emptyButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return emptyButton();
        }

        private JButton emptyButton() {
            JButton button = new JButton();
            Dimension zero = new Dimension(0, 0);
            button.setPreferredSize(zero);
            button.setMinimumSize(zero);
            button.setMaximumSize(zero);
            return button;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
            // transparent track
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color base = AdvisorTheme.SECONDARY;
            g2.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(),
                    isThumbRollover() ? 200 : 130));
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
            g2.dispose();
        }
    }

    private static class ScrollContent extends JPanel implements Scrollable {
        ScrollContent() { super(new BorderLayout()); setOpaque(false); }
        public Dimension getPreferredScrollableViewportSize() { return new Dimension(600, 400); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return Math.max(18, r.height - 18); }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }
}