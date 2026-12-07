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
        lastErrorMessage = "";
    }

    // Stop using the online AI; every answer comes from the offline advisor
    public void disconnectOnline() {
        primaryAdvisor = null;
        lastErrorMessage = "No API key. Use \"Connect AI\" to add one.";
    }

    // True when an online advisor with an API key is set
    public boolean hasOnlineKey() {
        AIAdvisor primary = primaryAdvisor;
        return primary instanceof OnlineAIAdvisor && ((OnlineAIAdvisor) primary).hasKey();
    }

    public String getPurchaseAdvice(PurchaseAnalysis analysis) {
        AIAdvisor primary = primaryAdvisor;
        if (primary != null) {
            try {
                String advice = primary.getPurchaseAdvice(analysis);
                lastAdvisorUsed = primary.getName();
                lastErrorMessage = "";
                return advice;
            } catch (AIServiceException e) {
                lastErrorMessage = e.getMessage();
            }
        }
        return useBackupForPurchase(analysis);
    }

    public String getSpendingAdvice(SpendingSummary summary) {
        AIAdvisor primary = primaryAdvisor;
        if (primary != null) {
            try {
                String advice = primary.getSpendingAdvice(summary);
                lastAdvisorUsed = primary.getName();
                lastErrorMessage = "";
                return advice;
            } catch (AIServiceException e) {
                lastErrorMessage = e.getMessage();
            }
        }
        return useBackupForSpending(summary);
    }

    public String answerQuestion(String question, SpendingSummary summary) {
        AIAdvisor primary = primaryAdvisor;
        if (primary != null) {
            try {
                String answer = primary.answerQuestion(question, summary);
                lastAdvisorUsed = primary.getName();
                lastErrorMessage = "";
                return answer;
            } catch (AIServiceException e) {
                lastErrorMessage = e.getMessage();
            }
        }
        lastAdvisorUsed = backupAdvisor.getName();
        try {
            return backupAdvisor.answerQuestion(question, summary);
        } catch (AIServiceException e) {
            return "Advice is not available right now.";
        }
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