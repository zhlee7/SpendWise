package com.spendwise.ai;

/**
 * Checks that ChatQuestion reads typical chat messages correctly (run this file directly).
 * @author irene
 */
public class ChatQuestionTest {

    public static void main(String[] args) {
        String[] messages = {
            "Can I afford a laptop for RM1800?",
            "I want to buy a new phone for RM2,400 or 12 x RM210",
            "Should I get the headphones at rm250.50",
            "Laptop 1800, instalment RM310/month for 6 months",
            "Buy a bike RM900 with 6-month plan of RM160 per month",
            "RM210 x 12 for a camera costing RM2400",
            "How is my spending this month?",
            "Will my money last?",
            "What should I buy first?",
            "Tell me a joke",
            // Edge cases from the code review
            "Can I buy RM-500 headphones?",
            "Can I buy an iPhone 17?",
            "iPhone 17 for RM5999",
            "Laptop RM3600 with 72 x RM50",
            "Phone RM500.999",
            "Pen for 5",
            "Camera RM2400, RM210/month",
            // Second review
            "Can I buy a RTX 4060?",
            "Laptop RM1200 for 6 months",
            "Laptop RM1200 with RM0/month for 6 months",
            "Laptop RM1,2,00",
            "Phone RM500 or RM700",
            "Laptop RM1,200 with RM210/month for 6 months",
            // Price written before the item name
            "Can I afford a RM250 Phone case",
            "Can I buy a RM400 bag?",
            "Should I get an RM89 keyboard for my laptop?"
        };

        for (int i = 0; i < messages.length; i++) {
            ChatQuestion q = ChatQuestion.parse(messages[i]);
            System.out.printf("%-60s -> %-8s item=%-12s price=%.2f months=%d monthly=%.2f%n",
                    messages[i], q.getType(), q.getItemName(), q.getPrice(),
                    q.getInstalmentMonths(), q.getInstalmentPayment());
            if (q.getProblem() != null) {
                System.out.println("      Mr. Wise asks: " + q.getProblem());
            }
        }
    }
}
