package com.example.smd_project.utils;

import android.app.DatePickerDialog;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.smd_project.R;
import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.models.Budget;
import com.example.smd_project.models.Category;
import com.example.smd_project.models.Notification;
import com.example.smd_project.models.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public class TransactionDialogHelper {

    public static void showAddEditTransactionDialog(
            Context context,
            String type, // "DEBIT" or "CREDIT"
            Transaction existingTransaction,
            DatabaseHelper dbHelper,
            FirebaseSyncHelper syncHelper,
            SessionManager sessionManager,
            Runnable onComplete) {

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_add_edit_transaction, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvDialogTitle = view.findViewById(R.id.tvDialogTitle);
        EditText etAmount = view.findViewById(R.id.etAmount);
        EditText etAccountName = view.findViewById(R.id.etAccountName);
        Spinner spCategory = view.findViewById(R.id.spCategory);
        LinearLayout llCategoryBudgetInfo = view.findViewById(R.id.llCategoryBudgetInfo);
        TextView tvCategoryBudgetSpentRemaining = view.findViewById(R.id.tvCategoryBudgetSpentRemaining);
        ProgressBar pbCategoryBudgetProgress = view.findViewById(R.id.pbCategoryBudgetProgress);
        EditText etDescription = view.findViewById(R.id.etDescription);
        TextView tvDate = view.findViewById(R.id.tvDate);
        Button btnSaveTransaction = view.findViewById(R.id.btnSaveTransaction);
        Button btnCancelTransaction = view.findViewById(R.id.btnCancelTransaction);

        boolean isEdit = (existingTransaction != null);
        boolean isDebit = "DEBIT".equalsIgnoreCase(type);

        String dialogTitle = (isEdit ? "Edit " : "Add ") + (isDebit ? "Expense" : "Income");
        tvDialogTitle.setText(dialogTitle);
        tvDialogTitle.setTextColor(ContextCompat.getColor(context, isDebit ? R.color.red_expense : R.color.green_income));

        String defaultAccount = sessionManager.getUserName() != null ? sessionManager.getUserName() + " Account" : "Cash Account";
        etAccountName.setText(isEdit ? existingTransaction.getAccountName() : defaultAccount);

        if (isEdit) {
            etAmount.setText(String.format(Locale.US, "%.2f", existingTransaction.getAmount()));
            etDescription.setText(existingTransaction.getDescription());
            tvDate.setText(existingTransaction.getDate());
        } else {
            tvDate.setText(DateUtils.getCurrentDateString());
        }

        tvDate.setOnClickListener(v -> {
            String[] dateParts = tvDate.getText().toString().split("-");
            int pickerYear = DateUtils.getCurrentYear();
            int pickerMonth = DateUtils.getCurrentMonth() - 1;
            int pickerDay = 1;
            if (dateParts.length == 3) {
                try {
                    pickerYear = Integer.parseInt(dateParts[0]);
                    pickerMonth = Integer.parseInt(dateParts[1]) - 1;
                    pickerDay = Integer.parseInt(dateParts[2]);
                } catch (Exception ignored) {}
            }
            DatePickerDialog datePicker = new DatePickerDialog(context, (view1, selectedYear, selectedMonth, selectedDay) -> {
                String formattedDate = String.format(Locale.US, "%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay);
                tvDate.setText(formattedDate);
                updateBudgetDisplay(dbHelper, sessionManager.getUserId(), spCategory, tvDate, etAmount, llCategoryBudgetInfo, tvCategoryBudgetSpentRemaining, pbCategoryBudgetProgress, isDebit, existingTransaction);
            }, pickerYear, pickerMonth, pickerDay);
            datePicker.show();
        });

        final List<Category> categoryList = new ArrayList<>();
        Runnable populateCategoriesRunnable = () -> {
            categoryList.clear();
            List<Category> fetched = dbHelper.getCategoriesByType(sessionManager.getUserId(), type);
            categoryList.addAll(fetched);

            List<String> spinnerNames = new ArrayList<>();
            for (Category c : categoryList) {
                spinnerNames.add(c.getName());
            }
            spinnerNames.add("+ Create New Category");

            ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, spinnerNames);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spCategory.setAdapter(adapter);

            if (isEdit && existingTransaction.getCategoryId() != null) {
                for (int i = 0; i < categoryList.size(); i++) {
                    if (Objects.equals(categoryList.get(i).getId(), existingTransaction.getCategoryId())) {
                        spCategory.setSelection(i);
                        break;
                    }
                }
            }
        };

        populateCategoriesRunnable.run();

        spCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view1, int position, long id) {
                if (position == spCategory.getAdapter().getCount() - 1) {
                    showCreateCategoryDialog(context, type, dbHelper, syncHelper, sessionManager, newCategory -> {
                        populateCategoriesRunnable.run();
                        for (int i = 0; i < categoryList.size(); i++) {
                            if (Objects.equals(categoryList.get(i).getId(), newCategory.getId())) {
                                spCategory.setSelection(i);
                                break;
                            }
                        }
                    });
                } else {
                    updateBudgetDisplay(dbHelper, sessionManager.getUserId(), spCategory, tvDate, etAmount, llCategoryBudgetInfo, tvCategoryBudgetSpentRemaining, pbCategoryBudgetProgress, isDebit, existingTransaction);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        etAmount.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateBudgetDisplay(dbHelper, sessionManager.getUserId(), spCategory, tvDate, etAmount, llCategoryBudgetInfo, tvCategoryBudgetSpentRemaining, pbCategoryBudgetProgress, isDebit, existingTransaction);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnCancelTransaction.setOnClickListener(v -> dialog.dismiss());

        btnSaveTransaction.setOnClickListener(v -> {
            String amountStr = etAmount.getText().toString().trim();
            String accountNameStr = etAccountName.getText().toString().trim();
            String descStr = etDescription.getText().toString().trim();
            String dateStr = tvDate.getText().toString().trim();

            if (amountStr.isEmpty()) {
                etAmount.setError("Enter amount");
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

            if (spCategory.getSelectedItemPosition() >= categoryList.size()) {
                Toast.makeText(context, "Please select a valid category", Toast.LENGTH_SHORT).show();
                return;
            }

            Category selectedCategory = categoryList.get(spCategory.getSelectedItemPosition());

            int month = DateUtils.getMonthFromDate(dateStr);
            int year = DateUtils.getYearFromDate(dateStr);

            if (isDebit) {
                Budget categoryBudget = dbHelper.getBudget(sessionManager.getUserId(), selectedCategory.getId(), month, year);
                if (categoryBudget != null && categoryBudget.getAmount() > 0) {
                    double currentSpent = dbHelper.getCategorySpending(sessionManager.getUserId(), selectedCategory.getId(), month, year);
                    if (isEdit && Objects.equals(selectedCategory.getId(), existingTransaction.getCategoryId())) {
                        currentSpent -= existingTransaction.getAmount();
                        if (currentSpent < 0) currentSpent = 0;
                    }
                    double projectedSpent = currentSpent + amount;

                    if (projectedSpent > categoryBudget.getAmount()) {
                        showBudgetExceededDialog(context, selectedCategory, categoryBudget, currentSpent, amount, dbHelper, syncHelper, updatedBudget -> {
                            saveTransactionInternal(context, isEdit, existingTransaction, sessionManager.getUserId(), type, amount, accountNameStr, selectedCategory.getId(), descStr, dateStr, dbHelper, syncHelper);
                            dialog.dismiss();
                            if (onComplete != null) onComplete.run();
                        }, () -> {
                            saveTransactionInternal(context, isEdit, existingTransaction, sessionManager.getUserId(), type, amount, accountNameStr, selectedCategory.getId(), descStr, dateStr, dbHelper, syncHelper);

                            String notifId = UUID.randomUUID().toString();
                            Notification notification = new Notification(notifId, sessionManager.getUserId(), "Budget Exceeded!",
                                    "Your spending in " + selectedCategory.getName() + " exceeded the monthly budget limit.", "BUDGET_WARNING", false, System.currentTimeMillis());
                            dbHelper.insertNotification(notification);
                            syncHelper.uploadNotification(notification);

                            dialog.dismiss();
                            if (onComplete != null) onComplete.run();
                        });
                        return;
                    }
                }
            }

            saveTransactionInternal(context, isEdit, existingTransaction, sessionManager.getUserId(), type, amount, accountNameStr, selectedCategory.getId(), descStr, dateStr, dbHelper, syncHelper);
            dialog.dismiss();
            if (onComplete != null) onComplete.run();
        });

        dialog.show();
    }

    private static void updateBudgetDisplay(
            DatabaseHelper dbHelper, String userId,
            Spinner spCategory, TextView tvDate, EditText etAmount,
            LinearLayout llCategoryBudgetInfo, TextView tvCategoryBudgetSpentRemaining,
            ProgressBar pbCategoryBudgetProgress, boolean isDebit, Transaction existingTransaction) {

        if (!isDebit || spCategory.getSelectedItem() == null) {
            llCategoryBudgetInfo.setVisibility(View.GONE);
            return;
        }

        List<Category> categories = dbHelper.getCategoriesByType(userId, "DEBIT");
        int selectedIndex = spCategory.getSelectedItemPosition();
        if (selectedIndex < 0 || selectedIndex >= categories.size()) {
            llCategoryBudgetInfo.setVisibility(View.GONE);
            return;
        }

        Category category = categories.get(selectedIndex);
        String dateStr = tvDate.getText().toString();
        int month = DateUtils.getMonthFromDate(dateStr);
        int year = DateUtils.getYearFromDate(dateStr);

        Budget budget = dbHelper.getBudget(userId, category.getId(), month, year);
        if (budget == null || budget.getAmount() <= 0) {
            llCategoryBudgetInfo.setVisibility(View.GONE);
            return;
        }

        double currentSpent = dbHelper.getCategorySpending(userId, category.getId(), month, year);
        if (existingTransaction != null && Objects.equals(category.getId(), existingTransaction.getCategoryId())) {
            currentSpent -= existingTransaction.getAmount();
            if (currentSpent < 0) currentSpent = 0;
        }

        double inputAmount = 0.0;
        try {
            inputAmount = Double.parseDouble(etAmount.getText().toString().trim());
        } catch (Exception ignored) {}

        double totalProjected = currentSpent + inputAmount;
        double remaining = budget.getAmount() - totalProjected;

        llCategoryBudgetInfo.setVisibility(View.VISIBLE);
        String infoText = String.format(Locale.US, "Spent: %s / Budget: %s (Rem: %s)",
                DateUtils.formatCurrency(totalProjected),
                DateUtils.formatCurrency(budget.getAmount()),
                DateUtils.formatCurrency(remaining));
        tvCategoryBudgetSpentRemaining.setText(infoText);

        int percent = (int) ((totalProjected / budget.getAmount()) * 100);
        if (percent > 100) percent = 100;
        pbCategoryBudgetProgress.setProgress(percent);
    }

    private static void saveTransactionInternal(
            Context context, boolean isEdit, Transaction existingTransaction, String userId, String type,
            double amount, String accountName, String categoryId, String description,
            String date, DatabaseHelper dbHelper, FirebaseSyncHelper syncHelper) {

        String id = isEdit ? existingTransaction.getId() : UUID.randomUUID().toString();
        long createdAt = isEdit ? existingTransaction.getCreatedAt() : System.currentTimeMillis();

        Transaction transaction = new Transaction(id, userId, type, amount, accountName, categoryId, description, date, createdAt);
        dbHelper.insertTransaction(transaction);
        syncHelper.uploadTransaction(transaction);

        NotificationManagerHelper.checkAndGenerateNotifications(context, userId);
    }

    public static void showCreateCategoryDialog(
            Context context, String type, DatabaseHelper dbHelper, FirebaseSyncHelper syncHelper,
            SessionManager sessionManager, OnCategoryCreatedListener listener) {

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_create_category, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        EditText etCategoryName = view.findViewById(R.id.etCategoryName);
        Spinner spCategoryIcon = view.findViewById(R.id.spCategoryIcon);
        LinearLayout llCategoryBudgetInput = view.findViewById(R.id.llCategoryBudgetInput);
        EditText etCategoryBudgetAmount = view.findViewById(R.id.etCategoryBudgetAmount);
        Button btnSaveCategory = view.findViewById(R.id.btnSaveCategory);
        Button btnCancelCategory = view.findViewById(R.id.btnCancelCategory);

        boolean isDebit = "DEBIT".equalsIgnoreCase(type);
        llCategoryBudgetInput.setVisibility(isDebit ? View.VISIBLE : View.GONE);

        String[] icons = new String[]{"ic_food", "ic_transport", "ic_shopping", "ic_education", "ic_entertainment", "ic_utilities", "ic_salary", "ic_freelance", "ic_gift", "ic_investment"};
        ArrayAdapter<String> iconAdapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, icons);
        iconAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategoryIcon.setAdapter(iconAdapter);

        btnCancelCategory.setOnClickListener(v -> dialog.dismiss());

        btnSaveCategory.setOnClickListener(v -> {
            String catName = etCategoryName.getText().toString().trim();
            if (catName.isEmpty()) {
                etCategoryName.setError("Category name is required");
                etCategoryName.requestFocus();
                return;
            }

            String selectedIcon = spCategoryIcon.getSelectedItem().toString();
            String categoryId = UUID.randomUUID().toString();

            Category newCategory = new Category(categoryId, sessionManager.getUserId(), catName, selectedIcon, type);
            dbHelper.insertCategory(newCategory);
            syncHelper.uploadCategory(newCategory);

            if (isDebit) {
                String budgetStr = etCategoryBudgetAmount.getText().toString().trim();
                if (!budgetStr.isEmpty()) {
                    try {
                        double budgetAmount = Double.parseDouble(budgetStr);
                        if (budgetAmount > 0) {
                            int month = DateUtils.getCurrentMonth();
                            int year = DateUtils.getCurrentYear();
                            String budgetId = UUID.randomUUID().toString();
                            Budget budget = new Budget(budgetId, sessionManager.getUserId(), categoryId, month, year, budgetAmount);
                            dbHelper.insertBudget(budget);
                            syncHelper.uploadBudget(budget);
                        }
                    } catch (Exception ignored) {}
                }
            }

            Toast.makeText(context, "Category Created!", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (listener != null) listener.onCreated(newCategory);
        });

        dialog.show();
    }

    private static void showBudgetExceededDialog(
            Context context, Category category, Budget budget, double currentSpent, double newAmount,
            DatabaseHelper dbHelper, FirebaseSyncHelper syncHelper,
            OnBudgetUpdatedListener onChangeBudget, Runnable onProceed) {

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_budget_exceeded, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvMessage = view.findViewById(R.id.tvBudgetWarningMessage);
        Button btnChangeBudget = view.findViewById(R.id.btnChangeBudget);
        Button btnProceedAnyway = view.findViewById(R.id.btnProceedAnyway);
        Button btnCancel = view.findViewById(R.id.btnCancelBudgetWarning);

        double total = currentSpent + newAmount;
        double excess = total - budget.getAmount();

        String warningText = String.format(Locale.US,
                "Category: %s\nMonthly Budget: %s\nCurrent Spent: %s\nNew Transaction: %s\nTotal Resulting: %s\nExceeds Budget By: %s",
                category.getName(),
                DateUtils.formatCurrency(budget.getAmount()),
                DateUtils.formatCurrency(currentSpent),
                DateUtils.formatCurrency(newAmount),
                DateUtils.formatCurrency(total),
                DateUtils.formatCurrency(excess));

        tvMessage.setText(warningText);

        btnChangeBudget.setOnClickListener(v -> {
            dialog.dismiss();
            showChangeBudgetDialog(context, category, budget, dbHelper, syncHelper, onChangeBudget);
        });

        btnProceedAnyway.setOnClickListener(v -> {
            dialog.dismiss();
            if (onProceed != null) onProceed.run();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private static void showChangeBudgetDialog(
            Context context, Category category, Budget budget, DatabaseHelper dbHelper, FirebaseSyncHelper syncHelper,
            OnBudgetUpdatedListener listener) {

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_change_budget, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvTitle = view.findViewById(R.id.tvChangeBudgetTitle);
        EditText etNewBudgetAmount = view.findViewById(R.id.etNewBudgetAmount);
        Button btnSaveNewBudget = view.findViewById(R.id.btnSaveNewBudget);
        Button btnCancelNewBudget = view.findViewById(R.id.btnCancelNewBudget);

        String titleText = "Update Budget for " + category.getName();
        tvTitle.setText(titleText);
        etNewBudgetAmount.setText(String.format(Locale.US, "%.2f", budget.getAmount()));

        btnCancelNewBudget.setOnClickListener(v -> dialog.dismiss());

        btnSaveNewBudget.setOnClickListener(v -> {
            String newBudgetStr = etNewBudgetAmount.getText().toString().trim();
            if (newBudgetStr.isEmpty()) {
                etNewBudgetAmount.setError("Enter new budget");
                etNewBudgetAmount.requestFocus();
                return;
            }

            try {
                double newAmount = Double.parseDouble(newBudgetStr);
                if (newAmount <= 0) {
                    etNewBudgetAmount.setError("Budget must be greater than 0");
                    etNewBudgetAmount.requestFocus();
                    return;
                }

                budget.setAmount(newAmount);
                dbHelper.insertBudget(budget);
                syncHelper.uploadBudget(budget);

                Toast.makeText(context, "Budget updated!", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                if (listener != null) listener.onUpdated(budget);

            } catch (Exception e) {
                etNewBudgetAmount.setError("Invalid budget amount");
                etNewBudgetAmount.requestFocus();
            }
        });

        dialog.show();
    }

    public interface OnCategoryCreatedListener {
        void onCreated(Category category);
    }

    public interface OnBudgetUpdatedListener {
        void onUpdated(Budget budget);
    }
}
