package com.spendwise.ai;

import com.spendwise.exception.AIServiceException;
import com.spendwise.purchase.PurchaseAnalysis;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;

/**
 * Online advisor that uses the Google Gemini API.
 * Java calculates all the numbers; the AI only adds a one-line explanation.
 * @author irene
 */
public class OnlineAIAdvisor extends AIAdvisor {

    private static final String CONFIG_FILE = "config.txt";
    private static final String KEY_NAME = "GEMINI_API_KEY";
    private static final int MAX_CONFIG_LINES = 50;
    private static final String DEFAULT_MODEL = "gemini-3.1-flash-lite";
    private static final String API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/";

    private final String apiKey;          // null if not found
    private final String model;
    private final RuleBasedAdvisor facts = new RuleBasedAdvisor();

    // Constructor: reads the API key from config.txt
    public OnlineAIAdvisor() {
        this.apiKey = readConfig(KEY_NAME);
        String savedModel = readConfig("GEMINI_MODEL");
        this.model = (savedModel == null) ? DEFAULT_MODEL : savedModel;
    }

    // Constructor: uses a key typed in the "Connect AI" window
    public OnlineAIAdvisor(String apiKey) {
        this.apiKey = cleanKey(apiKey);
        String savedModel = readConfig("GEMINI_MODEL");
        this.model = (savedModel == null) ? DEFAULT_MODEL : savedModel;
    }

    public boolean hasKey() {
        return apiKey != null && !apiKey.isEmpty();
    }

    // Send a tiny request to check that the key works (throws with the reason if not)
    public void testConnection() throws AIServiceException {
        askGemini("Reply with the single word OK.", 20);
    }

