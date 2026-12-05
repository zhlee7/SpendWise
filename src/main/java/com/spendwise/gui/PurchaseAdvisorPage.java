package com.spendwise.gui;

import com.spendwise.AppContext;
import com.spendwise.ai.AdvisorService;
import com.spendwise.ai.ChatQuestion;
import com.spendwise.ai.OnlineAIAdvisor;
import com.spendwise.ai.RuleBasedAdvisor;
import com.spendwise.ai.SpendingSummary;
import com.spendwise.budget.FinancialSettings;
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
import java.io.IOException;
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
 */
public class PurchaseAdvisorPage extends JPanel {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final int MAX_MESSAGES = 100;
    private static final int WISHLIST_WIDTH = 300;
    // Short button labels and the full questions they send
    private static final String[] SUGGESTION_LABELS = {
        "Laptop for RM1800?", "Phone on instalment?", "My spending", "Will my money last?"
    };
    private static final String[] SUGGESTIONS = {
        "Can I afford a laptop for RM1800?",
        "Phone RM2400 or 12 x RM210?",
        "How is my spending this month?",
        "Will my money last this month?"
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
    private boolean scrollToBottom = true;
    private boolean wishlistOpen = false;
    private boolean narrow = false;        // chat area too small for side-by-side tiles
    private boolean twoRowChips = false;   // chat area too small for one row of suggestions
    private boolean sideBySide = true;     // room for chat and wishlist next to each other
    private String draft = "";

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

        addMessage(ChatMessage.fromWise("welcome",
                "Hi, I'm Mr. Wise! Ask me if you can afford something, how your spending "
                + "is going, or what to buy first from your wishlist."));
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
                if ((width < 620) != narrow || (width < 900) != twoRowChips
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
        twoRowChips = chatWidth() < 900;

        JPanel content = UIComponents.panel(new BorderLayout(0, 12));
        content.setBorder(new EmptyBorder(16, 20, 20, 20));

        JPanel header = UIComponents.panel(new BorderLayout(12, 0));
        JPanel titles = vertical();
        titles.add(UIComponents.caption("SPENDWISE  /  "
                + YearMonth.now().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))));
        titles.add(UIComponents.label("Ask Mr. Wise", ThemeManager.TITLE, ThemeManager.TEXT));
        titles.add(UIComponents.caption(
                "Check if you can afford something, review your spending and plan your wishlist."));
        header.add(titles, BorderLayout.CENTER);

        JPanel buttons = UIComponents.panel(new FlowLayout(FlowLayout.RIGHT, 6, 12));
        JButton clear = UIComponents.button("New chat", ThemeManager.companionBackground(),
                ThemeManager.TEXT);
        clear.setEnabled(!busy);
        clear.addActionListener(e -> clearChat());
        buttons.add(clear);
        String toggleText = "My wishlist (" + wishlist.getItemCount() + ")";
        if (wishlistOnly) {
            toggleText = "Back to chat";
        } else if (wishlistOpen) {
            toggleText = "Hide wishlist";
        }
        JButton toggle = UIComponents.button(toggleText);
        toggle.addActionListener(e -> {
            wishlistOpen = !wishlistOpen;
            refresh();
        });
        buttons.add(toggle);
        header.add(buttons, BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);

        JPanel body = UIComponents.panel(new BorderLayout(12, 0));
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

        JPanel background = UIComponents.pageBackground(new BorderLayout());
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
        JPanel card = UIComponents.card(new BorderLayout(0, 10));

        JPanel list = vertical();
        for (int i = 0; i < messageCount; i++) {
            list.add(messages[i].fromUser ? userBubble(messages[i]) : wiseBubble(messages[i]));
            gap(list, 10);
        }
        JPanel top = new ScrollContent();
        top.add(list, BorderLayout.NORTH);
        chatScroll = scroll(top);
        card.add(chatScroll, BorderLayout.CENTER);

