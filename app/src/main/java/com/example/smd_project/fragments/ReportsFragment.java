package com.example.smd_project.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.smd_project.R;
import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.databinding.FragmentReportsBinding;
import com.example.smd_project.models.Budget;
import com.example.smd_project.models.Category;
import com.example.smd_project.utils.DateUtils;
import com.example.smd_project.utils.RoundedBarChartRenderer;
import com.example.smd_project.utils.SessionManager;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.text.DateFormatSymbols;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ReportsFragment extends Fragment {

    private FragmentReportsBinding binding;
    private DatabaseHelper dbHelper;
    private SessionManager sessionManager;

    private int selectedMonth;
    private int selectedYear;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentReportsBinding.inflate(inflater, container, false);

        dbHelper = new DatabaseHelper(requireContext());
        sessionManager = new SessionManager(requireContext());

        selectedMonth = DateUtils.getCurrentMonth();
        selectedYear = DateUtils.getCurrentYear();

        binding.btnReportPrevMonth.setOnClickListener(v -> {
            selectedMonth--;
            if (selectedMonth < 1) {
                selectedMonth = 12;
                selectedYear--;
            }
            loadReportsData();
        });

        binding.btnReportNextMonth.setOnClickListener(v -> {
            selectedMonth++;
            if (selectedMonth > 12) {
                selectedMonth = 1;
                selectedYear++;
            }
            loadReportsData();
        });

        loadReportsData();

        return binding.getRoot();
    }

    private void loadReportsData() {
        if (binding == null || sessionManager.getUserId() == null) return;

        String userId = sessionManager.getUserId();
        String monthName = new DateFormatSymbols(Locale.US).getMonths()[selectedMonth - 1];
        binding.tvReportMonthYear.setText(String.format(Locale.US, "%s %d", monthName, selectedYear));
        binding.tvIncomeVsExpenseMonthLabel.setText(String.format(Locale.US, "%s %d", monthName.substring(0, Math.min(3, monthName.length())), selectedYear));

        double totalIncome = dbHelper.getMonthlyTotalByType(userId, selectedMonth, selectedYear, "CREDIT");
        double totalExpenses = dbHelper.getMonthlyTotalByType(userId, selectedMonth, selectedYear, "DEBIT");
        double netSavings = totalIncome - totalExpenses;

        // Net Savings Card
        binding.tvNetSavingsAmount.setText(DateUtils.formatCurrency(netSavings));
        binding.tvReportTotalIncome.setText("+" + DateUtils.formatCurrency(totalIncome));
        binding.tvReportTotalExpenses.setText("-" + DateUtils.formatCurrency(totalExpenses));

        int savedPercent = (totalIncome > 0) ? (int) Math.round((netSavings / totalIncome) * 100) : 0;
        savedPercent = Math.max(0, savedPercent);
        binding.tvNetSavingsPercentPill.setText(savedPercent + "% saved");

        // 1. Income vs Expenses Bar Chart
        setupIncomeVsExpensesChart(totalIncome, totalExpenses);

        // 2. Expense Distribution Pie Chart
        setupExpenseDistributionChart(userId);

        // 3. Monthly Spending Trends Line Chart
        setupMonthlyTrendsChart(userId);

        // 4. Budget vs Actual Bar Chart
        setupBudgetVsActualChart(userId);
    }

    private void setupIncomeVsExpensesChart(double income, double expenses) {
        BarChart chart = binding.chartIncomeVsExpenses;
        boolean hasData = (income > 0 || expenses > 0);

        if (!hasData) {
            chart.setVisibility(View.GONE);
            binding.tvEmptyIncomeVsExpenses.setVisibility(View.VISIBLE);
            return;
        }

        chart.setVisibility(View.VISIBLE);
        binding.tvEmptyIncomeVsExpenses.setVisibility(View.GONE);

        List<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0f, (float) income));
        entries.add(new BarEntry(1f, (float) expenses));

        BarDataSet dataSet = new BarDataSet(entries, "");
        int greenColor = ContextCompat.getColor(requireContext(), R.color.green_income);
        int salmonColor = ContextCompat.getColor(requireContext(), R.color.red_expense);
        dataSet.setColors(new int[]{greenColor, salmonColor});
        dataSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        dataSet.setValueTextSize(11f);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return "Rs. " + String.format(Locale.US, "%,.0f", value);
            }
        });

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.45f);
        chart.setData(data);

        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setTouchEnabled(false);
        chart.setBackgroundColor(Color.TRANSPARENT);
        chart.setDrawGridBackground(false);
        chart.setDrawValueAboveBar(true);
        chart.setExtraBottomOffset(10f);

        // Custom renderer for rounded top corners (~12dp radius)
        chart.setRenderer(new RoundedBarChartRenderer(chart, chart.getAnimator(), chart.getViewPortHandler(), spToPx(6f)));

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        xAxis.setTextSize(11f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"Income", "Expenses"}));
        xAxis.setAxisLineColor(ContextCompat.getColor(requireContext(), R.color.stroke_color));
        xAxis.setAxisLineWidth(1f);

        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setEnabled(false);
        YAxis rightAxis = chart.getAxisRight();
        rightAxis.setEnabled(false);

        chart.invalidate();
    }

    private void setupExpenseDistributionChart(String userId) {
        PieChart chart = binding.chartExpenseDistribution;
        LinearLayout legendContainer = binding.llPieLegendContainer;
        legendContainer.removeAllViews();

        List<Category> categories = dbHelper.getCategoriesByType(userId, "DEBIT");
        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();

        int[] palette = new int[]{
                ContextCompat.getColor(requireContext(), R.color.green_income),
                ContextCompat.getColor(requireContext(), R.color.progress_green),
                ContextCompat.getColor(requireContext(), R.color.red_expense),
                Color.parseColor("#8A8A8D"),
                Color.parseColor("#A0C8FF"),
                Color.parseColor("#D0BCFF")
        };

        double totalCatExpenses = 0.0;
        Map<String, Double> catSpendingMap = new HashMap<>();

        for (Category c : categories) {
            double spent = dbHelper.getCategorySpending(userId, c.getId(), selectedMonth, selectedYear);
            if (spent > 0) {
                catSpendingMap.put(c.getName(), spent);
                totalCatExpenses += spent;
            }
        }

        if (catSpendingMap.isEmpty()) {
            chart.setVisibility(View.GONE);
            binding.tvEmptyExpenseDistribution.setVisibility(View.VISIBLE);
            return;
        }

        chart.setVisibility(View.VISIBLE);
        binding.tvEmptyExpenseDistribution.setVisibility(View.GONE);

        int colorIdx = 0;
        for (Map.Entry<String, Double> entry : catSpendingMap.entrySet()) {
            entries.add(new PieEntry(entry.getValue().floatValue(), entry.getKey()));
            colors.add(palette[colorIdx % palette.length]);
            colorIdx++;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(colors);
        dataSet.setSliceSpace(3f);
        dataSet.setDrawValues(false);

        PieData data = new PieData(dataSet);
        chart.setData(data);

        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setTouchEnabled(false);
        chart.setBackgroundColor(Color.TRANSPARENT);
        chart.setUsePercentValues(false);
        chart.setDrawEntryLabels(false); // NO LABELS ON THE DONUT SLICES
        chart.setDrawHoleEnabled(true);
        chart.setHoleColor(Color.TRANSPARENT);
        chart.setHoleRadius(78f);
        chart.setTransparentCircleRadius(0f);
        chart.setDrawCenterText(true);

        // Center text: "Total" (small grey) and "Rs. 34k" (bold white)
        String totalStr = String.format(Locale.US, "Total\nRs. %.0fk", totalCatExpenses / 1000.0);
        SpannableString centerSpannable = new SpannableString(totalStr);
        centerSpannable.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.text_secondary)), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        centerSpannable.setSpan(new AbsoluteSizeSpan(12, true), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        centerSpannable.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.text_primary)), 6, totalStr.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        centerSpannable.setSpan(new AbsoluteSizeSpan(16, true), 6, totalStr.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        chart.setCenterText(centerSpannable);
        chart.invalidate();

        // Build Custom Legend List below chart
        final double finalTotal = totalCatExpenses;
        int i = 0;
        for (Map.Entry<String, Double> entry : catSpendingMap.entrySet()) {
            View legendRow = LayoutInflater.from(requireContext()).inflate(R.layout.item_pie_legend, legendContainer, false);
            View colorDot = legendRow.findViewById(R.id.viewLegendColorDot);
            TextView tvName = legendRow.findViewById(R.id.tvLegendCategoryName);
            TextView tvPercentAmt = legendRow.findViewById(R.id.tvLegendPercentAmount);

            colorDot.setBackgroundColor(palette[i % palette.length]);
            tvName.setText(entry.getKey());
            tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));

            int pct = (finalTotal > 0) ? (int) Math.round((entry.getValue() / finalTotal) * 100) : 0;
            tvPercentAmt.setText(String.format(Locale.US, "%d%% · %s", pct, DateUtils.formatCurrency(entry.getValue())));
            tvPercentAmt.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));

            legendContainer.addView(legendRow);
            i++;
        }
    }

    private void setupMonthlyTrendsChart(String userId) {
        LineChart chart = binding.chartMonthlyTrends;

        List<Entry> normalEntries = new ArrayList<>();
        List<Entry> lastEntryList = new ArrayList<>();
        List<String> xLabels = new ArrayList<>();

        Calendar cal = Calendar.getInstance();
        cal.set(selectedYear, selectedMonth - 1, 1);
        cal.add(Calendar.MONTH, -5);

        float maxVal = 0f;
        for (int i = 0; i < 6; i++) {
            int m = cal.get(Calendar.MONTH) + 1;
            int y = cal.get(Calendar.YEAR);
            double mExpense = dbHelper.getMonthlyTotalByType(userId, m, y, "DEBIT");
            float val = (float) mExpense;
            if (val > maxVal) maxVal = val;

            if (i == 5) {
                lastEntryList.add(new Entry(i, val));
            } else {
                normalEntries.add(new Entry(i, val));
            }

            String mName = new DateFormatSymbols(Locale.US).getShortMonths()[m - 1];
            xLabels.add(mName);
            cal.add(Calendar.MONTH, 1);
        }

        LineDataSet normalSet = new LineDataSet(normalEntries, "");
        normalSet.setColor(ContextCompat.getColor(requireContext(), R.color.green_income));
        normalSet.setCircleColor(ContextCompat.getColor(requireContext(), R.color.green_income));
        normalSet.setLineWidth(2f);
        normalSet.setCircleRadius(4f);
        normalSet.setDrawCircleHole(false);
        normalSet.setMode(LineDataSet.Mode.LINEAR);
        normalSet.setDrawValues(false);

        LineDataSet lastSet = new LineDataSet(lastEntryList, "");
        lastSet.setColor(ContextCompat.getColor(requireContext(), R.color.green_income));
        lastSet.setCircleColor(ContextCompat.getColor(requireContext(), R.color.green_income));
        lastSet.setLineWidth(2f);
        lastSet.setCircleRadius(6f);
        lastSet.setDrawCircleHole(false);
        lastSet.setMode(LineDataSet.Mode.LINEAR);
        lastSet.setDrawValues(true);
        lastSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        lastSet.setValueTextSize(11f);
        lastSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.format(Locale.US, "%.1fk", value / 1000.0);
            }
        });

        LineData data = new LineData(normalSet, lastSet);
        chart.setData(data);

        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setTouchEnabled(false);
        chart.setBackgroundColor(Color.TRANSPARENT);
        chart.setExtraBottomOffset(10f);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        xAxis.setTextSize(11f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(xLabels));
        xAxis.setAxisLineColor(ContextCompat.getColor(requireContext(), R.color.stroke_color));

        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.enableGridDashedLine(10f, 10f, 0f);
        leftAxis.setGridColor(ContextCompat.getColor(requireContext(), R.color.stroke_color));
        leftAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        leftAxis.setTextSize(11f);
        leftAxis.setAxisMinimum(0f);
        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.format(Locale.US, "%.0fk", value / 1000.0);
            }
        });
        leftAxis.setDrawAxisLine(false);

        chart.getAxisRight().setEnabled(false);
        chart.invalidate();
    }

    private void setupBudgetVsActualChart(String userId) {
        BarChart chart = binding.chartBudgetVsActual;

        List<Category> categories = dbHelper.getCategoriesByType(userId, "DEBIT");
        List<BarEntry> budgetEntries = new ArrayList<>();
        List<BarEntry> actualEntries = new ArrayList<>();
        List<Integer> actualColors = new ArrayList<>();
        List<String> xLabels = new ArrayList<>();

        int idx = 0;
        int greenColor = ContextCompat.getColor(requireContext(), R.color.green_income);
        int salmonColor = ContextCompat.getColor(requireContext(), R.color.red_expense);
        int budgetColor = Color.parseColor("#3A3A3D");

        for (Category c : categories) {
            if (idx >= 5) break;
            Budget b = dbHelper.getBudget(userId, c.getId(), selectedMonth, selectedYear);
            double budgetAmt = (b != null) ? b.getAmount() : 0.0;
            double actualAmt = dbHelper.getCategorySpending(userId, c.getId(), selectedMonth, selectedYear);

            if (budgetAmt > 0 || actualAmt > 0) {
                budgetEntries.add(new BarEntry(idx, (float) budgetAmt));
                actualEntries.add(new BarEntry(idx, (float) actualAmt));

                if (actualAmt > budgetAmt && budgetAmt > 0) {
                    actualColors.add(salmonColor);
                } else {
                    actualColors.add(greenColor);
                }

                String name = c.getName();
                if (name.length() > 6) name = name.substring(0, 6) + ".";
                xLabels.add(name);
                idx++;
            }
        }

        if (xLabels.isEmpty()) {
            chart.setVisibility(View.GONE);
            binding.tvEmptyBudgetVsActual.setVisibility(View.VISIBLE);
            return;
        }

        chart.setVisibility(View.VISIBLE);
        binding.tvEmptyBudgetVsActual.setVisibility(View.GONE);

        BarDataSet budgetSet = new BarDataSet(budgetEntries, "Budget");
        budgetSet.setColor(budgetColor);
        budgetSet.setDrawValues(false);

        BarDataSet actualSet = new BarDataSet(actualEntries, "Actual");
        actualSet.setColors(actualColors);
        actualSet.setDrawValues(false);

        BarData data = new BarData(budgetSet, actualSet);
        data.setBarWidth(0.35f);
        chart.setData(data);

        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setTouchEnabled(false);
        chart.setBackgroundColor(Color.TRANSPARENT);
        chart.setDrawGridBackground(false);
        chart.setExtraBottomOffset(10f);

        chart.setRenderer(new RoundedBarChartRenderer(chart, chart.getAnimator(), chart.getViewPortHandler(), spToPx(4f)));

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        xAxis.setTextSize(11f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(xLabels));
        xAxis.setAxisLineColor(ContextCompat.getColor(requireContext(), R.color.stroke_color));
        xAxis.setAxisLineWidth(1f);

        chart.getAxisLeft().setEnabled(false);
        chart.getAxisRight().setEnabled(false);
        chart.invalidate();
    }

    public void refreshData() {
        loadReportsData();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private float spToPx(float sp) {
        return sp * getResources().getDisplayMetrics().density;
    }
}