    // Remove spaces and line breaks that often come along when copying a key
    public static String cleanKey(String key) {
        if (key == null) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (!Character.isWhitespace(c)) {
                result.append(c);
            }
        }
        return result.toString();
    }

    // Quick check before testing online: null if the key could be a Gemini key,
    // otherwise the reason it can't be. Google decides if the key really works.
    public static String checkKeyFormat(String key) {
        String cleaned = cleanKey(key);
        if (cleaned.isEmpty()) {
            return "Paste your API key first.";
        }
        if (cleaned.startsWith("sk-")) {
            return "This looks like an OpenAI or Claude key. Mr. Wise only works with Google Gemini keys.";
        }
        if (cleaned.length() < 20) {
            return "This key looks too short. Check that you copied all of it.";
        }
        return null;
    }

    // True if config.txt already has a saved key
    public static boolean hasSavedKey() {
        String saved = readConfig(KEY_NAME);
        return saved != null && !saved.isEmpty();
    }

    // Save the key in config.txt (other lines such as GEMINI_MODEL are kept)
    public static void saveKey(String key) throws IOException {
        writeKey(new File(CONFIG_FILE), cleanKey(key));
    }

    // Delete the key line from config.txt (other lines are kept)
    public static void removeSavedKey() throws IOException {
        writeKey(new File(CONFIG_FILE), null);
    }

    // Rewrite the config file: keep every other line, replace or drop the key line
    static void writeKey(File file, String key) throws IOException {
        String[] lines = new String[MAX_CONFIG_LINES];
        int count = 0;

        if (file.exists()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null && count < MAX_CONFIG_LINES) {
                    if (!line.trim().startsWith(KEY_NAME + "=")) {
                        lines[count] = line;
                        count++;
                    }
                }
            }
        } else if (key == null) {
            return;                               // nothing to remove
        }

        try (FileWriter writer = new FileWriter(file)) {
            if (key != null) {
                writer.write(KEY_NAME + "=" + key + System.lineSeparator());
            }
            for (int i = 0; i < count; i++) {
                writer.write(lines[i] + System.lineSeparator());
            }
        }
    }

    @Override
    public String getName() {
        return "Online AI (Gemini)";
    }

    @Override
    public String getPurchaseAdvice(PurchaseAnalysis analysis) throws AIServiceException {

        // 1. Java builds the list of accurate numbers
        String list = facts.getPurchaseAdvice(analysis);

        // 2. The AI explains the verdict in one sentence
        String prompt = "You are a friendly financial coach for a university student in Malaysia. "
                + "The student wants to buy: " + analysis.getPurchase().getItemName()
                + " (RM " + String.format("%.2f", analysis.getPurchase().getPrice()) + ").\n"
                + "Here is the analysis calculated by our app:\n" + list + "\n\n"
                + "In ONE short sentence (max 20 words), explain why the verdict makes sense. "
                + "Use only the numbers above, copied exactly; never calculate new numbers. "
                + "Plain text only, no markdown.";

        return list + "\n" + String.format("%-13s: %s", "Why", askGemini(prompt));
    }

    @Override
    public String getSpendingAdvice(SpendingSummary summary) throws AIServiceException {

        String list = facts.getSpendingAdvice(summary);

        String prompt = "You are a friendly financial coach for a university student in Malaysia. "
                + "Here is the student's spending summary for this month:\n" + list + "\n\n"
                + "Give ONE specific, practical saving idea in one short sentence (max 20 words) "
                + "that is different from the Tip above. Do not name specific apps or brands. "
                + "If you mention a number, copy it exactly from the summary; never calculate new numbers. "
                + "Plain text only, no markdown.";

        return list + "\n" + String.format("%-13s: %s", "AI idea", askGemini(prompt));
    }

    @Override
    public String answerQuestion(String question, SpendingSummary summary) throws AIServiceException {

        String figures = facts.getSpendingAdvice(summary);

        String prompt = "You are Mr. Wise, a friendly financial coach inside SpendWise, "
                + "a budgeting app for university students in Malaysia.\n"
                + "The student's figures calculated by the app:\n" + figures + "\n"
                + "Balance: RM " + String.format("%.2f", summary.getBalance())
                + ", emergency reserve: RM " + String.format("%.2f", summary.getEmergencyReserve()) + "\n\n"
                + "Student's question: " + question + "\n\n"
                + "Answer in at most 3 short sentences. Use only the figures above, copy them exactly "
                + "as written and never calculate new numbers yourself. "
                + "If the question is not about the student's money, do not answer it: reply with one short, "
                + "friendly sentence saying you can only help with money questions in SpendWise. "
                + "Plain text only, no markdown.";

        return String.format("%-13s: %s", "Mr. Wise", askGemini(prompt, 300));
    }

    // Send a prompt to Gemini and return its reply
    private String askGemini(String prompt) throws AIServiceException {
        return askGemini(prompt, 160);
    }

    private static final String BUSY = "Gemini is busy right now";

    // Ask Gemini; if its servers are busy (HTTP 5xx), wait 2 seconds and try once more
    private String askGemini(String prompt, int maxLength) throws AIServiceException {
        try {
            return sendRequest(prompt, maxLength);
        } catch (AIServiceException e) {
            if (e.getMessage() == null || !e.getMessage().startsWith(BUSY)) {
                throw e;
            }
            try {
                Thread.sleep(2000);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw e;
            }
            return sendRequest(prompt, maxLength);
        }
    }

    private String sendRequest(String prompt, int maxLength) throws AIServiceException {

        if (apiKey == null || apiKey.isEmpty()) {
            throw new AIServiceException("No API key yet. Use \"Connect AI\" in Mr. Wise to add one.");
        }

        String body = "{\"contents\":[{\"parts\":[{\"text\":\""
                + escapeJson(prompt) + "\"}]}]}";

        HttpURLConnection connection = null;

        try {
            connection = (HttpURLConnection) URI.create(
                    API_URL + model + ":generateContent").toURL().openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("x-goog-api-key", apiKey);
            connection.setConnectTimeout(5000);   // 5 seconds
            connection.setReadTimeout(30000);     // 30 seconds
            connection.setDoOutput(true);

            // Send the request
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }

            // Read the response
            int status = connection.getResponseCode();

            if (status != 200) {
                throw new AIServiceException(describeError(status));
            }

            String reply = extractText(readAll(connection.getInputStream()));
            return cleanReply(reply, maxLength);

        } catch (IOException e) {
            throw new AIServiceException("Cannot connect to Gemini: " + e.getMessage());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // Friendly message for common HTTP errors
    private String describeError(int status) {
        if (status == 400 || status == 401 || status == 403) {
            return "Gemini rejected the request (HTTP " + status + "). Check the API key.";
        } else if (status == 404) {
            return "Model '" + model + "' not found (HTTP 404). Set GEMINI_MODEL in config.txt.";
        } else if (status == 429) {
            return "Gemini free quota used up (HTTP 429). Try again later.";
        } else if (status >= 500) {
            return BUSY + " (HTTP " + status + "). Try again in a minute.";
        }
        return "Gemini error (HTTP " + status + ").";
    }

    // Read a whole stream into one String
    private String readAll(InputStream stream) throws IOException {
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                text.append(line).append('\n');
            }
        }
        return text.toString();
    }

    // Find the first "text" value in Gemini's JSON reply (no JSON library needed)
    static String extractText(String json) throws AIServiceException {

        int key = json.indexOf("\"text\"");
        if (key == -1) {
            throw new AIServiceException("Gemini gave an empty reply.");
        }

        int start = json.indexOf('"', json.indexOf(':', key) + 1) + 1;
        StringBuilder value = new StringBuilder();

        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);

            if (c == '"') {
                return value.toString();          // end of the string
            }

            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(++i);
                if (next == 'n') {
                    value.append('\n');
                } else if (next == 't') {
                    value.append('\t');
                } else if (next == 'u' && i + 4 < json.length()) {
                    value.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16));
                    i += 4;
                } else {
                    value.append(next);           // \" \\ \/
                }
            } else {
                value.append(c);
            }
        }

        throw new AIServiceException("Gemini reply could not be read.");
    }

    // Make the reply one tidy line
    private String cleanReply(String reply, int maxLength) throws AIServiceException {
        String cleaned = reply.replace("\n", " ").replace("*", "").trim();

        if (cleaned.isEmpty()) {
            throw new AIServiceException("Gemini gave an empty reply.");
        }
        if (cleaned.length() > maxLength) {
            cleaned = cleaned.substring(0, maxLength - 3) + "...";
        }
        return cleaned;
    }

    // Escape special characters so the prompt is valid JSON
    static String escapeJson(String text) {
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);

            if (c == '"') {
                result.append("\\\"");
            } else if (c == '\\') {
                result.append("\\\\");
            } else if (c == '\n') {
                result.append("\\n");
            } else if (c == '\r') {
                result.append("\\r");
            } else if (c == '\t') {
                result.append("\\t");
            } else if (c < 0x20) {
                result.append(String.format("\\u%04x", (int) c));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    // Read a value such as GEMINI_API_KEY=abc from config.txt (null if missing)
    private static String readConfig(String name) {
        return readConfig(new File(CONFIG_FILE), name);
    }

    static String readConfig(File file, String name) {

        if (!file.exists()) {
            return null;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith(name + "=")) {
                    return line.substring(name.length() + 1).trim();
                }
            }
        } catch (IOException e) {
            return null;
        }
        return null;
    }
}