        // Suggested questions + text box
        JPanel composer = vertical();
        JPanel chips = twoRowChips
                ? UIComponents.panel(new GridLayout(2, 2, 6, 6))
                : UIComponents.panel(new GridLayout(1, SUGGESTIONS.length, 6, 0));
        for (int i = 0; i < SUGGESTIONS.length; i++) {
            String question = SUGGESTIONS[i];
            JButton chip = UIComponents.button(SUGGESTION_LABELS[i],
                    ThemeManager.companionBackground(), ThemeManager.TEXT);
            chip.setToolTipText(question);
            chip.setFont(ThemeManager.SMALL);
            chip.setEnabled(!busy);
            chip.addActionListener(e -> ask(question));
            chips.add(chip);
        }
        composer.add(chips);
        gap(composer, 8);

        JPanel row = UIComponents.panel(new BorderLayout(8, 0));
        input = UIComponents.input(draft, 20);
        input.addActionListener(e -> ask(input.getText()));
        row.add(input, BorderLayout.CENTER);
        JButton send = UIComponents.button(busy ? "Thinking..." : "Send");
        send.setEnabled(!busy);
        send.addActionListener(e -> ask(input.getText()));
        row.add(send, BorderLayout.EAST);
        composer.add(row);
        card.add(composer, BorderLayout.SOUTH);

