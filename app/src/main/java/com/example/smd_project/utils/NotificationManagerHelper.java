package com.example.smd_project.utils;

import android.content.Context;

import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.models.Budget;
import com.example.smd_project.models.Category;
import com.example.smd_project.models.Notification;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class NotificationManagerHelper {

    private static final long DUP_WINDOW_MS = 24 * 60 * 60 * 1000L; // 24 hours

    public static void checkAndGenerateNotifications(Context context, String userId) {
        if (userId == null || userId.isEmpty()) return;

        DatabaseHelper dbHelper = new DatabaseHelper(context);
        FirebaseSyncHelper syncHelper = new FirebaseSyncHelper(context);

        int currentMonth = DateUtils.getCurrentMonth();
        int currentYear = DateUtils.getCurrentYear();

        int prevMonth = currentMonth - 1;
        int prevYear = currentYear;
        if (prevMonth < 1) {
            prevMonth = 12;
            prevYear--;
        }

        // 1. Check Category Budgets & Spending
        List<Budget> budgets = dbHelper.getBudgetsForMonth(userId, currentMonth, currentYear);
        if (budgets.isEmpty()) {
            String title = "Budget Reminder";
            String type = "NO_BUDGET_REMINDER";
            if (!dbHelper.notificationExistsRecently(userId, title, type, DUP_WINDOW_MS)) {
                String notifId = UUID.randomUUID().toString();
                Notification n = new Notification(notifId, userId, title, "You haven't configured any budgets for this month. Set budgets to keep expenses on track!", type, false, System.currentTimeMillis());
                dbHelper.insertNotification(n);
                syncHelper.uploadNotification(n);
            }
        } else {
            for (Budget b : budgets) {
                Category cat = dbHelper.getCategoryById(b.getCategoryId());
                String catName = (cat != null) ? cat.getName() : "Category";

                double spent = dbHelper.getCategorySpending(userId, b.getCategoryId(), currentMonth, currentYear);
                double allocated = b.getAmount();

                if (allocated > 0) {
                    double percent = (spent / allocated) * 100;

                    if (percent >= 100) {
                        String title = "Budget Exceeded: " + catName;
                        String type = "BUDGET_EXCEEDED";
                        if (!dbHelper.notificationExistsRecently(userId, title, type, DUP_WINDOW_MS)) {
                            String message = String.format(Locale.US, "Your spending in %s (%s) has exceeded the monthly budget limit of %s.",
                                    catName, DateUtils.formatCurrency(spent), DateUtils.formatCurrency(allocated));
                            String notifId = UUID.randomUUID().toString();
                            Notification n = new Notification(notifId, userId, title, message, type, false, System.currentTimeMillis());
                            dbHelper.insertNotification(n);
                            syncHelper.uploadNotification(n);
                        }
                    } else if (percent >= 80) {
                        String title = "80% Budget Warning: " + catName;
                        String type = "BUDGET_80_PERCENT";
                        if (!dbHelper.notificationExistsRecently(userId, title, type, DUP_WINDOW_MS)) {
                            String message = String.format(Locale.US, "You have used %.0f%% of your budget for %s (%s / %s).",
                                    percent, catName, DateUtils.formatCurrency(spent), DateUtils.formatCurrency(allocated));
                            String notifId = UUID.randomUUID().toString();
                            Notification n = new Notification(notifId, userId, title, message, type, false, System.currentTimeMillis());
                            dbHelper.insertNotification(n);
                            syncHelper.uploadNotification(n);
                        }
                    }
                }
            }
        }

        // 2. Spending Insight Check (Current Month vs Previous Month for each category)
        List<Category> debitCategories = dbHelper.getCategoriesByType(userId, "DEBIT");
        for (Category c : debitCategories) {
            double currentSpent = dbHelper.getCategorySpending(userId, c.getId(), currentMonth, currentYear);
            double prevSpent = dbHelper.getCategorySpending(userId, c.getId(), prevMonth, prevYear);

            if (prevSpent > 0 && currentSpent >= 1.3 * prevSpent) {
                String title = "Spending Insight: " + c.getName();
                String type = "SPENDING_INSIGHT";
                if (!dbHelper.notificationExistsRecently(userId, title, type, DUP_WINDOW_MS)) {
                    double increasePercent = ((currentSpent - prevSpent) / prevSpent) * 100;
                    String message = String.format(Locale.US, "Your spending in %s is %.0f%% higher this month (%s) compared to last month (%s).",
                            c.getName(), increasePercent, DateUtils.formatCurrency(currentSpent), DateUtils.formatCurrency(prevSpent));
                    String notifId = UUID.randomUUID().toString();
                    Notification n = new Notification(notifId, userId, title, message, type, false, System.currentTimeMillis());
                    dbHelper.insertNotification(n);
                    syncHelper.uploadNotification(n);
                }
            }
        }
    }
}
