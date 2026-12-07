package com.spendwise.ai;

import com.spendwise.exception.AIServiceException;
import java.io.File;
import java.io.FileWriter;
import java.nio.file.Files;

/**
 * Checks the "Connect AI" helpers (run this file directly).
 * Uses a temporary file only; the real config.txt is never touched.
 * @author irene
 */
public class ConnectAITest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        String key = "AIzaSyA1234567890abcdefghijklmnopqrstu";

        // 1. Cleaning and checking a pasted key
        check("Spaces and line breaks removed", OnlineAIAdvisor.cleanKey("  AIza Sy12\n34 ").equals("AIzaSy1234"));
        check("Null key becomes empty", OnlineAIAdvisor.cleanKey(null).isEmpty());
        check("AIza key accepted", OnlineAIAdvisor.checkKeyFormat(" " + key + "\n") == null);
        check("Other Google key format accepted", OnlineAIAdvisor.checkKeyFormat("AQ.Ab8RN6Lw1234567890abcdefghij") == null);
        check("Empty key rejected", OnlineAIAdvisor.checkKeyFormat("  ") != null);
        check("OpenAI key rejected", OnlineAIAdvisor.checkKeyFormat("sk-proj-1234567890abcdefghijklmnop") != null);
        check("Too short key rejected", OnlineAIAdvisor.checkKeyFormat("abc") != null);

        // 2. Saving keeps other lines such as GEMINI_MODEL
        File file = File.createTempFile("spendwise-config", ".txt");
        file.deleteOnExit();
        try (FileWriter writer = new FileWriter(file)) {
            writer.write("GEMINI_API_KEY=oldkey\nGEMINI_MODEL=gemini-test\n");
        }
        OnlineAIAdvisor.writeKey(file, key);
        check("New key saved", key.equals(OnlineAIAdvisor.readConfig(file, "GEMINI_API_KEY")));
        check("Model line kept", "gemini-test".equals(OnlineAIAdvisor.readConfig(file, "GEMINI_MODEL")));
        check("Old key replaced, not duplicated", count(file, "GEMINI_API_KEY=") == 1);

        // 3. Removing the key keeps the model line
        OnlineAIAdvisor.writeKey(file, null);
        check("Key removed", OnlineAIAdvisor.readConfig(file, "GEMINI_API_KEY") == null);
        check("Model line still there", "gemini-test".equals(OnlineAIAdvisor.readConfig(file, "GEMINI_MODEL")));

        // 4. Removing from a missing file does not create one
        File missing = new File(file.getParentFile(), "spendwise-missing-" + System.nanoTime() + ".txt");
        OnlineAIAdvisor.writeKey(missing, null);
        check("Missing file not created", !missing.exists());

        // 5. Switching the advisor while running
        AdvisorService service = new AdvisorService(null, new RuleBasedAdvisor());
        check("Starts offline", !service.hasOnlineKey());
        service.connectOnline(new OnlineAIAdvisor(key));
        check("Connected after connectOnline", service.hasOnlineKey());
        check("No error after connecting", service.getLastErrorMessage().isEmpty());
        service.disconnectOnline();
        check("Offline after disconnect", !service.hasOnlineKey());
        service.connectOnline(new OnlineAIAdvisor("   "));
        check("Blank key does not count as online", !service.hasOnlineKey());

        // 6. A saved key is not "Online" until it has worked
        AdvisorService saved = new AdvisorService(new OnlineAIAdvisor(key), new RuleBasedAdvisor());
        check("Saved key starts unverified", saved.hasOnlineKey() && !saved.isOnlineVerified());
        saved.connectOnline(new OnlineAIAdvisor(key));
        check("Verified after a successful test", saved.isOnlineVerified());
        saved.disconnectOnline();
        check("Not verified after disconnect", !saved.isOnlineVerified());
        AdvisorService noKey = new AdvisorService(new OnlineAIAdvisor(""), new RuleBasedAdvisor());
        check("verifyOnline without a key is false", !noKey.verifyOnline());

        // 7. Testing without a key fails with a clear message (no internet needed)
        try {
            new OnlineAIAdvisor("").testConnection();
            check("Empty key test should fail", false);
        } catch (AIServiceException e) {
            check("Empty key test fails clearly", e.getMessage().startsWith("No API key"));
        }

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static int count(File file, String text) throws Exception {
        int found = 0;
        for (String line : Files.readAllLines(file.toPath())) {
            if (line.startsWith(text)) {
                found++;
            }
        }
        return found;
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (ok) {
            passed++;
        } else {
            failed++;
        }
    }
}
