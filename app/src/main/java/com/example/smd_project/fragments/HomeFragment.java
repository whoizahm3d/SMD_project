package com.example.smd_project.fragments;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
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
import androidx.viewpager2.widget.ViewPager2;

import com.example.smd_project.MainActivity;
import com.example.smd_project.NotificationActivity;
import com.example.smd_project.ProfileActivity;
import com.example.smd_project.R;
import com.example.smd_project.adapters.TransactionAdapter;
import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.databinding.FragmentHomeBinding;
import com.example.smd_project.models.Category;
import com.example.smd_project.models.Transaction;
import com.example.smd_project.models.TransactionListItem;
import com.example.smd_project.models.User;
import com.example.smd_project.utils.DateUtils;
import com.example.smd_project.utils.ImageUtils;
import com.example.smd_project.utils.SessionManager;
import com.example.smd_project.utils.TransactionDialogHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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

        binding.flHomeAvatarContainer.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ProfileActivity.class))
        );

        binding.ibHomeNotificationBell.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationActivity.class))
        );

        // Income Card -> Open Credit tab (index 1)
        binding.cardHomeIncome.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ViewPager2 vp = getActivity().findViewById(R.id.viewPager);
                if (vp != null) vp.setCurrentItem(1, true);
            }
        });

        // Expenses Card -> Open Debit tab (index 2)
        binding.cardHomeExpense.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ViewPager2 vp = getActivity().findViewById(R.id.viewPager);
                if (vp != null) vp.setCurrentItem(2, true);
            }
        });

        // "See all" -> Open Debit tab (index 2)
        binding.tvHomeSeeAllTransactions.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ViewPager2 vp = getActivity().findViewById(R.id.viewPager);
                if (vp != null) vp.setCurrentItem(2, true);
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
        User user = dbHelper.getUser(userId);

        binding.tvHomeGreetingTime.setText(DateUtils.getTimeOfDayGreeting());

        String userName = (user != null) ? user.getName() : sessionManager.getUserName();
        if (userName != null && !userName.isEmpty()) {
            binding.tvHomeGreetingName.setText(userName);
        } else {
            binding.tvHomeGreetingName.setText("User");
        }

        String photoBase64 = (user != null && user.getPhoto() != null) ? user.getPhoto() : "";
        if (!photoBase64.trim().isEmpty()) {
            Bitmap bitmap = ImageUtils.base64ToBitmap(photoBase64);
            if (bitmap != null) {
                binding.ivHomeAvatar.setImageBitmap(bitmap);
                binding.tvHomeAvatarInitial.setVisibility(View.GONE);
            } else {
                renderInitialAvatar(userName);
            }
        } else {
            renderInitialAvatar(userName);
        }

        boolean hasUnread = dbHelper.hasUnreadNotifications(userId);
        binding.viewHomeUnreadDot.setVisibility(hasUnread ? View.VISIBLE : View.GONE);

        // 1. Total Balance
        double totalIncomeAllTime = dbHelper.getTotalIncomeAllTime(userId);
        double totalExpenseAllTime = dbHelper.getTotalExpenseAllTime(userId);
        double totalBalance = totalIncomeAllTime - totalExpenseAllTime;

        binding.tvHomeTotalBalance.setText(DateUtils.formatCurrencySpannable(totalBalance));

        int currentMonth = DateUtils.getCurrentMonth();
        int currentYear = DateUtils.getCurrentYear();

        double monthIncome = dbHelper.getMonthlyTotalByType(userId, currentMonth, currentYear, "CREDIT");
        double monthExpense = dbHelper.getMonthlyTotalByType(userId, currentMonth, currentYear, "DEBIT");

        binding.tvHomeMonthIncome.setText(DateUtils.formatCurrencySpannable(monthIncome));
        binding.tvHomeMonthExpense.setText(DateUtils.formatCurrencySpannable(monthExpense));

        // Growth line calculation (Item 3)
        double netMonthChange = monthIncome - monthExpense;
        double startingBalance = totalBalance - netMonthChange;

        if (startingBalance > 0) {
            double percentChange = (netMonthChange / startingBalance) * 100;
            String percentPart = String.format(Locale.US, "%s%.1f%% this month", (percentChange >= 0 ? "+" : ""), percentChange);
            String amountPart = String.format(Locale.US, " (%sRs. %,.0f)", (netMonthChange >= 0 ? "+" : "-"), Math.abs(netMonthChange));
            String fullTrendText = percentPart + amountPart;

            SpannableString trendSpannable = new SpannableString(fullTrendText);
            int color = ContextCompat.getColor(requireContext(), percentChange >= 0 ? R.color.green_income : R.color.red_expense);
            trendSpannable.setSpan(new ForegroundColorSpan(color), 0, percentPart.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            trendSpannable.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.text_secondary)), percentPart.length(), fullTrendText.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

            binding.tvHomeBalanceTrend.setText(trendSpannable);
            binding.ivTrendIcon.setImageResource(percentChange >= 0 ? R.drawable.ic_income_arrow : R.drawable.ic_expense_arrow);
            binding.ivTrendIcon.setColorFilter(color);
        } else {
            String fullTrendText = String.format(Locale.US, "+Rs. %,.0f this month", Math.abs(netMonthChange));
            SpannableString trendSpannable = new SpannableString(fullTrendText);
            int color = ContextCompat.getColor(requireContext(), R.color.green_income);
            trendSpannable.setSpan(new ForegroundColorSpan(color), 0, fullTrendText.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            binding.tvHomeBalanceTrend.setText(trendSpannable);
            binding.ivTrendIcon.setImageResource(R.drawable.ic_income_arrow);
            binding.ivTrendIcon.setColorFilter(color);
        }

        // 3. Monthly Spending Overview
        double monthBudget = dbHelper.getTotalBudgetForMonth(userId, currentMonth, currentYear);
        double monthRemaining = monthBudget - monthExpense;

        binding.tvHomeMonthSpent.setText(DateUtils.formatCurrency(monthExpense));
        binding.tvHomeMonthBudget.setText(DateUtils.formatCurrency(monthBudget));
        binding.tvHomeMonthRemaining.setText(DateUtils.formatCurrency(monthRemaining));
        binding.tvHomeMonthRemaining.setTextColor(ContextCompat.getColor(requireContext(), monthRemaining >= 0 ? R.color.green_income : R.color.red_expense));

        int budgetPercent = (monthBudget > 0) ? (int) ((monthExpense / monthBudget) * 100) : 0;
        int displayPercent = Math.min(budgetPercent, 100);
        binding.pbHomeBudgetProgress.setProgress(displayPercent);
        binding.tvHomeBudgetPercent.setText(String.format(Locale.US, "%d%%", budgetPercent));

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

    private void renderInitialAvatar(String name) {
        binding.ivHomeAvatar.setImageBitmap(null);
        binding.tvHomeAvatarInitial.setVisibility(View.VISIBLE);
        String initial = (name != null && !name.isEmpty()) ? name.substring(0, 1).toUpperCase() : "U";
        binding.tvHomeAvatarInitial.setText(initial);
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
        tvAmount.setText(String.format(Locale.US, "%s%s", isDebit ? "-" : "+", DateUtils.formatCurrency(transaction.getAmount())));
        tvAmount.setTextColor(ContextCompat.getColor(requireContext(), isDebit ? R.color.red_expense : R.color.green_income));

        Category cat = dbHelper.getCategoryById(transaction.getCategoryId());
        String catName = (cat != null) ? cat.getName() : "General";
        tvCategory.setText(String.format(Locale.US, "Category: %s", catName));

        tvAccount.setText(String.format(Locale.US, "Account: %s", transaction.getAccountName()));
        tvDate.setText(String.format(Locale.US, "Date: %s", transaction.getDate()));
        tvDescription.setText(String.format(Locale.US, "Description: %s", (transaction.getDescription() != null ? transaction.getDescription() : "N/A")));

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
