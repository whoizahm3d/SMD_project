package com.example.smd_project.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smd_project.MainActivity;
import com.example.smd_project.R;
import com.example.smd_project.adapters.AllBudgetsAdapter;
import com.example.smd_project.adapters.BudgetAdapter;
import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.databinding.FragmentBudgetBinding;
import com.example.smd_project.models.Budget;
import com.example.smd_project.models.Category;
import com.example.smd_project.utils.DateUtils;
import com.example.smd_project.utils.SessionManager;

import java.text.DateFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class BudgetFragment extends Fragment {

    private FragmentBudgetBinding binding;
    private DatabaseHelper dbHelper;
    private FirebaseSyncHelper syncHelper;
    private SessionManager sessionManager;
    private BudgetAdapter adapter;

    private int selectedMonth;
    private int selectedYear;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentBudgetBinding.inflate(inflater, container, false);

        dbHelper = new DatabaseHelper(requireContext());
        syncHelper = new FirebaseSyncHelper(requireContext());
        sessionManager = new SessionManager(requireContext());

        selectedMonth = DateUtils.getCurrentMonth();
        selectedYear = DateUtils.getCurrentYear();

        setupRecyclerView();

        binding.btnPrevMonth.setOnClickListener(v -> {
            selectedMonth--;
            if (selectedMonth < 1) {
                selectedMonth = 12;
                selectedYear--;
            }
            loadBudgetsData();
        });

        binding.btnNextMonth.setOnClickListener(v -> {
            selectedMonth++;
            if (selectedMonth > 12) {
                selectedMonth = 1;
                selectedYear++;
            }
            loadBudgetsData();
        });

        binding.btnSetNewBudget.setOnClickListener(v -> showAddEditBudgetDialog(null));
        binding.tvSeeAllBudgets.setOnClickListener(v -> showSeeAllBudgetsDialog());

        loadBudgetsData();

        return binding.getRoot();
    }

    private void setupRecyclerView() {
        binding.rvBudgets.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new BudgetAdapter(new ArrayList<>(), dbHelper, new BudgetAdapter.OnBudgetActionListener() {
            @Override
            public void onItemClick(Budget budget) {
                showAddEditBudgetDialog(budget);
            }

            @Override
            public void onItemLongClick(Budget budget) {
                showDeleteBudgetConfirmDialog(budget);
            }
        });
        binding.rvBudgets.setAdapter(adapter);
    }

    private void loadBudgetsData() {
        if (binding == null || sessionManager.getUserId() == null) return;

        String monthName = new DateFormatSymbols(Locale.US).getMonths()[selectedMonth - 1];
        binding.tvCurrentMonthYear.setText(String.format(Locale.US, "%s %d", monthName, selectedYear));

        List<Budget> budgets = dbHelper.getBudgetsForMonth(sessionManager.getUserId(), selectedMonth, selectedYear);
        
        double totalAllocated = 0.0;
        double totalSpentSum = 0.0;

        for (Budget b : budgets) {
            totalAllocated += b.getAmount();
            double catSpent = dbHelper.getCategorySpending(b.getUserId(), b.getCategoryId(), b.getMonth(), b.getYear());
            totalSpentSum += catSpent;
        }

        double remaining = totalAllocated - totalSpentSum;

        binding.tvTotalAllocatedAmount.setText(DateUtils.formatCurrencySpannable(totalAllocated));
        binding.tvTotalSpentSummary.setText(DateUtils.formatCurrency(totalSpentSum));
        binding.tvTotalRemainingSummary.setText(DateUtils.formatCurrency(remaining));
        binding.tvTotalRemainingSummary.setTextColor(ContextCompat.getColor(requireContext(), remaining >= 0 ? R.color.green_income : R.color.red_expense));

        int overallPercent = (totalAllocated > 0) ? (int) ((totalSpentSum / totalAllocated) * 100) : 0;
        int displayPercent = Math.min(overallPercent, 100);
        binding.pbOverallProgress.setProgress(displayPercent);
        binding.tvOverallSpendPercent.setText(String.format(Locale.US, "%d%%", overallPercent));

        binding.tvCategoryCount.setText(String.format(Locale.US, "%d %s", budgets.size(), budgets.size() == 1 ? "Category" : "Categories"));

        adapter.setItems(budgets);
        binding.tvEmptyBudgets.setVisibility(budgets.isEmpty() ? View.VISIBLE : View.GONE);
        binding.rvBudgets.setVisibility(budgets.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void showSeeAllBudgetsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_all_budgets, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        ImageButton btnClose = view.findViewById(R.id.btnCloseAllBudgets);
        TextView tvSubtitle = view.findViewById(R.id.tvAllBudgetsMonthSubtitle);
        RecyclerView rvCategories = view.findViewById(R.id.rvAllBudgetsCategories);

        String monthName = new DateFormatSymbols(Locale.US).getMonths()[selectedMonth - 1];
        tvSubtitle.setText(String.format(Locale.US, "%s %d", monthName, selectedYear));

        rvCategories.setLayoutManager(new LinearLayoutManager(requireContext()));
        List<Category> debitCategories = dbHelper.getCategoriesByType(sessionManager.getUserId(), "DEBIT");

        AllBudgetsAdapter allAdapter = new AllBudgetsAdapter(debitCategories, dbHelper, sessionManager.getUserId(), selectedMonth, selectedYear, (category, existingBudget) -> {
            dialog.dismiss();
            showAddEditBudgetDialog(existingBudget, category);
        });
        rvCategories.setAdapter(allAdapter);

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showAddEditBudgetDialog(Budget existingBudget) {
        showAddEditBudgetDialog(existingBudget, null);
    }

    private void showAddEditBudgetDialog(Budget existingBudget, Category preselectCategory) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_edit_budget, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvTitle = view.findViewById(R.id.tvBudgetDialogTitle);
        Spinner spCategory = view.findViewById(R.id.spBudgetCategory);
        EditText etAmount = view.findViewById(R.id.etBudgetAmount);
        Spinner spMonth = view.findViewById(R.id.spBudgetMonth);
        EditText etYear = view.findViewById(R.id.etBudgetYear);
        Button btnSave = view.findViewById(R.id.btnSaveBudget);
        Button btnCancel = view.findViewById(R.id.btnCancelBudget);

        boolean isEdit = (existingBudget != null);
        tvTitle.setText(isEdit ? "Edit Category Budget" : "Set Monthly Budget");

        List<Category> debitCategories = dbHelper.getCategoriesByType(sessionManager.getUserId(), "DEBIT");
        List<String> catNames = new ArrayList<>();
        for (Category c : debitCategories) {
            catNames.add(c.getName());
        }
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, catNames);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(catAdapter);

        String[] months = new String[]{"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, months);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMonth.setAdapter(monthAdapter);

        if (isEdit) {
            etAmount.setText(String.format(Locale.US, "%.2f", existingBudget.getAmount()));
            spMonth.setSelection(existingBudget.getMonth() - 1);
            etYear.setText(String.valueOf(existingBudget.getYear()));

            for (int i = 0; i < debitCategories.size(); i++) {
                if (debitCategories.get(i).getId().equals(existingBudget.getCategoryId())) {
                    spCategory.setSelection(i);
                    break;
                }
            }
        } else if (preselectCategory != null) {
            spMonth.setSelection(selectedMonth - 1);
            etYear.setText(String.valueOf(selectedYear));
            for (int i = 0; i < debitCategories.size(); i++) {
                if (debitCategories.get(i).getId().equals(preselectCategory.getId())) {
                    spCategory.setSelection(i);
                    break;
                }
            }
        } else {
            spMonth.setSelection(selectedMonth - 1);
            etYear.setText(String.valueOf(selectedYear));
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            if (spCategory.getSelectedItemPosition() < 0 || spCategory.getSelectedItemPosition() >= debitCategories.size()) {
                Toast.makeText(requireContext(), "Select a valid category", Toast.LENGTH_SHORT).show();
                return;
            }

            Category selectedCat = debitCategories.get(spCategory.getSelectedItemPosition());

            String amountStr = etAmount.getText().toString().trim();
            if (amountStr.isEmpty()) {
                etAmount.setError("Amount is required");
                etAmount.requestFocus();
                return;
            }

            double amount;
            try {
                amount = Double.parseDouble(amountStr);
                if (amount <= 0) {
                    etAmount.setError("Amount must be greater than 0");
                    etAmount.requestFocus();
                    return;
                }
            } catch (Exception e) {
                etAmount.setError("Invalid amount");
                etAmount.requestFocus();
                return;
            }

            int targetMonth = spMonth.getSelectedItemPosition() + 1;
            int targetYear;
            try {
                targetYear = Integer.parseInt(etYear.getText().toString().trim());
            } catch (Exception e) {
                etYear.setError("Invalid year");
                etYear.requestFocus();
                return;
            }

            Budget duplicate = dbHelper.getBudget(sessionManager.getUserId(), selectedCat.getId(), targetMonth, targetYear);
            if (!isEdit && duplicate != null) {
                Toast.makeText(requireContext(), "Budget already exists for " + selectedCat.getName() + " in this month. Opening for editing.", Toast.LENGTH_LONG).show();
                dialog.dismiss();
                showAddEditBudgetDialog(duplicate);
                return;
            }

            String budgetId = isEdit ? existingBudget.getId() : UUID.randomUUID().toString();
            Budget saveBudget = new Budget(budgetId, sessionManager.getUserId(), selectedCat.getId(), targetMonth, targetYear, amount);

            dbHelper.insertBudget(saveBudget);
            syncHelper.uploadBudget(saveBudget);

            Toast.makeText(requireContext(), "Budget Saved!", Toast.LENGTH_SHORT).show();
            dialog.dismiss();

            loadBudgetsData();
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).refreshTabs();
            }
        });

        dialog.show();
    }

    private void showDeleteBudgetConfirmDialog(Budget budget) {
        Category c = dbHelper.getCategoryById(budget.getCategoryId());
        String catName = (c != null) ? c.getName() : "this category";

        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Budget")
                .setMessage("Are you sure you want to delete the budget for " + catName + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteBudget(budget.getId());
                    syncHelper.deleteBudget(sessionManager.getUserId(), budget.getId());
                    Toast.makeText(requireContext(), "Budget deleted", Toast.LENGTH_SHORT).show();
                    loadBudgetsData();
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).refreshTabs();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void refreshData() {
        loadBudgetsData();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
