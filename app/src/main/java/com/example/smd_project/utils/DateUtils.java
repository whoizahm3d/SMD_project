package com.example.smd_project.utils;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DateUtils {

    public static String getCurrentDateString() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        return sdf.format(new Date());
    }

    public static int getCurrentMonth() {
        Calendar cal = Calendar.getInstance();
        return cal.get(Calendar.MONTH) + 1; // 1-indexed
    }

    public static int getCurrentYear() {
        Calendar cal = Calendar.getInstance();
        return cal.get(Calendar.YEAR);
    }

    public static String formatDateDisplay(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return "";
        try {
            SimpleDateFormat sdfInput = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date date = sdfInput.parse(dateStr);
            if (date == null) return dateStr;

            Calendar inputCal = Calendar.getInstance();
            inputCal.setTime(date);

            Calendar today = Calendar.getInstance();
            Calendar yesterday = Calendar.getInstance();
            yesterday.add(Calendar.DAY_OF_YEAR, -1);

            if (inputCal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                inputCal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)) {
                return "Today";
            } else if (inputCal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
                       inputCal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)) {
                return "Yesterday";
            } else {
                SimpleDateFormat sdfOutput = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
                return sdfOutput.format(date);
            }
        } catch (Exception e) {
            return dateStr;
        }
    }

    public static int getMonthFromDate(String dateStr) {
        if (dateStr == null || dateStr.length() < 7) return getCurrentMonth();
        try {
            String[] parts = dateStr.split("-");
            return Integer.parseInt(parts[1]);
        } catch (Exception e) {
            return getCurrentMonth();
        }
    }

    public static int getYearFromDate(String dateStr) {
        if (dateStr == null || dateStr.length() < 4) return getCurrentYear();
        try {
            String[] parts = dateStr.split("-");
            return Integer.parseInt(parts[0]);
        } catch (Exception e) {
            return getCurrentYear();
        }
    }

    public static String formatCurrency(double amount) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(Locale.US);
        return formatter.format(amount);
    }
}
