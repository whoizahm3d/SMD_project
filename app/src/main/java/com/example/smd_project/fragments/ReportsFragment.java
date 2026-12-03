package com.example.smd_project.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.smd_project.R;
import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.databinding.FragmentReportsBinding;
import com.example.smd_project.models.Budget;
import com.example.smd_project.models.Category;
import com.example.smd_project.models.Transaction;
import com.example.smd_project.utils.DateUtils;
import com.example.smd_project.utils.SessionManager;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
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
import com.github.mikephil.charting.formatter.PercentFormatter;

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
            loadReportData();
        });

        binding.btnReportNextMonth.setOnClickListener(v -> {
            selectedMonth++;
            if (selectedMonth > 12) {
                selectedMonth = 1;
                selectedYear++;
            }
            loadReportData();
        });

        loadReportData();

        return binding.getRoot();
    }

    private void loadReportData() {
        if (binding == null || sessionManager.getUserId() == null) return;

        String userId = sessionManager.getUserId();

        String monthName = new DateFormatSymbols(Locale.US).getMonths()[selectedMonth - 1];
        binding.tvReportMonthYearPicker.setText(String.format(Locale.US, "%s %d", monthName, selectedYear));

        // 1. Calculate Monthly Totals
        double monthIncome = dbHelper.getMonthlyTotalByType(userId, selectedMonth, selectedYear, "CREDIT");
        double monthExpense = dbHelper.getMonthlyTotalByType(userId, selectedMonth, selectedYear, "DEBIT");
        double netSavings = monthIncome - monthExpense;
        double percentSaved = (monthIncome > 0) ? (netSavings / monthIncome) * 100 : 0;

        binding.tvReportTotalIncome.setText(String.format(Locale.US, "+%s", DateUtils.formatCurrency(monthIncome)));
        binding.tvReportTotalExpenses.setText(String.format(Locale.US, "-%s", DateUtils.formatCurrency(monthExpense)));
        binding.tvReportNetSavings.setText(DateUtils.formatCurrency(netSavings));
        binding.tvReportNetSavings.setTextColor(ContextCompat.getColor(requireContext(), netSavings >= 0 ? R.color.green_income : R.color.red_expense));
        binding.tvReportPercentSaved.setText(String.format(Locale.US, "Saved %.1f%% of income", percentSaved));

        List<Transaction> monthTransactions = dbHelper.getTransactions(userId, null, null, null, selectedMonth, selectedYear, null);

        if (monthTransactions.isEmpty() && monthIncome == 0 && monthExpense == 0) {
            binding.llReportEmptyState.setVisibility(View.VISIBLE);
            binding.llReportChartsContainer.setVisibility(View.GONE);
            return;
        } else {
            binding.llReportEmptyState.setVisibility(View.GONE);
            binding.llReportChartsContainer.setVisibility(View.VISIBLE);
        }

        // 2. Setup Chart 1: Income vs Expenses BarChart
        setupIncomeVsExpenseChart(monthIncome, monthExpense);

        // 3. Setup Chart 2: Expense Distribution Donut PieChart
        setupExpenseDistributionChart(userId);

        // 4. Setup Chart 3: Monthly Spending Trends LineChart
        setupSpendingTrendsChart(userId);

        // 5. Setup Chart 4: Budget vs Actual Grouped BarChart
        setupBudgetVsActualChart(userId);
    }

    private void setupIncomeVsExpenseChart(double income, double expense) {
        List<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0f, (float) income));
        entries.add(new BarEntry(1f, (float) expense));

        BarDataSet dataSet = new BarDataSet(entries, "Monthly Overview");
        int greenColor = ContextCompat.getColor(requireContext(), R.color.green_income);
        int redColor = ContextCompat.getColor(requireContext(), R.color.red_expense);
        dataSet.setColors(new int[]{greenColor, redColor});
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(12f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.4f);

        binding.chartIncomeVsExpense.setData(barData);
        binding.chartIncomeVsExpense.getDescription().setEnabled(false);
        binding.chartIncomeVsExpense.getLegend().setTextColor(Color.WHITE);
        binding.chartIncomeVsExpense.getAxisRight().setEnabled(false);

        XAxis xAxis = binding.chartIncomeVsExpense.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"Income", "Expense"}));
        xAxis.setTextColor(Color.WHITE);
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);

        binding.chartIncomeVsExpense.getAxisLeft().setTextColor(Color.WHITE);
        binding.chartIncomeVsExpense.animateY(800);
        binding.chartIncomeVsExpense.invalidate();
    }

    private void setupExpenseDistributionChart(String userId) {
        List<Category> debitCategories = dbHelper.getCategoriesByType(userId, "DEBIT");
        List<PieEntry> entries = new ArrayList<>();

        double totalExpense = 0.0;
        for (Category c : debitCategories) {
            double spent = dbHelper.getCategorySpending(userId, c.getId(), selectedMonth, selectedYear);
            if (spent > 0) {
                entries.add(new PieEntry((float) spent, c.getName()));
                totalExpense += spent;
            }
        }

        if (entries.isEmpty()) {
            binding.chartExpenseDistribution.clear();
            binding.chartExpenseDistribution.setNoDataText("No expenses in this month");
            binding.chartExpenseDistribution.setNoDataTextColor(Color.WHITE);
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        int[] palette = new int[]{
                ContextCompat.getColor(requireContext(), R.color.red_expense),
                ContextCompat.getColor(requireContext(), R.color.accent_blue),
                ContextCompat.getColor(requireContext(), R.color.accent_purple),
                ContextCompat.getColor(requireContext(), R.color.accent_gold),
                ContextCompat.getColor(requireContext(), R.color.green_income)
        };
        dataSet.setColors(palette);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(11f);

        PieData pieData = new PieData(dataSet);
        pieData.setValueFormatter(new PercentFormatter());

        binding.chartExpenseDistribution.setData(pieData);
        binding.chartExpenseDistribution.setDrawHoleEnabled(true);
        binding.chartExpenseDistribution.setHoleColor(Color.TRANSPARENT);
        binding.chartExpenseDistribution.setCenterText(String.format(Locale.US, "Total\n%s", DateUtils.formatCurrency(totalExpense)));
        binding.chartExpenseDistribution.setCenterTextColor(Color.WHITE);
        binding.chartExpenseDistribution.setCenterTextSize(14f);
        binding.chartExpenseDistribution.getDescription().setEnabled(false);

        Legend legend = binding.chartExpenseDistribution.getLegend();
        legend.setTextColor(Color.WHITE);
        legend.setWordWrapEnabled(true);

        binding.chartExpenseDistribution.animateXY(800, 800);
        binding.chartExpenseDistribution.invalidate();
    }

    private void setupSpendingTrendsChart(String userId) {
        Map<String, Double> trendsMap = dbHelper.getMonthlyExpenseTotals(userId);
        List<Entry> entries = new ArrayList<>();
        List<String> monthLabels = new ArrayList<>();

        Calendar cal = Calendar.getInstance();
        int index = 0;
        for (int i = 5; i >= 0; i--) {
            Calendar tempCal = (Calendar) cal.clone();
            tempCal.add(Calendar.MONTH, -i);
            int m = tempCal.get(Calendar.MONTH) + 1;
            int y = tempCal.get(Calendar.YEAR);

            String monthStr = String.format(Locale.US, "%04d-%02d", y, m);
            String monthShort = new DateFormatSymbols(Locale.US).getShortMonths()[m - 1];

            double spent = dbHelper.getMonthlyTotalByType(userId, m, y, "DEBIT");
            entries.add(new Entry(index, (float) spent));
            monthLabels.add(monthShort);
            index++;
        }

        LineDataSet dataSet = new LineDataSet(entries, "6-Month Expenses Trend");
        dataSet.setColor(ContextCompat.getColor(requireContext(), R.color.accent_blue));
        dataSet.setCircleColor(ContextCompat.getColor(requireContext(), R.color.green_income));
        dataSet.setLineWidth(2.5f);
        dataSet.setCircleRadius(4f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        LineData lineData = new LineData(dataSet);
        binding.chartSpendingTrends.setData(lineData);
        binding.chartSpendingTrends.getDescription().setEnabled(false);
        binding.chartSpendingTrends.getLegend().setTextColor(Color.WHITE);
        binding.chartSpendingTrends.getAxisRight().setEnabled(false);

        XAxis xAxis = binding.chartSpendingTrends.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(monthLabels));
        xAxis.setTextColor(Color.WHITE);
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);

        binding.chartSpendingTrends.getAxisLeft().setTextColor(Color.WHITE);
        binding.chartSpendingTrends.animateX(800);
        binding.chartSpendingTrends.invalidate();
    }

    private void setupBudgetVsActualChart(String userId) {
        List<Budget> budgets = dbHelper.getBudgetsForMonth(userId, selectedMonth, selectedYear);

        if (budgets.isEmpty()) {
            binding.chartBudgetVsActual.clear();
            binding.chartBudgetVsActual.setNoDataText("No budgets configured for this month");
            binding.chartBudgetVsActual.setNoDataTextColor(Color.WHITE);
            return;
        }

        List<BarEntry> budgetEntries = new ArrayList<>();
        List<BarEntry> actualEntries = new ArrayList<>();
        List<String> catLabels = new ArrayList<>();

        for (int i = 0; i < budgets.size(); i++) {
            Budget b = budgets.get(i);
            Category cat = dbHelper.getCategoryById(b.getCategoryId());
            String catName = (cat != null) ? cat.getName() : "Cat " + (i + 1);

            double spent = dbHelper.getCategorySpending(userId, b.getCategoryId(), selectedMonth, selectedYear);

            budgetEntries.add(new BarEntry(i, (float) b.getAmount()));
            actualEntries.add(new BarEntry(i, (float) spent));
            catLabels.add(catName);
        }

        BarDataSet setBudget = new BarDataSet(budgetEntries, "Allocated Budget");
        setBudget.setColor(ContextCompat.getColor(requireContext(), R.color.accent_blue));
        setBudget.setValueTextColor(Color.WHITE);

        BarDataSet setActual = new BarDataSet(actualEntries, "Actual Spent");
        setActual.setColor(ContextCompat.getColor(requireContext(), R.color.red_expense));
        setActual.setValueTextColor(Color.WHITE);

        BarData data = new BarData(setBudget, setActual);
        data.setBarWidth(0.35f);

        binding.chartBudgetVsActual.setData(data);
        binding.chartBudgetVsActual.getDescription().setEnabled(false);
        binding.chartBudgetVsActual.getLegend().setTextColor(Color.WHITE);
        binding.chartBudgetVsActual.getAxisRight().setEnabled(false);

        XAxis xAxis = binding.chartBudgetVsActual.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(catLabels));
        xAxis.setTextColor(Color.WHITE);
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);

        binding.chartBudgetVsActual.getAxisLeft().setTextColor(Color.WHITE);
        binding.chartBudgetVsActual.animateY(800);
        binding.chartBudgetVsActual.invalidate();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadReportData();
    }

    public void refreshData() {
        loadReportData();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
