package com.example.smd_project.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smd_project.R;
import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.models.Category;
import com.example.smd_project.models.Transaction;
import com.example.smd_project.models.TransactionListItem;
import com.example.smd_project.utils.DateUtils;

import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnTransactionActionListener {
        void onItemClick(Transaction transaction);
        void onItemLongClick(Transaction transaction);
    }

    private List<TransactionListItem> items;
    private final DatabaseHelper dbHelper;
    private final OnTransactionActionListener listener;

    public TransactionAdapter(List<TransactionListItem> items, DatabaseHelper dbHelper, OnTransactionActionListener listener) {
        this.items = items;
        this.dbHelper = dbHelper;
        this.listener = listener;
    }

    public void setItems(List<TransactionListItem> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    public static int getCategoryIconRes(String iconKey) {
        if (iconKey == null) return R.drawable.ic_debit;
        switch (iconKey.toLowerCase()) {
            case "ic_food": return R.drawable.ic_food;
            case "ic_transport": return R.drawable.ic_transport;
            case "ic_shopping": return R.drawable.ic_shopping;
            case "ic_education": return R.drawable.ic_education;
            case "ic_entertainment": return R.drawable.ic_entertainment;
            case "ic_utilities": return R.drawable.ic_utilities;
            case "ic_salary": return R.drawable.ic_salary;
            case "ic_freelance": return R.drawable.ic_freelance;
            case "ic_gift": return R.drawable.ic_gift;
            case "ic_investment": return R.drawable.ic_investment;
            default: return R.drawable.ic_debit;
        }
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).getType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TransactionListItem.TYPE_HEADER) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_date_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction, parent, false);
            return new TransactionViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        TransactionListItem item = items.get(position);
        if (item == null) return;

        if (holder.getItemViewType() == TransactionListItem.TYPE_HEADER) {
            HeaderViewHolder headerHolder = (HeaderViewHolder) holder;
            headerHolder.tvHeaderDate.setText(DateUtils.formatDateHeader(item.getDateHeader()));

            double total = item.getDailyTotal();
            if (total < 0) {
                headerHolder.tvHeaderTotal.setText("-" + DateUtils.formatCurrency(Math.abs(total)));
                headerHolder.tvHeaderTotal.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
            } else {
                headerHolder.tvHeaderTotal.setText("+" + DateUtils.formatCurrency(total));
                headerHolder.tvHeaderTotal.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.green_income));
            }

        } else {
            TransactionViewHolder txHolder = (TransactionViewHolder) holder;
            Transaction transaction = item.getTransaction();
            if (transaction == null) return;

            Category category = dbHelper.getCategoryById(transaction.getCategoryId());
            String catName = (category != null) ? category.getName() : "General";

            // Title = description (fallback category name)
            String title = transaction.getDescription();
            if (title == null || title.trim().isEmpty()) {
                title = catName;
            }
            txHolder.tvCategoryName.setText(title);

            // Subtitle = "Category • Dec 3" or "Category • Today"
            String dateRow = DateUtils.formatDateRow(transaction.getDate());
            String subtitle = catName + " • " + (dateRow.equals("Dec 3") || dateRow.startsWith("Today") ? "Today" : dateRow);
            txHolder.tvDescriptionAccount.setText(subtitle);

            boolean isDebit = "DEBIT".equalsIgnoreCase(transaction.getType());
            int iconRes = getCategoryIconRes(category != null ? category.getIcon() : null);
            txHolder.ivCategoryIcon.setImageResource(iconRes);

            if (isDebit) {
                txHolder.tvAmount.setText("- " + DateUtils.formatCurrency(transaction.getAmount()));
                txHolder.tvAmount.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.red_expense));
                txHolder.ivCategoryIcon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary));
            } else {
                txHolder.tvAmount.setText("+ " + DateUtils.formatCurrency(transaction.getAmount()));
                txHolder.tvAmount.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.green_income));
                txHolder.ivCategoryIcon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary));
            }

            // Hide divider on last item or before a header
            if (txHolder.viewDivider != null) {
                boolean isLastItem = (position == items.size() - 1);
                boolean nextIsHeader = (!isLastItem && items.get(position + 1) != null && items.get(position + 1).getType() == TransactionListItem.TYPE_HEADER);
                if (isLastItem || nextIsHeader) {
                    txHolder.viewDivider.setVisibility(View.GONE);
                } else {
                    txHolder.viewDivider.setVisibility(View.VISIBLE);
                }
            }

            holder.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onItemClick(transaction);
            });

            holder.itemView.setOnLongClickListener(v -> {
                if (listener != null) listener.onItemLongClick(transaction);
                return true;
            });
        }
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView tvHeaderDate, tvHeaderTotal;

        HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHeaderDate = itemView.findViewById(R.id.tvHeaderDate);
            tvHeaderTotal = itemView.findViewById(R.id.tvHeaderTotal);
        }
    }

    static class TransactionViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCategoryIcon;
        TextView tvCategoryName, tvDescriptionAccount, tvAmount;
        View viewDivider;

        TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCategoryIcon = itemView.findViewById(R.id.ivCategoryIcon);
            tvCategoryName = itemView.findViewById(R.id.tvCategoryName);
            tvDescriptionAccount = itemView.findViewById(R.id.tvDescriptionAccount);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            viewDivider = itemView.findViewById(R.id.viewTransactionDivider);
        }
    }
}
