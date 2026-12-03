package com.example.smd_project.utils;

import android.graphics.Color;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;

import java.text.DecimalFormat;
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

    public static String getTimeOfDayGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 5 && hour < 12) {
            return "GOOD MORNING";
        } else if (hour >= 12 && hour < 17) {
            return "GOOD AFTERNOON";
        } else {
            return "GOOD EVENING";
        }
    }

    public static String formatDateRow(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return "";
        try {
            SimpleDateFormat sdfInput = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date date = sdfInput.parse(dateStr);
            if (date == null) return dateStr;
            SimpleDateFormat sdfOutput = new SimpleDateFormat("MMM d", Locale.US);
            return sdfOutput.format(date);
        } catch (Exception e) {
            return dateStr;
        }
    }

    public static String formatDateHeader(String dateStr) {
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

            SimpleDateFormat monthDayFormat = new SimpleDateFormat("MMM d", Locale.US);

            if (inputCal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                inputCal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)) {
                return "Today, " + monthDayFormat.format(date);
            } else if (inputCal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
                       inputCal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)) {
                return "Yesterday, " + monthDayFormat.format(date);
            } else {
                SimpleDateFormat sdfOutput = new SimpleDateFormat("MMM d, yyyy", Locale.US);
                return sdfOutput.format(date);
            }
        } catch (Exception e) {
            return dateStr;
        }
    }

    public static String formatDateDisplay(String dateStr) {
        return formatDateHeader(dateStr);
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
        DecimalFormat formatter = new DecimalFormat("#,##0");
        return "Rs. " + formatter.format(Math.abs(amount));
    }

    public static SpannableString formatCurrencySpannable(double amount) {
        String fullStr = formatCurrency(amount);
        SpannableString spannableString = new SpannableString(fullStr);
        // Scale down "Rs. " prefix to 65% size
        if (fullStr.startsWith("Rs. ")) {
            spannableString.setSpan(new RelativeSizeSpan(0.65f), 0, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return spannableString;
    }
}
