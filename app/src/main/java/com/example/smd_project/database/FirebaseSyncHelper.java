package com.example.smd_project.database;

import android.content.Context;

import androidx.annotation.NonNull;

import com.example.smd_project.models.Budget;
import com.example.smd_project.models.Category;
import com.example.smd_project.models.Notification;
import com.example.smd_project.models.Transaction;
import com.example.smd_project.models.User;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class FirebaseSyncHelper {

    public interface SyncCallback {
        void onSyncComplete(boolean success);
    }

    private final DatabaseReference rootRef;
    private final DatabaseHelper dbHelper;

    public FirebaseSyncHelper(Context context) {
        this.rootRef = FirebaseDatabase.getInstance("https://pennytrack-b00c0-default-rtdb.firebaseio.com").getReference();
        this.dbHelper = new DatabaseHelper(context);
    }

    public void uploadUser(User user) {
        if (user == null || user.getUid() == null) return;
        rootRef.child("users").child(user.getUid()).child("profile").setValue(user);
    }

    public void uploadCategory(Category category) {
        if (category == null || category.getUserId() == null || category.getId() == null) return;
        rootRef.child("categories").child(category.getUserId()).child(category.getId()).setValue(category);
    }

    public void deleteCategory(String userId, String id) {
        if (userId == null || id == null) return;
        rootRef.child("categories").child(userId).child(id).removeValue();
    }

    public void uploadBudget(Budget budget) {
        if (budget == null || budget.getUserId() == null || budget.getId() == null) return;
        rootRef.child("budgets").child(budget.getUserId()).child(budget.getId()).setValue(budget);
    }

    public void deleteBudget(String userId, String id) {
        if (userId == null || id == null) return;
        rootRef.child("budgets").child(userId).child(id).removeValue();
    }

    public void uploadTransaction(Transaction transaction) {
        if (transaction == null || transaction.getUserId() == null || transaction.getId() == null) return;
        rootRef.child("transactions").child(transaction.getUserId()).child(transaction.getId()).setValue(transaction);
    }

    public void deleteTransaction(String userId, String id) {
        if (userId == null || id == null) return;
        rootRef.child("transactions").child(userId).child(id).removeValue();
    }

    public void uploadNotification(Notification notification) {
        if (notification == null || notification.getUserId() == null || notification.getId() == null) return;
        rootRef.child("notifications").child(notification.getUserId()).child(notification.getId()).setValue(notification);
    }

    public void deleteNotification(String userId, String id) {
        if (userId == null || id == null) return;
        rootRef.child("notifications").child(userId).child(id).removeValue();
    }

    public void downloadAllData(String userId, SyncCallback callback) {
        if (userId == null || userId.isEmpty()) {
            if (callback != null) callback.onSyncComplete(false);
            return;
        }

        rootRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                dbHelper.clearUserData(userId);

                // Download Profile
                DataSnapshot userProfileSnap = snapshot.child("users").child(userId).child("profile");
                if (userProfileSnap.exists()) {
                    User u = userProfileSnap.getValue(User.class);
                    if (u != null) {
                        dbHelper.insertUser(u);
                    }
                }

                // Download Categories
                DataSnapshot categoriesSnap = snapshot.child("categories").child(userId);
                for (DataSnapshot child : categoriesSnap.getChildren()) {
                    Category c = child.getValue(Category.class);
                    if (c != null) {
                        dbHelper.insertCategory(c);
                    }
                }

                // Download Budgets
                DataSnapshot budgetsSnap = snapshot.child("budgets").child(userId);
                for (DataSnapshot child : budgetsSnap.getChildren()) {
                    Budget b = child.getValue(Budget.class);
                    if (b != null) {
                        dbHelper.insertBudget(b);
                    }
                }

                // Download Transactions
                DataSnapshot transactionsSnap = snapshot.child("transactions").child(userId);
                for (DataSnapshot child : transactionsSnap.getChildren()) {
                    Transaction t = child.getValue(Transaction.class);
                    if (t != null) {
                        dbHelper.insertTransaction(t);
                    }
                }

                // Download Notifications
                DataSnapshot notificationsSnap = snapshot.child("notifications").child(userId);
                for (DataSnapshot child : notificationsSnap.getChildren()) {
                    Notification n = child.getValue(Notification.class);
                    if (n != null) {
                        dbHelper.insertNotification(n);
                    }
                }

                if (callback != null) {
                    callback.onSyncComplete(true);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (callback != null) {
                    callback.onSyncComplete(false);
                }
            }
        });
    }
}
