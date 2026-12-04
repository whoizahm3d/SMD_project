package com.example.smd_project.utils;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.smd_project.R;
import com.example.smd_project.adapters.TransactionAdapter;
import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.models.Budget;
import com.example.smd_project.models.Category;
import com.example.smd_project.models.Transaction;
import com.example.smd_project.models.User;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class TransactionDialogHelper {

    public static void showAddEditTransactionDialog(
            Context context,
            String type,
            Transaction existingTx,
            DatabaseHelper dbHelper,
            FirebaseSyncHelper syncHelper,
            SessionManager sessionManager,
            Runnable onSaved) {

        Dialog dialog = new Dialog(context, android.R.style.Theme_Material_NoActionBar_Fullscreen);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_add_edit_transaction_full, null);
        dialog.setContentView(view);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(R.color.bg_dark);
        }

        boolean isEdit = (existingTx != null);
        String userId = sessionManager.getUserId();
        User user = (userId != null) ? dbHelper.getUser(userId) : null;
        String profileAccountName = (user != null && user.getAccountName() != null) ? user.getAccountName() : "Main Account";

        // UI Bindings
        ImageButton btnClose = view.findViewById(R.id.btnCloseDialog);
        TextView tvTitle = view.findViewById(R.id.tvFullDialogTitle);
        EditText etAmount = view.findViewById(R.id.etFullAmount);

        // Account Expandable Bindings
        View btnToggleAccount = view.findViewById(R.id.btnToggleAccountExpand);
        LinearLayout llAccountPanel = view.findViewById(R.id.llAccountExpandedPanel);
        ImageView ivAccountChevron = view.findViewById(R.id.ivAccountChevron);
        TextView tvAccountName = view.findViewById(R.id.tvFullAccountName);
        LinearLayout llAccountListContainer = view.findViewById(R.id.llAccountListContainer);

        // Category Expandable Bindings
        View btnToggleCategory = view.findViewById(R.id.btnToggleCategoryExpand);
        LinearLayout llCategoryPanel = view.findViewById(R.id.llCategoryExpandedPanel);
        ImageView ivCatChevron = view.findViewById(R.id.ivCategoryChevron);
        ImageView ivSelectedIcon = view.findViewById(R.id.ivSelectedCategoryIcon);
        TextView tvSelectedCatName = view.findViewById(R.id.tvSelectedCategoryName);
        LinearLayout llCategoryListContainer = view.findViewById(R.id.llCategoryListContainer);
        View btnCreateNewCatInline = view.findViewById(R.id.btnCreateNewCategoryInline);
        TextView tvCreateCatSubtitle = view.findViewById(R.id.tvCreateCatSubtitle);

        View btnPickDate = view.findViewById(R.id.btnPickDate);
        TextView tvDateValue = view.findViewById(R.id.tvFullDateValue);
        EditText etNote = view.findViewById(R.id.etFullNote);

        LinearLayout cardBudgetInfo = view.findViewById(R.id.cardFullBudgetInfo);
        TextView tvBudgetCategoryTitle = view.findViewById(R.id.tvFullBudgetCategoryTitle);
        TextView tvBudgetSpentLimit = view.findViewById(R.id.tvFullBudgetSpentLimit);
        ProgressBar pbBudgetProgress = view.findViewById(R.id.pbFullBudgetProgress);
        TextView tvBudgetUtilized = view.findViewById(R.id.tvFullBudgetUtilized);
        TextView tvBudgetRemaining = view.findViewById(R.id.tvFullBudgetRemaining);

        Button btnCancel = view.findViewById(R.id.btnFullCancel);
        Button btnSave = view.findViewById(R.id.btnFullSave);

        tvTitle.setText(isEdit ? "Edit Transaction" : "New Transaction");

        // Auto-focus amount
        etAmount.requestFocus();
        etAmount.postDelayed(() -> {
            try {
                InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(etAmount, InputMethodManager.SHOW_IMPLICIT);
                }
            } catch (Exception ignored) {}
        }, 200);

        // Account Selection State
        final String[] selectedAccount = {isEdit ? existingTx.getAccountName() : profileAccountName};
        if (selectedAccount[0] == null || selectedAccount[0].isEmpty()) {
            selectedAccount[0] = profileAccountName;
        }
        tvAccountName.setText(selectedAccount[0]);

        List<String> accountOptions = new ArrayList<>();
        accountOptions.add(profileAccountName);
        String[] defaultAccounts = {"Cash", "Bank Account", "Credit Card", "Easypaisa", "JazzCash"};
        for (String acc : defaultAccounts) {
            if (!acc.equals(profileAccountName)) {
                accountOptions.add(acc);
            }
        }

        Runnable refreshAccountList = () -> {
            llAccountListContainer.removeAllViews();
            for (String acc : accountOptions) {
                View rowView = LayoutInflater.from(context).inflate(R.layout.item_account_picker_row, llAccountListContainer, false);
                ImageView ivIcon = rowView.findViewById(R.id.ivAccountPickerIcon);
                TextView tvName = rowView.findViewById(R.id.tvAccountPickerName);
                TextView tvDesc = rowView.findViewById(R.id.tvAccountPickerDesc);
                ImageView ivCheck = rowView.findViewById(R.id.ivAccountPickerCheck);

                ivIcon.setImageResource(R.drawable.ic_credit);
                tvName.setText(acc);
                tvDesc.setText(acc.equals(profileAccountName) ? "Primary profile account" : "Payment method");

                boolean isSelected = acc.equals(selectedAccount[0]);
                if (isSelected) {
                    ivCheck.setVisibility(View.VISIBLE);
                    rowView.setBackgroundResource(R.drawable.bg_button_secondary);
                } else {
                    ivCheck.setVisibility(View.GONE);
                    rowView.setBackgroundResource(R.drawable.bg_card_dark);
                }

                rowView.setOnClickListener(v -> {
                    selectedAccount[0] = acc;
                    tvAccountName.setText(acc);
                    llAccountPanel.setVisibility(View.GONE);
                    ivAccountChevron.animate().rotation(0f).setDuration(200).start();
                });

                llAccountListContainer.addView(rowView);
            }
        };

        refreshAccountList.run();

        btnToggleAccount.setOnClickListener(v -> {
            boolean isExpanded = (llAccountPanel.getVisibility() == View.VISIBLE);
            if (isExpanded) {
                llAccountPanel.setVisibility(View.GONE);
                ivAccountChevron.animate().rotation(0f).setDuration(200).start();
            } else {
                refreshAccountList.run();
                llAccountPanel.setVisibility(View.VISIBLE);
                ivAccountChevron.animate().rotation(90f).setDuration(200).start();
            }
        });

        // Date state
        final Calendar calendar = Calendar.getInstance();
        final String[] selectedDateStr = {isEdit ? existingTx.getDate() : DateUtils.getCurrentDateString()};
        if (isEdit) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                if (existingTx.getDate() != null) {
                    calendar.setTime(sdf.parse(existingTx.getDate()));
                }
            } catch (Exception ignored) {}
        }
        tvDateValue.setText(DateUtils.formatDateDisplay(selectedDateStr[0]));

        // Selected Category state
        final Category[] selectedCategory = {null};
        List<Category> categories = dbHelper.getCategoriesByType(userId, type);

        if (isEdit) {
            selectedCategory[0] = dbHelper.getCategoryById(existingTx.getCategoryId());
            if (selectedCategory[0] != null) {
                ivSelectedIcon.setVisibility(View.VISIBLE);
                ivSelectedIcon.setImageResource(TransactionAdapter.getCategoryIconRes(selectedCategory[0].getIcon()));
                tvSelectedCatName.setText(selectedCategory[0].getName());
            }
        } else if (!categories.isEmpty()) {
            selectedCategory[0] = categories.get(0);
            ivSelectedIcon.setVisibility(View.VISIBLE);
            ivSelectedIcon.setImageResource(TransactionAdapter.getCategoryIconRes(selectedCategory[0].getIcon()));
            tvSelectedCatName.setText(selectedCategory[0].getName());
        }

        if ("CREDIT".equalsIgnoreCase(type)) {
            tvCreateCatSubtitle.setText("Custom icon & name");
        } else {
            tvCreateCatSubtitle.setText("Custom icon, name & limit");
        }

        // Populate Categories List in Panel
        Runnable refreshCategoryList = () -> {
            llCategoryListContainer.removeAllViews();
            List<Category> currentCats = dbHelper.getCategoriesByType(userId, type);
            for (Category cat : currentCats) {
                View rowView = LayoutInflater.from(context).inflate(R.layout.item_category_picker_row, llCategoryListContainer, false);
                ImageView ivRowIcon = rowView.findViewById(R.id.ivPickerCategoryIcon);
                TextView tvRowName = rowView.findViewById(R.id.tvPickerCategoryName);
                TextView tvRowDesc = rowView.findViewById(R.id.tvPickerCategoryDesc);
                ImageView ivCheck = rowView.findViewById(R.id.ivPickerCheckmark);

                ivRowIcon.setImageResource(TransactionAdapter.getCategoryIconRes(cat.getIcon()));
                tvRowName.setText(cat.getName());
                tvRowDesc.setText(cat.getDescription() != null ? cat.getDescription() : "Custom category");

                boolean isSelected = (selectedCategory[0] != null && selectedCategory[0].getId().equals(cat.getId()));
                if (isSelected) {
                    ivCheck.setVisibility(View.VISIBLE);
                    rowView.setBackgroundResource(R.drawable.bg_button_secondary);
                } else {
                    ivCheck.setVisibility(View.GONE);
                    rowView.setBackgroundResource(R.drawable.bg_card_dark);
                }

                rowView.setOnClickListener(v -> {
                    selectedCategory[0] = cat;
                    ivSelectedIcon.setVisibility(View.VISIBLE);
                    ivSelectedIcon.setImageResource(TransactionAdapter.getCategoryIconRes(cat.getIcon()));
                    tvSelectedCatName.setText(cat.getName());
                    llCategoryPanel.setVisibility(View.GONE);
                    ivCatChevron.animate().rotation(0f).setDuration(200).start();

                    if ("DEBIT".equalsIgnoreCase(type)) {
                        updateBudgetCard(context, userId, selectedCategory[0], etAmount, cardBudgetInfo, tvBudgetCategoryTitle, tvBudgetSpentLimit, pbBudgetProgress, tvBudgetUtilized, tvBudgetRemaining, dbHelper);
                    }
                });

                llCategoryListContainer.addView(rowView);
            }
        };

        refreshCategoryList.run();

        btnToggleCategory.setOnClickListener(v -> {
            boolean isExpanded = (llCategoryPanel.getVisibility() == View.VISIBLE);
            if (isExpanded) {
                llCategoryPanel.setVisibility(View.GONE);
                ivCatChevron.animate().rotation(0f).setDuration(200).start();
            } else {
                refreshCategoryList.run();
                llCategoryPanel.setVisibility(View.VISIBLE);
                ivCatChevron.animate().rotation(90f).setDuration(200).start();
            }
        });

        btnCreateNewCatInline.setOnClickListener(v -> {
            showCreateCategoryDialog(context, type, userId, dbHelper, syncHelper, refreshCategoryList);
        });

        // Amount formatting
        if (isEdit) {
            etAmount.setText(String.format(Locale.US, "%.0f", existingTx.getAmount()));
        }

        etAmount.addTextChangedListener(new TextWatcher() {
            private boolean isFormatting = false;
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (isFormatting) return;
                isFormatting = true;
                try {
                    String originalString = s.toString().replaceAll("[,]", "");
                    if (!originalString.isEmpty()) {
                        double parsed = Double.parseDouble(originalString);
                        DecimalFormat formatter = new DecimalFormat("#,###");
                        String formatted = formatter.format(parsed);
                        etAmount.setText(formatted);
                        etAmount.setSelection(formatted.length());
                    }
                } catch (Exception ignored) {}
                isFormatting = false;

                if ("DEBIT".equalsIgnoreCase(type)) {
                    updateBudgetCard(context, userId, selectedCategory[0], etAmount, cardBudgetInfo, tvBudgetCategoryTitle, tvBudgetSpentLimit, pbBudgetProgress, tvBudgetUtilized, tvBudgetRemaining, dbHelper);
                }
            }
        });

        // Note
        if (isEdit && existingTx.getDescription() != null) {
            etNote.setText(existingTx.getDescription());
        }

        // Date Picker
        btnPickDate.setOnClickListener(v -> {
            DatePickerDialog datePicker = new DatePickerDialog(context, (view1, year, month, dayOfMonth) -> {
                calendar.set(year, month, dayOfMonth);
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                selectedDateStr[0] = sdf.format(calendar.getTime());
                tvDateValue.setText(DateUtils.formatDateDisplay(selectedDateStr[0]));
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
            datePicker.show();
        });

        // Initial budget card update for Debit
        if ("DEBIT".equalsIgnoreCase(type) && selectedCategory[0] != null) {
            updateBudgetCard(context, userId, selectedCategory[0], etAmount, cardBudgetInfo, tvBudgetCategoryTitle, tvBudgetSpentLimit, pbBudgetProgress, tvBudgetUtilized, tvBudgetRemaining, dbHelper);
        } else {
            cardBudgetInfo.setVisibility(View.GONE);
        }

        // Cancel
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnClose.setOnClickListener(v -> dialog.dismiss());

        // Save
        btnSave.setOnClickListener(v -> {
            String amountStr = etAmount.getText().toString().replaceAll("[,]", "").trim();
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

            if (selectedCategory[0] == null) {
                Toast.makeText(context, "Please select a category", Toast.LENGTH_SHORT).show();
                return;
            }

            String note = etNote.getText().toString().trim();

            // Check Budget Exceeded for Debit
            if ("DEBIT".equalsIgnoreCase(type)) {
                int m = DateUtils.getMonthFromDate(selectedDateStr[0]);
                int y = DateUtils.getYearFromDate(selectedDateStr[0]);
                Budget budget = dbHelper.getBudget(userId, selectedCategory[0].getId(), m, y);
                if (budget != null) {
                    double currentSpent = dbHelper.getCategorySpending(userId, selectedCategory[0].getId(), m, y);
                    if (isEdit) {
                        currentSpent -= existingTx.getAmount();
                    }
                    if ((currentSpent + amount) > budget.getAmount()) {
                        showBudgetExceededDialog(context, selectedCategory[0].getName(), budget.getAmount(), currentSpent + amount, () -> {
                            executeSave(dialog, userId, type, amount, selectedAccount[0], selectedCategory[0].getId(), note, selectedDateStr[0], existingTx, dbHelper, syncHelper, onSaved);
                        });
                        return;
                    }
                }
            }

            executeSave(dialog, userId, type, amount, selectedAccount[0], selectedCategory[0].getId(), note, selectedDateStr[0], existingTx, dbHelper, syncHelper, onSaved);
        });

        dialog.show();
    }

    private static void updateBudgetCard(Context context, String userId, Category category, EditText etAmount,
                                         LinearLayout cardBudgetInfo, TextView tvTitle, TextView tvSpentLimit,
                                         ProgressBar pb, TextView tvUtilized, TextView tvRemaining, DatabaseHelper dbHelper) {
        if (category == null) {
            cardBudgetInfo.setVisibility(View.GONE);
            return;
        }

        int m = DateUtils.getCurrentMonth();
        int y = DateUtils.getCurrentYear();
        Budget budget = dbHelper.getBudget(userId, category.getId(), m, y);

        if (budget == null) {
            cardBudgetInfo.setVisibility(View.GONE);
            return;
        }

        cardBudgetInfo.setVisibility(View.VISIBLE);
        tvTitle.setText("Monthly " + category.getName() + " Budget");

        double spentBefore = dbHelper.getCategorySpending(userId, category.getId(), m, y);
        String amtStr = etAmount.getText().toString().replaceAll("[,]", "").trim();
        double typedAmt = amtStr.isEmpty() ? 0.0 : Double.parseDouble(amtStr);
        double totalProjected = spentBefore + typedAmt;
        double allocated = budget.getAmount();
        double remaining = allocated - totalProjected;

        tvSpentLimit.setText(String.format(Locale.US, "%s / %s", DateUtils.formatCurrency(totalProjected), DateUtils.formatCurrency(allocated)));

        int percent = (allocated > 0) ? (int) ((totalProjected / allocated) * 100) : 0;
        int displayPercent = Math.min(percent, 100);
        pb.setProgress(displayPercent);
        tvUtilized.setText(String.format(Locale.US, "%d%% utilized", percent));

        tvRemaining.setText(String.format(Locale.US, "%s remaining", DateUtils.formatCurrency(remaining)));
        if (totalProjected > allocated) {
            pb.setProgressDrawable(ContextCompat.getDrawable(context, R.drawable.bg_button_secondary));
            tvRemaining.setTextColor(ContextCompat.getColor(context, R.color.red_expense));
        } else {
            pb.setProgressDrawable(ContextCompat.getDrawable(context, R.drawable.bg_progress_bar));
            tvRemaining.setTextColor(ContextCompat.getColor(context, R.color.green_income));
        }
    }

    private static void showBudgetExceededDialog(Context context, String categoryName, double budgetLimit, double projectedSpent, Runnable onProceed) {
        new AlertDialog.Builder(context, R.style.DarkAlertDialog)
                .setTitle("Budget Exceeded")
                .setMessage("This transaction will exceed your " + categoryName + " budget of " + DateUtils.formatCurrency(budgetLimit) +
                        ". Projected total is " + DateUtils.formatCurrency(projectedSpent) + ".")
                .setPositiveButton("Proceed Anyway", (d, w) -> onProceed.run())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void executeSave(Dialog dialog, String userId, String type, double amount, String accountName,
                                    String categoryId, String note, String date, Transaction existingTx,
                                    DatabaseHelper dbHelper, FirebaseSyncHelper syncHelper, Runnable onSaved) {
        try {
            Context context = dialog.getContext();
            String txId = (existingTx != null) ? existingTx.getId() : UUID.randomUUID().toString();
            long createdAt = (existingTx != null) ? existingTx.getCreatedAt() : System.currentTimeMillis();

            Transaction transaction = new Transaction(txId, userId, type, amount, accountName, categoryId, note, date, createdAt);
            dbHelper.insertTransaction(transaction);
            syncHelper.uploadTransaction(transaction);

            try {
                NotificationManagerHelper.checkAndGenerateNotifications(context, userId);
            } catch (Exception ignored) {}

            Toast.makeText(context, "Transaction Saved!", Toast.LENGTH_SHORT).show();
            if (dialog.isShowing()) {
                dialog.dismiss();
            }
            if (onSaved != null) {
                onSaved.run();
            }
        } catch (Exception e) {
            Toast.makeText(dialog.getContext(), "Error saving transaction: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static void showCreateCategoryDialog(Context context, String type, String userId, DatabaseHelper dbHelper, FirebaseSyncHelper syncHelper, Runnable onCreated) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context, R.style.DarkAlertDialog);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_add_edit_transaction, null);
        builder.setView(view);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        view.findViewById(R.id.llCategoryBudgetInfo).setVisibility(View.GONE);
        view.findViewById(R.id.spCategory).setVisibility(View.GONE);
        view.findViewById(R.id.tvDate).setVisibility(View.GONE);

        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        EditText etCatName = view.findViewById(R.id.etAmount);
        EditText etIconKey = view.findViewById(R.id.etAccountName);
        EditText etDesc = view.findViewById(R.id.etDescription);

        tvTitle.setText("Create New Category");
        etCatName.setHint("Category Name (e.g. Subscriptions)");
        etCatName.setInputType(InputType.TYPE_CLASS_TEXT);

        etIconKey.setHint("Icon key (ic_food, ic_shopping, etc.)");
        etIconKey.setInputType(InputType.TYPE_CLASS_TEXT);

        etDesc.setHint("Short description");
        etDesc.setInputType(InputType.TYPE_CLASS_TEXT);

        view.findViewById(R.id.btnSaveTransaction).setOnClickListener(v -> {
            String name = etCatName.getText().toString().trim();
            String icon = etIconKey.getText().toString().trim();
            String desc = etDesc.getText().toString().trim();

            if (name.isEmpty()) {
                etCatName.setError("Name required");
                return;
            }
            if (icon.isEmpty()) {
                icon = "ic_shopping";
            }
            if (desc.isEmpty()) {
                desc = "Custom category";
            }

            Category newCat = new Category(UUID.randomUUID().toString(), userId, name, icon, type, desc);
            dbHelper.insertCategory(newCat);
            syncHelper.uploadCategory(newCat);

            Toast.makeText(context, "Category created!", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (onCreated != null) onCreated.run();
        });

        view.findViewById(R.id.btnCancelTransaction).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }
}
