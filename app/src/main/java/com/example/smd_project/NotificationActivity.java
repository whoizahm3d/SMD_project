package com.example.smd_project;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.smd_project.adapters.NotificationAdapter;
import com.example.smd_project.database.DatabaseHelper;
import com.example.smd_project.database.FirebaseSyncHelper;
import com.example.smd_project.databinding.ActivityNotificationBinding;
import com.example.smd_project.models.Notification;
import com.example.smd_project.utils.SessionManager;

import java.util.ArrayList;
import java.util.List;

public class NotificationActivity extends AppCompatActivity {

    private ActivityNotificationBinding binding;
    private DatabaseHelper dbHelper;
    private FirebaseSyncHelper syncHelper;
    private SessionManager sessionManager;
    private NotificationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNotificationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = new DatabaseHelper(this);
        syncHelper = new FirebaseSyncHelper(this);
        sessionManager = new SessionManager(this);

        binding.btnBackNotification.setOnClickListener(v -> finish());

        binding.btnMarkAllRead.setOnClickListener(v -> {
            if (sessionManager.getUserId() != null) {
                dbHelper.markAllNotificationsAsRead(sessionManager.getUserId());
                Toast.makeText(this, "All marked as read", Toast.LENGTH_SHORT).show();
                loadNotifications();
            }
        });

        binding.rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter(new ArrayList<>(), new NotificationAdapter.OnNotificationActionListener() {
            @Override
            public void onItemClick(Notification notification) {
                if (!notification.isRead()) {
                    dbHelper.markNotificationAsRead(notification.getId());
                    loadNotifications();
                }
            }

            @Override
            public void onDeleteClick(Notification notification) {
                dbHelper.deleteNotification(notification.getId());
                syncHelper.deleteNotification(sessionManager.getUserId(), notification.getId());
                Toast.makeText(NotificationActivity.this, "Notification deleted", Toast.LENGTH_SHORT).show();
                loadNotifications();
            }
        });
        binding.rvNotifications.setAdapter(adapter);

        loadNotifications();
    }

    private void loadNotifications() {
        if (sessionManager.getUserId() == null) return;
        List<Notification> notifications = dbHelper.getNotifications(sessionManager.getUserId());
        adapter.setItems(notifications);

        binding.tvEmptyNotifications.setVisibility(notifications.isEmpty() ? View.VISIBLE : View.GONE);
        binding.rvNotifications.setVisibility(notifications.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
