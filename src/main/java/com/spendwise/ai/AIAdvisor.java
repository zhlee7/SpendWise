package com.spendwise.ai;

import com.spendwise.exception.AIServiceException;
import com.spendwise.purchase.PurchaseAnalysis;

/**
 * Abstract parent class for financial advisors.
 * @author irene
 */
public abstract class AIAdvisor {

    // Name shown in the GUI, e.g. "Online AI" or "Offline Advisor"
    public abstract String getName();

    // Advice on a purchase decision
    public abstract String getPurchaseAdvice(PurchaseAnalysis analysis)
            throws AIServiceException;

    // Advice on spending habits
    public abstract String getSpendingAdvice(SpendingSummary summary)
            throws AIServiceException;

    // Answer any other money question typed in the chat
    public abstract String answerQuestion(String question, SpendingSummary summary)
            throws AIServiceException;
}