        if (!busy) {
            SwingUtilities.invokeLater(() -> input.requestFocusInWindow());
        }
        return card;
    }

    private JPanel userBubble(ChatMessage msg) {
        JPanel row = UIComponents.panel(new BorderLayout());
        JPanel bubble = UIComponents.card(new BorderLayout(), ThemeManager.SECONDARY);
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
        JPanel row = UIComponents.panel(new BorderLayout(8, 0));
        JPanel face = UIComponents.panel(new BorderLayout());
        face.add(MascotManager.getMascot(msg.mascot, 44), BorderLayout.NORTH);
        row.add(face, BorderLayout.WEST);

        JPanel bubble = UIComponents.card(new BorderLayout(), ThemeManager.CARD);
        bubble.setBorder(new EmptyBorder(10, 14, 10, 14));
        JPanel body = vertical();

        if (msg.analysis != null) {
            body.add(purchaseSummary(msg.analysis));
            gap(body, 8);
        }
        if (msg.text != null) {
            body.add(message(msg.text, msg.error ? ThemeManager.DANGER_TEXT : ThemeManager.TEXT));
        }
        if (msg.rows != null) {
            body.add(adviceTable(msg.rows));
        }
        if (msg.source != null) {
            gap(body, 4);
            body.add(UIComponents.caption("Answered by: " + msg.source));
            if (msg.onlineError != null && !msg.onlineError.isEmpty()) {
                // Shows why the online AI was not used (e.g. no API key, no internet)
                body.add(UIComponents.caption("Online AI unavailable: " + msg.onlineError));
            }
        }
        if (msg.question != null && !busy) {
            gap(body, 8);
            JPanel actions = UIComponents.panel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            if (msg.addedToWishlist) {
                actions.add(UIComponents.caption("In your wishlist"));
            } else {
                JButton add = smallButton("+ Add to wishlist", true);
                add.addActionListener(e -> addToWishlist(msg));
                actions.add(add);
            }
            if (msg.savedToHistory) {
                actions.add(UIComponents.caption("  Saved to history"));
            } else {
                JButton save = smallButton("Save to history", false);
                save.setToolTipText("Save this analysis to your purchase history");
                save.addActionListener(e -> saveToHistory(msg));
                actions.add(save);
            }
            body.add(actions);
        }
        bubble.add(body, BorderLayout.CENTER);
        row.add(bubble, BorderLayout.CENTER);
        return row;
    }

    // Verdict + one small tile per payment option (numbers from Java)
    private JPanel purchaseSummary(PurchaseAnalysis analysis) {
        JPanel box = vertical();
        PaymentOption best = analysis.getRecommendedOption();
        box.add(UIComponents.caption(analysis.getPurchase().getItemName().toUpperCase(Locale.ROOT)
                + "  ·  " + money(analysis.getPurchase().getPrice())));
        String headline = analysis.hasEnoughData() ? verdict(best) + "  ·  " + buyDateText(analysis)
                : "Can't tell yet  ·  add some expenses first";
        box.add(UIComponents.label(headline,
                ThemeManager.HEADING, ThemeManager.TEXT));
        gap(box, 8);

        JPanel tiles = narrow
                ? UIComponents.panel(new GridLayout(analysis.getOptionCount(), 1, 0, 6))
                : UIComponents.panel(new GridLayout(1, analysis.getOptionCount(), 8, 0));
        for (int i = 0; i < analysis.getOptionCount(); i++) {
            tiles.add(optionTile(analysis, i));
        }
        box.add(tiles);
        return box;
    }

    private JPanel optionTile(PurchaseAnalysis analysis, int index) {
        PaymentOption option = analysis.getOption(index);
        boolean affordable = option.isAffordable(analysis.getAvailableSavings(),
                analysis.getMonthlyAvailableFunds());
        boolean best = option == analysis.getRecommendedOption();

        JPanel tile = UIComponents.card(new BorderLayout(), ThemeManager.BACKGROUND);
        tile.setBorder(new EmptyBorder(8, 10, 8, 10));
        JPanel body = vertical();
        body.add(UIComponents.label(shortName(option), ThemeManager.BODY.deriveFont(Font.BOLD),
                ThemeManager.TEXT));
        gap(body, 4);
        body.add(pill(best ? "Best" : affordable ? "OK" : "No",
                best || affordable ? "On Track" : "High Risk"));
        gap(body, 4);
        body.add(UIComponents.label(tileDetail(option, analysis), ThemeManager.SMALL, ThemeManager.TEXT));
        if (option.getExtraCost() > 0.01) {
            body.add(UIComponents.label("+" + money(option.getExtraCost()) + " extra",
                    ThemeManager.SMALL, ThemeManager.WARNING_TEXT));
        }

        LocalDate date = analysis.getSurvivalDate(index);
        boolean early = date != null && date.isBefore(YearMonth.now().atEndOfMonth());
        String lasts = date != null ? "Lasts to " + shortDate(date)
                : analysis.hasEnoughData() ? "Lasts: no limit" : "Lasts: no data yet";
        body.add(UIComponents.label(lasts, ThemeManager.SMALL,
                early ? ThemeManager.DANGER_TEXT : ThemeManager.MUTED));
        tile.add(body, BorderLayout.CENTER);
        return tile;
    }

    // ================= Wishlist =================

    private JPanel wishlistCard() {
        JPanel card = UIComponents.card(new BorderLayout(0, 10));
        if (sideBySide) {
            card.setPreferredSize(new Dimension(WISHLIST_WIDTH, 100));
        }

        JPanel head = vertical();
        JPanel titleRow = UIComponents.panel(new BorderLayout());
        titleRow.add(UIComponents.heading("My wishlist"), BorderLayout.WEST);
        JButton addItem = smallButton("+ Add item", true);
        addItem.addActionListener(e -> addItemManually());
        JPanel addHolder = UIComponents.panel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        addHolder.add(addItem);
        titleRow.add(addHolder, BorderLayout.EAST);
        head.add(titleRow);
        gap(head, 4);
        try {
            double safe = analyzer.getSafeToSpendNow();
            head.add(UIComponents.caption("Safe to spend now: "
                    + (Double.isNaN(safe) ? "need spending data" : money(safe))));
            head.add(UIComponents.caption("Spare each month: ~"
                    + money(analyzer.estimateMonthlyAvailableFunds()) + " (estimate)"));
            head.add(UIComponents.caption("Money lasts to: " + shortDate(analyzer.predictSurvivalDate(0))));
        } catch (InvalidAmountException ex) {
            head.add(UIComponents.caption(ex.getMessage()));
        }
        card.add(head, BorderLayout.NORTH);

        JPanel list = vertical();
        if (wishlist.getItemCount() == 0) {
            list.add(message("Your wishlist is empty. Ask Mr. Wise about an item, then tap "
                    + "\"Add to wishlist\".", ThemeManager.MUTED));
        }
        for (int i = 0; i < wishlist.getItemCount(); i++) {
            list.add(wishlistRow(i));
            gap(list, 8);
        }
        JPanel top = new ScrollContent();
        top.add(list, BorderLayout.NORTH);
        card.add(scroll(top), BorderLayout.CENTER);

        JButton plan = UIComponents.button("What should I buy first?");
        plan.setEnabled(!busy);
        plan.addActionListener(e -> ask("What should I buy first?"));
        card.add(plan, BorderLayout.SOUTH);
        return card;
    }

    private JPanel wishlistRow(int index) {
        WishlistItem item = wishlist.getItem(index);
        JPanel row = UIComponents.card(new BorderLayout(0, 6), ThemeManager.BACKGROUND);
        row.setBorder(new EmptyBorder(10, 12, 10, 12));

        // Top line: item name with small actions on the right
        JPanel top = UIComponents.panel(new BorderLayout(8, 0));
        top.add(UIComponents.label(item.getName(), ThemeManager.BODY.deriveFont(Font.BOLD),
                ThemeManager.TEXT), BorderLayout.CENTER);
        JPanel actions = UIComponents.panel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        JButton askButton = smallButton("Ask", true);
        askButton.setEnabled(!busy);
        askButton.setToolTipText("Ask Mr. Wise about " + item.getName());
        askButton.addActionListener(e -> askAboutItem(item));
        actions.add(askButton);
        JButton remove = smallButton("Remove", false);
        remove.setToolTipText("Remove " + item.getName());
        remove.addActionListener(e -> removeFromWishlist(index));
        actions.add(remove);
        top.add(actions, BorderLayout.EAST);
        row.add(top, BorderLayout.NORTH);

        // Price, then status
        JPanel info = vertical();
        String price = money(item.getPrice());
        if (item.getInstalmentMonths() > 0) {
            price += "  or  " + item.getInstalmentMonths() + " x " + money(item.getInstalmentPayment());
        }
        info.add(UIComponents.caption(price));
        gap(info, 6);
        try {
            PurchaseAnalysis analysis = planner.analyse(item);
            String status = planner.getStatus(analysis);
            if (status.equals("Save first")) {
                info.add(pill("From " + shortDate(planner.getBuyDate(analysis)), "At Risk"));
            } else {
                info.add(pill(status, status.equals("Not yet") ? "High Risk"
                        : status.equals("Need data") ? "At Risk" : "On Track"));
            }
        } catch (InvalidAmountException | InvalidPaymentPlanException ex) {
            info.add(UIComponents.caption(ex.getMessage()));
        }
        row.add(info, BorderLayout.CENTER);
        return row;
    }

    // Compact button for lists (primary = filled blue, otherwise light)
    private JButton smallButton(String text, boolean primary) {
        JButton button = primary ? UIComponents.button(text)
                : UIComponents.button(text, ThemeManager.companionBackground(), ThemeManager.TEXT);
        button.setFont(ThemeManager.SMALL);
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
            Purchase purchase = new Purchase(name, "Others", price);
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
                    + " to your purchase history."));
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Purchase history",
                    JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "The purchase history could not be saved: "
                    + ex.getMessage(), "Purchase history", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    // "+ Add item": type the details yourself
    private void addItemManually() {
        JTextField name = UIComponents.input("", 14);
        JTextField price = UIComponents.input("", 10);
        JTextField months = UIComponents.input("", 4);
        JTextField monthly = UIComponents.input("", 8);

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
        addMessage(ChatMessage.fromWise("welcome",
                "New chat started. What would you like to check?"));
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
            return "not possible yet";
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
        JPanel table = UIComponents.panel(new GridBagLayout());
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
            table.add(UIComponents.label(label, ThemeManager.SMALL.deriveFont(Font.BOLD),
                    ThemeManager.MUTED), c);

            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            table.add(message(value, ThemeManager.TEXT), c);
        }
        return table;
    }

    // Coloured pill with custom text (colour taken from a shared status name)
    private JLabel pill(String text, String colourStatus) {
        JLabel label = UIComponents.status(colourStatus);
        label.setText("●  " + text);
        return label;
    }

    private JScrollPane scroll(JPanel view) {
        JScrollPane pane = new JScrollPane(view);
        pane.setBorder(null);
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pane.getVerticalScrollBar().setUnitIncrement(18);
        return pane;
    }

    private JPanel vertical() {
        JPanel p = UIComponents.panel(null);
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

    private void styleText(JTextArea text, Color color) {
        text.setFont(ThemeManager.BODY);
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

    private static class ScrollContent extends JPanel implements Scrollable {
        ScrollContent() { super(new BorderLayout()); setOpaque(false); }
        public Dimension getPreferredScrollableViewportSize() { return new Dimension(600, 400); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return Math.max(18, r.height - 18); }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }
}