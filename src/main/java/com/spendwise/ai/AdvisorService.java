package com.spendwise.ai;

import com.spendwise.exception.AIServiceException;
import com.spendwise.purchase.PurchaseAnalysis;

/**
 * Tries the online AI first and switches to the offline advisor if it fails.
 * @author irene
 */
public class AdvisorService {

    private final AIAdvisor primaryAdvisor;   // can be null (offline only)
    private final AIAdvisor backupAdvisor;
    private String lastAdvisorUsed = "";
    private String lastErrorMessage = "";

    // Constructor
    public AdvisorService(AIAdvisor primaryAdvisor, AIAdvisor backupAdvisor) {
        this.primaryAdvisor = primaryAdvisor;
        this.backupAdvisor = backupAdvisor;
    }

    public String getPurchaseAdvice(PurchaseAnalysis analysis) {
        if (primaryAdvisor != null) {
            try {
                String advice = primaryAdvisor.getPurchaseAdvice(analysis);
                lastAdvisorUsed = primaryAdvisor.getName();
                lastErrorMessage = "";
                return advice;
            } catch (AIServiceException e) {
                lastErrorMessage = e.getMessage();
            }
        }
        return useBackupForPurchase(analysis);
    }

    public String getSpendingAdvice(SpendingSummary summary) {
        if (primaryAdvisor != null) {
            try {
                String advice = primaryAdvisor.getSpendingAdvice(summary);
                lastAdvisorUsed = primaryAdvisor.getName();
                lastErrorMessage = "";
                return advice;
            } catch (AIServiceException e) {
                lastErrorMessage = e.getMessage();
            }
        }
        return useBackupForSpending(summary);
    }

    public String answerQuestion(String question, SpendingSummary summary) {
        if (primaryAdvisor != null) {
            try {
                String answer = primaryAdvisor.answerQuestion(question, summary);
                lastAdvisorUsed = primaryAdvisor.getName();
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