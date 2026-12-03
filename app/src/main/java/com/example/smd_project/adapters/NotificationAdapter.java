package com.example.smd_project.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smd_project.R;
import com.example.smd_project.models.Notification;
import com.example.smd_project.utils.DateUtils;

import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotifViewHolder> {

    public interface OnNotificationActionListener {
        void onItemClick(Notification notification);
        void onDeleteClick(Notification notification);
    }

    private List<Notification> list;
    private final OnNotificationActionListener listener;

    public NotificationAdapter(List<Notification> list, OnNotificationActionListener listener) {
        this.list = list;
        this.listener = listener;
    }

    public void setItems(List<Notification> newItems) {
        this.list = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NotifViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new NotifViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotifViewHolder holder, int position) {
        Notification notification = list.get(position);
        holder.tvTitle.setText(notification.getTitle());
        holder.tvMessage.setText(notification.getMessage());

        String dateStr = DateUtils.formatDateDisplay(DateUtils.getCurrentDateString());
        holder.tvDate.setText(dateStr);

        holder.viewUnreadDot.setVisibility(notification.isRead() ? View.GONE : View.VISIBLE);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(notification);
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDeleteClick(notification);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class NotifViewHolder extends RecyclerView.ViewHolder {
        View viewUnreadDot;
        TextView tvTitle, tvMessage, tvDate;
        ImageButton btnDelete;

        NotifViewHolder(@NonNull View itemView) {
            super(itemView);
            viewUnreadDot = itemView.findViewById(R.id.viewUnreadStatusDot);
            tvTitle = itemView.findViewById(R.id.tvNotifTitle);
            tvMessage = itemView.findViewById(R.id.tvNotifMessage);
            tvDate = itemView.findViewById(R.id.tvNotifDate);
            btnDelete = itemView.findViewById(R.id.btnDeleteNotif);
        }
    }
}
