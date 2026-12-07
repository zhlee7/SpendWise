package com.spendwise.ai;

import com.spendwise.exception.AIServiceException;
import com.spendwise.purchase.PurchaseAnalysis;

/**
 * Tries the online AI first and switches to the offline advisor if it fails.
 * @author irene
 */
public class AdvisorService {

    // volatile: the GUI can switch keys while an answer is being prepared
    private volatile AIAdvisor primaryAdvisor;   // can be null (offline only)
    private final AIAdvisor backupAdvisor;
    private volatile boolean onlineVerified = false;   // true once Gemini has really worked
    private String lastAdvisorUsed = "";
    private String lastErrorMessage = "";

    // Constructor
    public AdvisorService(AIAdvisor primaryAdvisor, AIAdvisor backupAdvisor) {
        this.primaryAdvisor = primaryAdvisor;
        this.backupAdvisor = backupAdvisor;
    }

    // Use a new online advisor (after its key passed the connection test)
    public void connectOnline(OnlineAIAdvisor online) {
        primaryAdvisor = online;
        onlineVerified = true;
        lastErrorMessage = "";
    }

    // Stop using the online AI; every answer comes from the offline advisor
    public void disconnectOnline() {
        primaryAdvisor = null;
        onlineVerified = false;
        lastErrorMessage = "No API key. Use \"Connect AI\" to add one.";
    }

    // True when an online advisor with an API key is set
    public boolean hasOnlineKey() {
        AIAdvisor primary = primaryAdvisor;
        return primary instanceof OnlineAIAdvisor && ((OnlineAIAdvisor) primary).hasKey();
    }

    // True only after the online AI has worked (tested or answered) and has not failed since
    public boolean isOnlineVerified() {
        return onlineVerified && hasOnlineKey();
    }

    // Check a key that was loaded from config.txt (call this in the background)
    public boolean verifyOnline() {
        AIAdvisor primary = primaryAdvisor;
        if (!(primary instanceof OnlineAIAdvisor) || !((OnlineAIAdvisor) primary).hasKey()) {
            onlineVerified = false;
            return false;
        }
        try {
            ((OnlineAIAdvisor) primary).testConnection();
            onlineVerified = true;
            lastErrorMessage = "";
        } catch (AIServiceException e) {
            onlineVerified = false;
            lastErrorMessage = e.getMessage();
        }
        return onlineVerified;
    }

    public String getPurchaseAdvice(PurchaseAnalysis analysis) {
        AIAdvisor primary = primaryAdvisor;
        if (primary != null) {
            try {
                String advice = primary.getPurchaseAdvice(analysis);
                onlineWorked(primary);
                return advice;
            } catch (AIServiceException e) {
                onlineFailed(e);
            }
        }
        return useBackupForPurchase(analysis);
    }

    public String getSpendingAdvice(SpendingSummary summary) {
        AIAdvisor primary = primaryAdvisor;
        if (primary != null) {
            try {
                String advice = primary.getSpendingAdvice(summary);
                onlineWorked(primary);
                return advice;
            } catch (AIServiceException e) {
                onlineFailed(e);
            }
        }
        return useBackupForSpending(summary);
    }

    public String answerQuestion(String question, SpendingSummary summary) {
        AIAdvisor primary = primaryAdvisor;
        if (primary != null) {
            try {
                String answer = primary.answerQuestion(question, summary);
                onlineWorked(primary);
                return answer;
            } catch (AIServiceException e) {
                onlineFailed(e);
            }
        }
        lastAdvisorUsed = backupAdvisor.getName();
        try {
            return backupAdvisor.answerQuestion(question, summary);
        } catch (AIServiceException e) {
            return "Advice is not available right now.";
        }
    }

    private void onlineWorked(AIAdvisor primary) {
        lastAdvisorUsed = primary.getName();
        lastErrorMessage = "";
        onlineVerified = true;
    }

    private void onlineFailed(AIServiceException e) {
        lastErrorMessage = e.getMessage();
        onlineVerified = false;
    }

    private String useBackupForPurchase(PurchaseAnalysis analysis) {
        lastAdvisorUsed = backupAdvisor.getName();
        try {
            return backupAdvisor.getPurchaseAdvice(analysis);
        } catch (AIServiceException e) {
            return "Advice is not available right now.";
        }
    }

    private String useBackupForSpending(SpendingSummary summary) {
        lastAdvisorUsed = backupAdvisor.getName();
        try {
            return backupAdvisor.getSpendingAdvice(summary);
        } catch (AIServiceException e) {
            return "Advice is not available right now.";
        }
    }

    // Which advisor produced the last answer (shown in the GUI)
    public String getLastAdvisorUsed() {
        return lastAdvisorUsed;
    }

    // Why the online AI failed (empty if it worked)
    public String getLastErrorMessage() {
        return lastErrorMessage;
    }
}
