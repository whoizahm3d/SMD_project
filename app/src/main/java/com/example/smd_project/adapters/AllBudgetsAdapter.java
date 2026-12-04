package com.example.smd_project.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smd_project.R;
import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.models.Budget;
import com.example.smd_project.models.Category;
import com.example.smd_project.utils.DateUtils;

import java.util.List;
import java.util.Locale;

public class AllBudgetsAdapter extends RecyclerView.Adapter<AllBudgetsAdapter.ViewHolder> {

    public interface OnCategoryBudgetClickListener {
        void onCategoryBudgetClick(Category category, Budget existingBudget);
    }

    private final List<Category> categories;
    private final DatabaseHelper dbHelper;
    private final String userId;
    private final int month;
    private final int year;
    private final OnCategoryBudgetClickListener listener;

    public AllBudgetsAdapter(List<Category> categories, DatabaseHelper dbHelper, String userId, int month, int year, OnCategoryBudgetClickListener listener) {
        this.categories = categories;
        this.dbHelper = dbHelper;
        this.userId = userId;
        this.month = month;
        this.year = year;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_all_budget_category, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Category category = categories.get(position);
        holder.tvName.setText(category.getName());

        int iconRes = TransactionAdapter.getCategoryIconRes(category.getIcon());
        holder.ivIcon.setImageResource(iconRes);

        Budget budget = dbHelper.getBudget(userId, category.getId(), month, year);
        double spent = dbHelper.getCategorySpending(userId, category.getId(), month, year);

        if (budget != null && budget.getAmount() > 0) {
            double allocated = budget.getAmount();
            holder.tvSpentBudget.setText(String.format(Locale.US, "Spent: %s / %s", DateUtils.formatCurrency(spent), DateUtils.formatCurrency(allocated)));
            int percent = (int) ((spent / allocated) * 100);
            holder.pbProgress.setProgress(Math.min(percent, 100));
            holder.pbProgress.setVisibility(View.VISIBLE);
            holder.btnAction.setText("Edit");
        } else {
            holder.tvSpentBudget.setText(String.format(Locale.US, "Spent: %s (No budget set)", DateUtils.formatCurrency(spent)));
            holder.pbProgress.setProgress(0);
            holder.pbProgress.setVisibility(View.GONE);
            holder.btnAction.setText("Set");
        }

        holder.btnAction.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCategoryBudgetClick(category, budget);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCategoryBudgetClick(category, budget);
            }
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvName, tvSpentBudget;
        ProgressBar pbProgress;
        Button btnAction;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.ivAllCatIcon);
            tvName = itemView.findViewById(R.id.tvAllCatName);
            tvSpentBudget = itemView.findViewById(R.id.tvAllCatSpentBudget);
            pbProgress = itemView.findViewById(R.id.pbAllCatProgress);
            btnAction = itemView.findViewById(R.id.btnAllCatAction);
        }
    }
}
