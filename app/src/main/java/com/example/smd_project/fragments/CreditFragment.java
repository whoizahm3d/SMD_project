package com.example.smd_project.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.smd_project.MainActivity;
import com.example.smd_project.R;
import com.example.smd_project.adapters.TransactionAdapter;
import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.databinding.FragmentCreditBinding;
import com.example.smd_project.models.Category;
import com.example.smd_project.models.Transaction;
import com.example.smd_project.models.TransactionListItem;
import com.example.smd_project.utils.DateUtils;
import com.example.smd_project.utils.SessionManager;
import com.example.smd_project.utils.TransactionDialogHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

public class CreditFragment extends Fragment {

    private FragmentCreditBinding binding;
    private DatabaseHelper dbHelper;
    private FirebaseSyncHelper syncHelper;
    private SessionManager sessionManager;
    private TransactionAdapter adapter;
    private List<Category> creditCategories = new ArrayList<>();
    private boolean isSortHighToLow = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCreditBinding.inflate(inflater, container, false);

        dbHelper = new DatabaseHelper(requireContext());
        syncHelper = new FirebaseSyncHelper(requireContext());
        sessionManager = new SessionManager(requireContext());

        setupRecyclerView();
        setupFilters();

        binding.btnAddIncome.setOnClickListener(v -> showAddIncomeDialog(null));

        binding.btnSortHighToLow.setOnClickListener(v -> {
            isSortHighToLow = !isSortHighToLow;
            binding.btnSortHighToLow.setColorFilter(isSortHighToLow ?
                    ContextCompat.getColor(requireContext(), R.color.green_income) :
                    ContextCompat.getColor(requireContext(), R.color.text_gray));
            loadCreditData();
        });

        binding.etSearchIncome.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadCreditData();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        loadCreditData();

