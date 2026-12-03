package com.example.smd_project.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.BudgetViewHolder> {

    public interface OnBudgetActionListener {
        void onItemClick(Budget budget);
        void onItemLongClick(Budget budget);
    }

    private List<Budget> budgetList;
    private final DatabaseHelper dbHelper;
    private final OnBudgetActionListener listener;

    public BudgetAdapter(List<Budget> budgetList, DatabaseHelper dbHelper, OnBudgetActionListener listener) {
        this.budgetList = budgetList;
        this.dbHelper = dbHelper;
        this.listener = listener;
    }

    public void setItems(List<Budget> newItems) {
        this.budgetList = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BudgetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_budget, parent, false);
        return new BudgetViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BudgetViewHolder holder, int position) {
        Budget budget = budgetList.get(position);

        Category category = dbHelper.getCategoryById(budget.getCategoryId());
        String catName = (category != null) ? category.getName() : "General";
        holder.tvCategoryName.setText(catName);

        int iconRes = TransactionAdapter.getCategoryIconRes(category != null ? category.getIcon() : null);
        holder.ivCategoryIcon.setImageResource(iconRes);

        double spent = dbHelper.getCategorySpending(budget.getUserId(), budget.getCategoryId(), budget.getMonth(), budget.getYear());
        double allocated = budget.getAmount();
        double remaining = allocated - spent;

        String breakdown = String.format(Locale.US, "Spent: %s / %s",
                DateUtils.formatCurrency(spent), DateUtils.formatCurrency(allocated));
        holder.tvSpentAllocated.setText(breakdown);

        int percent = (allocated > 0) ? (int) ((spent / allocated) * 100) : 0;
        int displayPercent = Math.min(percent, 100);
        holder.pbProgress.setProgress(displayPercent);
        holder.tvPercent.setText(String.format(Locale.US, "%d%%", percent));

        if (percent > 100) {
            double excess = spent - allocated;
            holder.tvAmountMain.setText(String.format(Locale.US, "+%s", DateUtils.formatCurrency(excess)));
            holder.tvAmountMain.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.red_expense));

            holder.tvRemaining.setText("over limit");
            holder.tvRemaining.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.red_expense));

            holder.tvStatusBadge.setVisibility(View.GONE);
            holder.pbProgress.setProgressDrawable(ContextCompat.getDrawable(holder.itemView.getContext(), R.drawable.bg_button_secondary)); // or salmon progress

        } else if (percent >= 80) {
            holder.tvAmountMain.setText(DateUtils.formatCurrency(remaining));
            holder.tvAmountMain.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary));

            holder.tvRemaining.setText("remaining");
            holder.tvRemaining.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));

            holder.tvStatusBadge.setVisibility(View.VISIBLE);
            holder.tvStatusBadge.setText("Near limit");
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.accent_gold));

            holder.pbProgress.setProgressDrawable(ContextCompat.getDrawable(holder.itemView.getContext(), R.drawable.bg_progress_bar));

        } else {
            holder.tvAmountMain.setText(DateUtils.formatCurrency(remaining));
            holder.tvAmountMain.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary));

            holder.tvRemaining.setText("remaining");
            holder.tvRemaining.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.green_income));

            holder.tvStatusBadge.setVisibility(View.GONE);
            holder.pbProgress.setProgressDrawable(ContextCompat.getDrawable(holder.itemView.getContext(), R.drawable.bg_progress_bar));
        }

        // Hide divider on last item
        if (position == budgetList.size() - 1) {
            holder.viewDivider.setVisibility(View.GONE);
        } else {
            holder.viewDivider.setVisibility(View.VISIBLE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(budget);
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) listener.onItemLongClick(budget);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return budgetList.size();
    }

    static class BudgetViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCategoryIcon;
        TextView tvCategoryName, tvStatusBadge, tvSpentAllocated, tvAmountMain, tvRemaining, tvPercent;
        ProgressBar pbProgress;
        View viewDivider;

        BudgetViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCategoryIcon = itemView.findViewById(R.id.ivBudgetCategoryIcon);
            tvCategoryName = itemView.findViewById(R.id.tvBudgetCategoryName);
            tvStatusBadge = itemView.findViewById(R.id.tvBudgetStatusBadge);
            tvSpentAllocated = itemView.findViewById(R.id.tvBudgetSpentAllocated);
            tvAmountMain = itemView.findViewById(R.id.tvBudgetAmountMain);
            tvRemaining = itemView.findViewById(R.id.tvBudgetRemaining);
            tvPercent = itemView.findViewById(R.id.tvBudgetPercent);
            pbProgress = itemView.findViewById(R.id.pbBudgetRowProgress);
            viewDivider = itemView.findViewById(R.id.viewBudgetDivider);
        }
    }
}
