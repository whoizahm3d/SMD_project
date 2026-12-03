package com.example.smd_project.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.smd_project.MainActivity;
import com.example.smd_project.NotificationActivity;
import com.example.smd_project.R;
import com.example.smd_project.adapters.TransactionAdapter;
import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.databinding.FragmentHomeBinding;
import com.example.smd_project.models.Category;
import com.example.smd_project.models.Transaction;
import com.example.smd_project.models.TransactionListItem;
import com.example.smd_project.utils.DateUtils;
import com.example.smd_project.utils.SessionManager;
import com.example.smd_project.utils.TransactionDialogHelper;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private DatabaseHelper dbHelper;
    private FirebaseSyncHelper syncHelper;
    private SessionManager sessionManager;
    private TransactionAdapter recentAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);

        dbHelper = new DatabaseHelper(requireContext());
        syncHelper = new FirebaseSyncHelper(requireContext());
        sessionManager = new SessionManager(requireContext());

        setupRecentRecyclerView();

        binding.ibHomeNotificationBell.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationActivity.class))
        );

        binding.btnHomeQuickAddCredit.setOnClickListener(v -> {
            TransactionDialogHelper.showAddEditTransactionDialog(requireContext(), "CREDIT", null, dbHelper, syncHelper, sessionManager, () -> {
                loadHomeData();
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).refreshTabs();
                }
            });
        });

        binding.btnHomeQuickAddDebit.setOnClickListener(v -> {
            TransactionDialogHelper.showAddEditTransactionDialog(requireContext(), "DEBIT", null, dbHelper, syncHelper, sessionManager, () -> {
                loadHomeData();
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).refreshTabs();
                }
            });
        });

        binding.tvHomeSeeAllTransactions.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                // Switch to Expenses tab (index 1)
                ((MainActivity) getActivity()).refreshTabs();
            }
        });

        loadHomeData();

        return binding.getRoot();
    }

    private void setupRecentRecyclerView() {
        binding.rvHomeRecentTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        recentAdapter = new TransactionAdapter(new ArrayList<>(), dbHelper, new TransactionAdapter.OnTransactionActionListener() {
            @Override
            public void onItemClick(Transaction transaction) {
                showTransactionDetailsDialog(transaction);
            }

            @Override
            public void onItemLongClick(Transaction transaction) {
                showTransactionDetailsDialog(transaction);
            }
        });
        binding.rvHomeRecentTransactions.setAdapter(recentAdapter);
    }

    private void loadHomeData() {
        if (binding == null || sessionManager.getUserId() == null) return;

        String userId = sessionManager.getUserId();
        String userName = sessionManager.getUserName();
        if (userName != null && !userName.isEmpty()) {
            binding.tvHomeGreeting.setText("Hi, " + userName);
        }

        // Unread Notification Indicator
        boolean hasUnread = dbHelper.hasUnreadNotifications(userId);
        binding.viewHomeUnreadDot.setVisibility(hasUnread ? View.VISIBLE : View.GONE);

        // 1. Total Available Balance
        double totalIncomeAllTime = dbHelper.getTotalIncomeAllTime(userId);
        double totalExpenseAllTime = dbHelper.getTotalExpenseAllTime(userId);
        double totalBalance = totalIncomeAllTime - totalExpenseAllTime;

        binding.tvHomeTotalBalance.setText(DateUtils.formatCurrency(totalBalance));
        binding.tvHomeTotalBalance.setTextColor(ContextCompat.getColor(requireContext(), totalBalance >= 0 ? R.color.green_income : R.color.red_expense));

        // 2. This Month Income & Expenses
        int currentMonth = DateUtils.getCurrentMonth();
        int currentYear = DateUtils.getCurrentYear();

        double monthIncome = dbHelper.getMonthlyTotalByType(userId, currentMonth, currentYear, "CREDIT");
        double monthExpense = dbHelper.getMonthlyTotalByType(userId, currentMonth, currentYear, "DEBIT");

        binding.tvHomeMonthIncome.setText("+" + DateUtils.formatCurrency(monthIncome));
        binding.tvHomeMonthExpense.setText("-" + DateUtils.formatCurrency(monthExpense));

        // 3. Monthly Spending vs Budget Overview
        double monthBudget = dbHelper.getTotalBudgetForMonth(userId, currentMonth, currentYear);
        binding.tvHomeMonthSpent.setText("Spent: " + DateUtils.formatCurrency(monthExpense));
        binding.tvHomeMonthBudget.setText("Budget: " + DateUtils.formatCurrency(monthBudget));

        int budgetPercent = (monthBudget > 0) ? (int) ((monthExpense / monthBudget) * 100) : 0;
        int displayPercent = Math.min(budgetPercent, 100);
        binding.pbHomeBudgetProgress.setProgress(displayPercent);
        binding.tvHomeBudgetPercent.setText(budgetPercent + "%");

        // 4. Recent Transactions (Last 5)
        List<Transaction> recentTxList = dbHelper.getRecentTransactions(userId, 5);
        List<TransactionListItem> items = new ArrayList<>();
        for (Transaction t : recentTxList) {
            items.add(new TransactionListItem(t));
        }

        recentAdapter.setItems(items);
        binding.tvHomeEmptyRecent.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        binding.rvHomeRecentTransactions.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void showTransactionDetailsDialog(Transaction transaction) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_transaction_details, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvAmount = view.findViewById(R.id.tvDetailAmount);
        TextView tvCategory = view.findViewById(R.id.tvDetailCategory);
        TextView tvAccount = view.findViewById(R.id.tvDetailAccount);
        TextView tvDate = view.findViewById(R.id.tvDetailDate);
        TextView tvDescription = view.findViewById(R.id.tvDetailDescription);
        Button btnEdit = view.findViewById(R.id.btnDetailEdit);
        Button btnDelete = view.findViewById(R.id.btnDetailDelete);

        boolean isDebit = "DEBIT".equalsIgnoreCase(transaction.getType());
        tvAmount.setText((isDebit ? "-" : "+") + DateUtils.formatCurrency(transaction.getAmount()));
        tvAmount.setTextColor(ContextCompat.getColor(requireContext(), isDebit ? R.color.red_expense : R.color.green_income));

        Category cat = dbHelper.getCategoryById(transaction.getCategoryId());
        String catName = (cat != null) ? cat.getName() : "General";
        tvCategory.setText("Category: " + catName);

        tvAccount.setText("Account: " + transaction.getAccountName());
        tvDate.setText("Date: " + transaction.getDate());
        tvDescription.setText("Description: " + (transaction.getDescription() != null ? transaction.getDescription() : "N/A"));

        btnDelete.setOnClickListener(v -> {
            dialog.dismiss();
            new AlertDialog.Builder(requireContext())
                    .setTitle("Delete Transaction")
                    .setMessage("Are you sure you want to delete this transaction?")
                    .setPositiveButton("Delete", (d, which) -> {
                        dbHelper.deleteTransaction(transaction.getId());
                        syncHelper.deleteTransaction(sessionManager.getUserId(), transaction.getId());
                        Toast.makeText(requireContext(), "Deleted successfully", Toast.LENGTH_SHORT).show();
                        loadHomeData();
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).refreshTabs();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        btnEdit.setOnClickListener(v -> {
            dialog.dismiss();
            TransactionDialogHelper.showAddEditTransactionDialog(requireContext(), transaction.getType(), transaction, dbHelper, syncHelper, sessionManager, () -> {
                loadHomeData();
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).refreshTabs();
                }
            });
        });

        dialog.show();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadHomeData();
    }

    public void refreshData() {
        loadHomeData();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
