package com.spendwise;

import com.spendwise.exception.InvalidBudgetException;
import com.spendwise.gui.MainFrame;
import com.spendwise.gui.ThemeManager;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.Scanner;
import java.util.concurrent.CountDownLatch;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
/**
 *main entry point for SpendWise
 * @author ziaho
 */

public class SpendWise {

    public static void main(String[] args) {

        if (args.length == 1 && args[0].equals("--help")) {
            showUsage();
            return;
        }

        if (args.length > 1 || (args.length == 1 && !args[0].equals("--gui") && !args[0].equals("--console"))) {
            System.err.println("Invalid startup arguments.");
            showUsage();
            return;
        }

        boolean guiMode = args.length == 0 || args[0].equals("--gui");

        if (guiMode && GraphicsEnvironment.isHeadless()) {
            System.err.println("GUI mode requires a graphical environment. Use --console instead.");
            return;
        }

        // Acquire the lock before loading or preparing any application data.
        try (ApplicationLock lock = ApplicationLock.tryAcquire()) {

            if (lock == null) {
                showError(guiMode, "SpendWise is already running in this working directory. Close it before starting another instance.");
                return;
            }

            AppContext context;

            try {
                context = new AppContext();
            } catch (IOException e) {
                showError(guiMode, "Unable to initialize SpendWise. Storage error: " + e.getMessage());
                return;
            } catch (InvalidBudgetException e) {
                showError(guiMode, "Unable to initialize SpendWise. Budget error: " + e.getMessage());
                return;
            }

            if (guiMode) {
                runGui(context);
            } else {
                runConsole(context);
            }

        } catch (IOException e) {
            showError(guiMode, "Unable to acquire or release the SpendWise application lock: " + e.getMessage());
        }
    }

    // First start with no data: offer example data so every page has something to show
    private static void offerSampleData(AppContext context) {
        if (!SampleData.isEmpty(context)) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(null,
                "Welcome to SpendWise! You don't have any data yet.\n"
                + "Load sample data (2 months of transactions, budgets and a wishlist) to explore the app?\n"
                + "You can delete these records later on the Transactions page.",
                "Load sample data?", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            SampleData.load(context);
            context.saveAll();
        } catch (IOException e) {
            showError(true, "Sample data was added but could not be saved: " + e.getMessage());
        } catch (com.spendwise.exception.InvalidTransactionException
                | InvalidBudgetException
                | com.spendwise.exception.InvalidAmountException
                | com.spendwise.exception.InvalidPaymentPlanException e) {
            showError(true, "Unable to load sample data: " + e.getMessage());
        }
    }

    // Run the console using a single Scanner and shared context.
    private static void runConsole(AppContext context) {

        try (Scanner sc = new Scanner(System.in)) {
            ConsoleMenu menu = new ConsoleMenu(context);
            menu.run(sc);
        } catch (IOException e) {
            System.err.println("Unable to save all pending financial changes.");
            System.err.println("Storage error: " + e.getMessage());
            System.err.println("Warning: Unsaved changes may be lost.");
        }
    }

    // Create Swing components on the EDT and retain the lock until the window closes.
    private static void runGui(AppContext context) {

        CountDownLatch closed = new CountDownLatch(1);

        SwingUtilities.invokeLater(() -> {
            try {
                ThemeManager.setDarkMode(false);
                com.spendwise.gui.WelcomeScreen.showWelcome();
                offerSampleData(context);
                MainFrame frame = new MainFrame(context);

                frame.addWindowListener(new WindowAdapter() {
                    @Override
                    public void windowClosed(WindowEvent e) {
                        closed.countDown();
                    }
                });

                frame.setVisible(true);

            } catch (RuntimeException | LinkageError | java.awt.AWTError e) {
                try {
                    e.printStackTrace();
                    showError(true, "Unable to start the SpendWise GUI: " + e.getMessage());

                    // Clean up windows if GUI construction was only partially successful.
                    for (Window window : Window.getWindows()) {
                        window.dispose();
                    }
                } finally {
                    closed.countDown();
                }
            }
        });

        // Wait on the main thread, never on the Swing event thread.
        boolean interrupted = false;

        while (true) {
            try {
                closed.await();
                break;
            } catch (InterruptedException e) {
                // Do not release the application lock while the GUI is still open.
                interrupted = true;
            }
        }

        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    // Display startup errors in the terminal and, for GUI mode, in a dialog.
    private static void showError(boolean guiMode, String message) {

        System.err.println(message);

        if (guiMode && !GraphicsEnvironment.isHeadless()) {
            Runnable dialog = () -> JOptionPane.showMessageDialog(null, message, "SpendWise Error", JOptionPane.ERROR_MESSAGE);

            if (SwingUtilities.isEventDispatchThread()) {
                dialog.run();
            } else {
                SwingUtilities.invokeLater(dialog);
            }
        }
    }

    private static void showUsage() {

        System.out.println("Usage: java -jar SpendWise-1.0-SNAPSHOT.jar [--gui | --console | --help]");
        System.out.println("No argument or --gui: Launch the graphical interface.");
        System.out.println("--console: Launch the console interface.");
        System.out.println("--help: Display these startup options.");
    }
}