        return binding.getRoot();
    }

    private void setupRecyclerView() {
        binding.rvCreditTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new TransactionAdapter(new ArrayList<>(), dbHelper, new TransactionAdapter.OnTransactionActionListener() {
            @Override
            public void onItemClick(Transaction transaction) {
                showAddIncomeDialog(transaction);
            }

            @Override
            public void onItemLongClick(Transaction transaction) {
                showDeleteConfirmDialog(transaction);
            }
        });
        binding.rvCreditTransactions.setAdapter(adapter);
    }

    private void setupFilters() {
        // Category Filter
        creditCategories = dbHelper.getCategoriesByType(sessionManager.getUserId(), "CREDIT");
        List<String> catNames = new ArrayList<>();
        catNames.add("All Categories");
        for (Category c : creditCategories) {
            catNames.add(c.getName());
        }
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, catNames);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spCategoryFilter.setAdapter(catAdapter);

        binding.spCategoryFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadCreditData();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Month Filter
        String[] months = new String[]{"All Months", "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, months);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spMonthFilter.setAdapter(monthAdapter);
        binding.spMonthFilter.setSelection(DateUtils.getCurrentMonth()); // Default current month

        binding.spMonthFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadCreditData();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void loadCreditData() {
        if (binding == null || sessionManager.getUserId() == null) return;

        int currentMonth = DateUtils.getCurrentMonth();
        int currentYear = DateUtils.getCurrentYear();

        // 1. Header Summary Card Calculation
        double totalIncomeThisMonth = dbHelper.getMonthlyTotalByType(sessionManager.getUserId(), currentMonth, currentYear, "CREDIT");
        double totalExpenseThisMonth = dbHelper.getMonthlyTotalByType(sessionManager.getUserId(), currentMonth, currentYear, "DEBIT");
        double remainingAmount = totalIncomeThisMonth - totalExpenseThisMonth;

        binding.tvTotalIncome.setText("+" + DateUtils.formatCurrency(totalIncomeThisMonth));
        binding.tvCreditMonthlySpent.setText(DateUtils.formatCurrency(totalExpenseThisMonth));
        binding.tvCreditRemainingAmount.setText(DateUtils.formatCurrency(remainingAmount));
        binding.tvCreditRemainingAmount.setTextColor(ContextCompat.getColor(requireContext(), remainingAmount >= 0 ? R.color.green_income : R.color.red_expense));

        int utilizedPercent = (totalIncomeThisMonth > 0) ? (int) ((totalExpenseThisMonth / totalIncomeThisMonth) * 100) : 0;
        int displayPercent = Math.min(utilizedPercent, 100);
        int remainingPercent = Math.max(0, 100 - utilizedPercent);

        binding.pbCreditProgress.setProgress(displayPercent);
        binding.tvCreditUtilized.setText(String.format(Locale.US, "%d%% utilized", utilizedPercent));
        binding.tvCreditRemainingLabel.setText(String.format(Locale.US, "Remaining (%d%% left)", remainingPercent));

        // 2. Filter Parameters
        String searchText = binding.etSearchIncome.getText().toString().trim();

        String selectedCatId = null;
        int catPos = binding.spCategoryFilter.getSelectedItemPosition();
        if (catPos > 0 && catPos - 1 < creditCategories.size()) {
            selectedCatId = creditCategories.get(catPos - 1).getId();
        }

        Integer selectedMonth = null;
        Integer selectedYear = null;
        int monthPos = binding.spMonthFilter.getSelectedItemPosition();
        if (monthPos > 0) {
            selectedMonth = monthPos;
            selectedYear = currentYear;
        }

        // 3. Fetch Transactions from SQLite
        List<Transaction> transactions = dbHelper.getTransactions(sessionManager.getUserId(), "CREDIT", searchText, selectedCatId, selectedMonth, selectedYear, null);

        if (isSortHighToLow) {
            Collections.sort(transactions, (t1, t2) -> Double.compare(t2.getAmount(), t1.getAmount()));
        }

        // 4. Calculate Filtered Total
        double filteredTotal = 0.0;
        for (Transaction t : transactions) {
            filteredTotal += t.getAmount();
        }
        binding.tvFilteredTotalText.setText("Filtered Total: +" + DateUtils.formatCurrency(filteredTotal) + " (" + transactions.size() + " items)");

        // 5. Group by Date for RecyclerView
        List<TransactionListItem> groupedItems = new ArrayList<>();
        Map<String, List<Transaction>> dateMap = new HashMap<>();
        List<String> datesList = new ArrayList<>();

        for (Transaction t : transactions) {
            String date = t.getDate();
            if (!dateMap.containsKey(date)) {
                dateMap.put(date, new ArrayList<>());
                datesList.add(date);
            }
            dateMap.get(date).add(t);
        }

        if (!isSortHighToLow) {
            Collections.sort(datesList, (d1, d2) -> d2.compareTo(d1)); // Date DESC
        }

        for (String date : datesList) {
            List<Transaction> dayTxList = dateMap.get(date);
            double dailyTotal = 0.0;
            for (Transaction t : dayTxList) {
                dailyTotal += t.getAmount();
            }
            groupedItems.add(new TransactionListItem(date, dailyTotal)); // Positive for credit display
            for (Transaction t : dayTxList) {
                groupedItems.add(new TransactionListItem(t));
            }
        }

        adapter.setItems(groupedItems);
        binding.tvEmptyCredit.setVisibility(groupedItems.isEmpty() ? View.VISIBLE : View.GONE);
        binding.rvCreditTransactions.setVisibility(groupedItems.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void showAddIncomeDialog(Transaction transaction) {
        TransactionDialogHelper.showAddEditTransactionDialog(
                requireContext(), "CREDIT", transaction, dbHelper, syncHelper, sessionManager, () -> {
                    loadCreditData();
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).refreshTabs();
                    }
                });
    }

    private void showDeleteConfirmDialog(Transaction transaction) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Income")
                .setMessage("Are you sure you want to delete this income of " + DateUtils.formatCurrency(transaction.getAmount()) + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteTransaction(transaction.getId());
                    syncHelper.deleteTransaction(sessionManager.getUserId(), transaction.getId());
                    Toast.makeText(requireContext(), "Income deleted", Toast.LENGTH_SHORT).show();
                    loadCreditData();
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).refreshTabs();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void refreshData() {
        loadCreditData();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
