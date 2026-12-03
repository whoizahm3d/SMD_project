package com.example.smd_project.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.smd_project.models.Budget;
import com.example.smd_project.models.Category;
import com.example.smd_project.models.Notification;
import com.example.smd_project.models.Transaction;
import com.example.smd_project.models.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "pennytrack.db";
    private static final int DATABASE_VERSION = 3;

    // USERS TABLE
    public static final String TABLE_USERS = "users";
    public static final String COL_USER_UID = "uid";
    public static final String COL_USER_NAME = "name";
    public static final String COL_USER_EMAIL = "email";
    public static final String COL_USER_GENDER = "gender";
    public static final String COL_USER_AGE = "age";
    public static final String COL_USER_ACCOUNT_NAME = "accountName";
    public static final String COL_USER_PHOTO = "photo";

    // CATEGORIES TABLE
    public static final String TABLE_CATEGORIES = "categories";
    public static final String COL_CAT_ID = "id";
    public static final String COL_CAT_USER_ID = "userId";
    public static final String COL_CAT_NAME = "name";
    public static final String COL_CAT_ICON = "icon";
    public static final String COL_CAT_TYPE = "type"; // DEBIT or CREDIT
    public static final String COL_CAT_DESCRIPTION = "description";

    // BUDGETS TABLE
    public static final String TABLE_BUDGETS = "budgets";
    public static final String COL_BUDGET_ID = "id";
    public static final String COL_BUDGET_USER_ID = "userId";
    public static final String COL_BUDGET_CATEGORY_ID = "categoryId";
    public static final String COL_BUDGET_MONTH = "month";
    public static final String COL_BUDGET_YEAR = "year";
    public static final String COL_BUDGET_AMOUNT = "amount";

    // TRANSACTIONS TABLE
    public static final String TABLE_TRANSACTIONS = "transactions";
    public static final String COL_TRANS_ID = "id";
    public static final String COL_TRANS_USER_ID = "userId";
    public static final String COL_TRANS_TYPE = "type"; // DEBIT or CREDIT
    public static final String COL_TRANS_AMOUNT = "amount";
    public static final String COL_TRANS_ACCOUNT_NAME = "accountName";
    public static final String COL_TRANS_CATEGORY_ID = "categoryId";
    public static final String COL_TRANS_DESCRIPTION = "description";
    public static final String COL_TRANS_DATE = "date"; // yyyy-MM-dd
    public static final String COL_TRANS_CREATED_AT = "createdAt";

    // NOTIFICATIONS TABLE
    public static final String TABLE_NOTIFICATIONS = "notifications";
    public static final String COL_NOTIF_ID = "id";
    public static final String COL_NOTIF_USER_ID = "userId";
    public static final String COL_NOTIF_TITLE = "title";
    public static final String COL_NOTIF_MESSAGE = "message";
    public static final String COL_NOTIF_TYPE = "type";
    public static final String COL_NOTIF_IS_READ = "isRead";
    public static final String COL_NOTIF_CREATED_AT = "createdAt";

    // CREATE TABLE STATEMENTS
    private static final String CREATE_TABLE_USERS = "CREATE TABLE " + TABLE_USERS + " ("
            + COL_USER_UID + " TEXT PRIMARY KEY, "
            + COL_USER_NAME + " TEXT NOT NULL, "
            + COL_USER_EMAIL + " TEXT NOT NULL, "
            + COL_USER_GENDER + " TEXT, "
            + COL_USER_AGE + " INTEGER, "
            + COL_USER_ACCOUNT_NAME + " TEXT, "
            + COL_USER_PHOTO + " TEXT)";

    private static final String CREATE_TABLE_CATEGORIES = "CREATE TABLE " + TABLE_CATEGORIES + " ("
            + COL_CAT_ID + " TEXT PRIMARY KEY, "
            + COL_CAT_USER_ID + " TEXT NOT NULL, "
            + COL_CAT_NAME + " TEXT NOT NULL, "
            + COL_CAT_ICON + " TEXT, "
            + COL_CAT_TYPE + " TEXT NOT NULL, "
            + COL_CAT_DESCRIPTION + " TEXT)";

    private static final String CREATE_TABLE_BUDGETS = "CREATE TABLE " + TABLE_BUDGETS + " ("
            + COL_BUDGET_ID + " TEXT PRIMARY KEY, "
            + COL_BUDGET_USER_ID + " TEXT NOT NULL, "
            + COL_BUDGET_CATEGORY_ID + " TEXT NOT NULL, "
            + COL_BUDGET_MONTH + " INTEGER NOT NULL, "
            + COL_BUDGET_YEAR + " INTEGER NOT NULL, "
            + COL_BUDGET_AMOUNT + " REAL NOT NULL)";

    private static final String CREATE_TABLE_TRANSACTIONS = "CREATE TABLE " + TABLE_TRANSACTIONS + " ("
            + COL_TRANS_ID + " TEXT PRIMARY KEY, "
            + COL_TRANS_USER_ID + " TEXT NOT NULL, "
            + COL_TRANS_TYPE + " TEXT NOT NULL, "
            + COL_TRANS_AMOUNT + " REAL NOT NULL, "
            + COL_TRANS_ACCOUNT_NAME + " TEXT, "
            + COL_TRANS_CATEGORY_ID + " TEXT NOT NULL, "
            + COL_TRANS_DESCRIPTION + " TEXT, "
            + COL_TRANS_DATE + " TEXT NOT NULL, "
            + COL_TRANS_CREATED_AT + " INTEGER NOT NULL)";

    private static final String CREATE_TABLE_NOTIFICATIONS = "CREATE TABLE " + TABLE_NOTIFICATIONS + " ("
            + COL_NOTIF_ID + " TEXT PRIMARY KEY, "
            + COL_NOTIF_USER_ID + " TEXT NOT NULL, "
            + COL_NOTIF_TITLE + " TEXT NOT NULL, "
            + COL_NOTIF_MESSAGE + " TEXT NOT NULL, "
            + COL_NOTIF_TYPE + " TEXT, "
            + COL_NOTIF_IS_READ + " INTEGER NOT NULL DEFAULT 0, "
            + COL_NOTIF_CREATED_AT + " INTEGER NOT NULL)";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_USERS);
        db.execSQL(CREATE_TABLE_CATEGORIES);
        db.execSQL(CREATE_TABLE_BUDGETS);
        db.execSQL(CREATE_TABLE_TRANSACTIONS);
        db.execSQL(CREATE_TABLE_NOTIFICATIONS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_USER_PHOTO + " TEXT");
            } catch (Exception ignored) {}
        }
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_CATEGORIES + " ADD COLUMN " + COL_CAT_DESCRIPTION + " TEXT");
            } catch (Exception ignored) {}
        }
    }

    public void clearUserData(String userId) {
        if (userId == null) return;
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_USERS, COL_USER_UID + " = ?", new String[]{userId});
        db.delete(TABLE_CATEGORIES, COL_CAT_USER_ID + " = ?", new String[]{userId});
        db.delete(TABLE_BUDGETS, COL_BUDGET_USER_ID + " = ?", new String[]{userId});
        db.delete(TABLE_TRANSACTIONS, COL_TRANS_USER_ID + " = ?", new String[]{userId});
        db.delete(TABLE_NOTIFICATIONS, COL_NOTIF_USER_ID + " = ?", new String[]{userId});
    }

    // ==========================================
    // USER CRUD
    // ==========================================
    public long insertUser(User user) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_USER_UID, user.getUid());
        values.put(COL_USER_NAME, user.getName());
        values.put(COL_USER_EMAIL, user.getEmail());
        values.put(COL_USER_GENDER, user.getGender());
        values.put(COL_USER_AGE, user.getAge());
        values.put(COL_USER_ACCOUNT_NAME, user.getAccountName());
        values.put(COL_USER_PHOTO, user.getPhoto());
        return db.insertWithOnConflict(TABLE_USERS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public User getUser(String uid) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, null, COL_USER_UID + " = ?", new String[]{uid}, null, null, null);
        try {
            if (cursor.moveToFirst()) {
                return cursorToUser(cursor);
            }
        } finally {
            cursor.close();
        }
        return null;
    }

    private User cursorToUser(Cursor cursor) {
        String uid = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_UID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_NAME));
        String email = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_EMAIL));
        String gender = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_GENDER));
        int age = cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_AGE));
        String accountName = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_ACCOUNT_NAME));
        int photoIndex = cursor.getColumnIndex(COL_USER_PHOTO);
        String photo = photoIndex != -1 ? cursor.getString(photoIndex) : "";
        return new User(uid, name, email, gender, age, accountName, photo);
    }

    // ==========================================
    // CATEGORY CRUD
    // ==========================================
    public long insertCategory(Category category) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CAT_ID, category.getId());
        values.put(COL_CAT_USER_ID, category.getUserId());
        values.put(COL_CAT_NAME, category.getName());
        values.put(COL_CAT_ICON, category.getIcon());
        values.put(COL_CAT_TYPE, category.getType());
        values.put(COL_CAT_DESCRIPTION, category.getDescription());
        return db.insertWithOnConflict(TABLE_CATEGORIES, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Category> getCategoriesByType(String userId, String type) {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_CATEGORIES, null,
                COL_CAT_USER_ID + " = ? AND " + COL_CAT_TYPE + " = ?",
                new String[]{userId, type}, null, null, null);
        try {
            while (cursor.moveToNext()) {
                list.add(cursorToCategory(cursor));
            }
        } finally {
            cursor.close();
        }
        return list;
    }

    public Category getCategoryById(String categoryId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_CATEGORIES, null, COL_CAT_ID + " = ?", new String[]{categoryId}, null, null, null);
        try {
            if (cursor.moveToFirst()) {
                return cursorToCategory(cursor);
            }
        } finally {
            cursor.close();
        }
        return null;
    }

    public int deleteCategory(String id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_CATEGORIES, COL_CAT_ID + " = ?", new String[]{id});
    }

    private Category cursorToCategory(Cursor cursor) {
        String id = cursor.getString(cursor.getColumnIndexOrThrow(COL_CAT_ID));
        String userId = cursor.getString(cursor.getColumnIndexOrThrow(COL_CAT_USER_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(COL_CAT_NAME));
        String icon = cursor.getString(cursor.getColumnIndexOrThrow(COL_CAT_ICON));
        String type = cursor.getString(cursor.getColumnIndexOrThrow(COL_CAT_TYPE));
        int descIdx = cursor.getColumnIndex(COL_CAT_DESCRIPTION);
        String description = descIdx != -1 ? cursor.getString(descIdx) : "Custom category";
        return new Category(id, userId, name, icon, type, description);
    }

    public List<Category> seedDefaultCategories(String userId) {
        List<Category> seeded = new ArrayList<>();
        String[] debitNames = {"Food", "Transport", "Shopping", "Education", "Entertainment", "Utilities"};
        String[] debitIcons = {"ic_food", "ic_transport", "ic_shopping", "ic_education", "ic_entertainment", "ic_utilities"};
        String[] debitDescs = {
                "Food, supermarkets & daily pantry",
                "Uber, metro passes & fuel",
                "Apparel, gadgets & gifts",
                "Books, courses & tuition",
                "Streaming, cinema & pubs",
                "Electricity, water & internet"
        };
        for (int i = 0; i < debitNames.length; i++) {
            Category c = new Category(UUID.randomUUID().toString(), userId, debitNames[i], debitIcons[i], "DEBIT", debitDescs[i]);
            insertCategory(c);
            seeded.add(c);
        }
        String[] creditNames = {"Salary", "Freelance", "Gift", "Investment"};
        String[] creditIcons = {"ic_salary", "ic_freelance", "ic_gift", "ic_investment"};
        String[] creditDescs = {
                "Monthly employment pay",
                "Client projects & side gigs",
                "Presents & bonuses",
                "Dividends, stocks & crypto"
        };
        for (int i = 0; i < creditNames.length; i++) {
            Category c = new Category(UUID.randomUUID().toString(), userId, creditNames[i], creditIcons[i], "CREDIT", creditDescs[i]);
            insertCategory(c);
            seeded.add(c);
        }
        return seeded;
    }

    // ==========================================
    // BUDGET CRUD & HELPERS
    // ==========================================
    public long insertBudget(Budget budget) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_BUDGET_ID, budget.getId());
        values.put(COL_BUDGET_USER_ID, budget.getUserId());
        values.put(COL_BUDGET_CATEGORY_ID, budget.getCategoryId());
        values.put(COL_BUDGET_MONTH, budget.getMonth());
        values.put(COL_BUDGET_YEAR, budget.getYear());
        values.put(COL_BUDGET_AMOUNT, budget.getAmount());
        return db.insertWithOnConflict(TABLE_BUDGETS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public Budget getBudget(String userId, String categoryId, int month, int year) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_BUDGETS, null,
                COL_BUDGET_USER_ID + " = ? AND " + COL_BUDGET_CATEGORY_ID + " = ? AND " + COL_BUDGET_MONTH + " = ? AND " + COL_BUDGET_YEAR + " = ?",
                new String[]{userId, categoryId, String.valueOf(month), String.valueOf(year)}, null, null, null);
        try {
            if (cursor.moveToFirst()) {
                return cursorToBudget(cursor);
            }
        } finally {
            cursor.close();
        }
        return null;
    }

    public List<Budget> getBudgetsForMonth(String userId, int month, int year) {
        List<Budget> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_BUDGETS, null,
                COL_BUDGET_USER_ID + " = ? AND " + COL_BUDGET_MONTH + " = ? AND " + COL_BUDGET_YEAR + " = ?",
                new String[]{userId, String.valueOf(month), String.valueOf(year)}, null, null, null);
        try {
            while (cursor.moveToNext()) {
                list.add(cursorToBudget(cursor));
            }
        } finally {
            cursor.close();
        }
        return list;
    }

    public double getTotalBudgetForMonth(String userId, int month, int year) {
        double total = 0.0;
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT SUM(" + COL_BUDGET_AMOUNT + ") FROM " + TABLE_BUDGETS +
                        " WHERE " + COL_BUDGET_USER_ID + " = ? AND " + COL_BUDGET_MONTH + " = ? AND " + COL_BUDGET_YEAR + " = ?",
                new String[]{userId, String.valueOf(month), String.valueOf(year)});
        try {
            if (cursor.moveToFirst()) {
                total = cursor.getDouble(0);
            }
        } finally {
            cursor.close();
        }
        return total;
    }

    public double getCategorySpending(String userId, String categoryId, int month, int year) {
        double total = 0.0;
        SQLiteDatabase db = getReadableDatabase();
        String startDate = String.format(Locale.US, "%d-%02d-01", year, month);
        int lastDay = 31;
        if (month == 4 || month == 6 || month == 9 || month == 11) lastDay = 30;
        else if (month == 2) lastDay = 28;
        String endDate = String.format(Locale.US, "%d-%02d-%02d", year, month, lastDay);

        Cursor cursor = db.rawQuery("SELECT SUM(" + COL_TRANS_AMOUNT + ") FROM " + TABLE_TRANSACTIONS +
                        " WHERE " + COL_TRANS_USER_ID + " = ? AND " + COL_TRANS_CATEGORY_ID + " = ? AND " +
                        COL_TRANS_TYPE + " = 'DEBIT' AND " + COL_TRANS_DATE + " BETWEEN ? AND ?",
                new String[]{userId, categoryId, startDate, endDate});
        try {
            if (cursor.moveToFirst()) {
                total = cursor.getDouble(0);
            }
        } finally {
            cursor.close();
        }
        return total;
    }

    public int deleteBudget(String id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_BUDGETS, COL_BUDGET_ID + " = ?", new String[]{id});
    }

    private Budget cursorToBudget(Cursor cursor) {
        String id = cursor.getString(cursor.getColumnIndexOrThrow(COL_BUDGET_ID));
        String userId = cursor.getString(cursor.getColumnIndexOrThrow(COL_BUDGET_USER_ID));
        String categoryId = cursor.getString(cursor.getColumnIndexOrThrow(COL_BUDGET_CATEGORY_ID));
        int month = cursor.getInt(cursor.getColumnIndexOrThrow(COL_BUDGET_MONTH));
        int year = cursor.getInt(cursor.getColumnIndexOrThrow(COL_BUDGET_YEAR));
        double amount = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_BUDGET_AMOUNT));
        return new Budget(id, userId, categoryId, month, year, amount);
    }

    // ==========================================
    // TRANSACTION CRUD
    // ==========================================
    public long insertTransaction(Transaction transaction) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TRANS_ID, transaction.getId());
        values.put(COL_TRANS_USER_ID, transaction.getUserId());
        values.put(COL_TRANS_TYPE, transaction.getType());
        values.put(COL_TRANS_AMOUNT, transaction.getAmount());
        values.put(COL_TRANS_ACCOUNT_NAME, transaction.getAccountName());
        values.put(COL_TRANS_CATEGORY_ID, transaction.getCategoryId());
        values.put(COL_TRANS_DESCRIPTION, transaction.getDescription());
        values.put(COL_TRANS_DATE, transaction.getDate());
        values.put(COL_TRANS_CREATED_AT, transaction.getCreatedAt());
        return db.insertWithOnConflict(TABLE_TRANSACTIONS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Transaction> getTransactions(String userId, String type, String searchQuery, String categoryId, Integer month, Integer year, String accountName) {
        List<Transaction> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        StringBuilder query = new StringBuilder("SELECT * FROM " + TABLE_TRANSACTIONS + " WHERE " + COL_TRANS_USER_ID + " = ?");
        List<String> args = new ArrayList<>();
        args.add(userId);

        if (type != null && !type.isEmpty()) {
            query.append(" AND ").append(COL_TRANS_TYPE).append(" = ?");
            args.add(type);
        }

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            query.append(" AND (").append(COL_TRANS_DESCRIPTION).append(" LIKE ? OR ").append(COL_TRANS_ACCOUNT_NAME).append(" LIKE ?) ");
            args.add("%" + searchQuery.trim() + "%");
            args.add("%" + searchQuery.trim() + "%");
        }

        if (categoryId != null && !categoryId.isEmpty()) {
            query.append(" AND ").append(COL_TRANS_CATEGORY_ID).append(" = ?");
            args.add(categoryId);
        }

        if (month != null && year != null) {
            String startDate = String.format(Locale.US, "%d-%02d-01", year, month);
            int lastDay = 31;
            if (month == 4 || month == 6 || month == 9 || month == 11) lastDay = 30;
            else if (month == 2) lastDay = 28;
            String endDate = String.format(Locale.US, "%d-%02d-%02d", year, month, lastDay);

            query.append(" AND ").append(COL_TRANS_DATE).append(" BETWEEN ? AND ?");
            args.add(startDate);
            args.add(endDate);
        }

        if (accountName != null && !accountName.isEmpty() && !accountName.equals("All Accounts")) {
            query.append(" AND ").append(COL_TRANS_ACCOUNT_NAME).append(" = ?");
            args.add(accountName);
        }

        query.append(" ORDER BY ").append(COL_TRANS_DATE).append(" DESC, ").append(COL_TRANS_CREATED_AT).append(" DESC");

        Cursor cursor = db.rawQuery(query.toString(), args.toArray(new String[0]));
        try {
            while (cursor.moveToNext()) {
                list.add(cursorToTransaction(cursor));
            }
        } finally {
            cursor.close();
        }
        return list;
    }

    public List<Transaction> getRecentTransactions(String userId, int limit) {
        List<Transaction> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_TRANSACTIONS, null, COL_TRANS_USER_ID + " = ?", new String[]{userId},
                null, null, COL_TRANS_DATE + " DESC, " + COL_TRANS_CREATED_AT + " DESC", String.valueOf(limit));
        try {
            while (cursor.moveToNext()) {
                list.add(cursorToTransaction(cursor));
            }
        } finally {
            cursor.close();
        }
        return list;
    }

    public double getMonthlyTotalByType(String userId, int month, int year, String type) {
        double total = 0.0;
        SQLiteDatabase db = getReadableDatabase();
        String startDate = String.format(Locale.US, "%d-%02d-01", year, month);
        int lastDay = 31;
        if (month == 4 || month == 6 || month == 9 || month == 11) lastDay = 30;
        else if (month == 2) lastDay = 28;
        String endDate = String.format(Locale.US, "%d-%02d-%02d", year, month, lastDay);

        Cursor cursor = db.rawQuery("SELECT SUM(" + COL_TRANS_AMOUNT + ") FROM " + TABLE_TRANSACTIONS +
                        " WHERE " + COL_TRANS_USER_ID + " = ? AND " + COL_TRANS_TYPE + " = ? AND " + COL_TRANS_DATE + " BETWEEN ? AND ?",
                new String[]{userId, type, startDate, endDate});
        try {
            if (cursor.moveToFirst()) {
                total = cursor.getDouble(0);
            }
        } finally {
            cursor.close();
        }
        return total;
    }

    public double getTotalIncomeAllTime(String userId) {
        double total = 0.0;
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT SUM(" + COL_TRANS_AMOUNT + ") FROM " + TABLE_TRANSACTIONS +
                " WHERE " + COL_TRANS_USER_ID + " = ? AND " + COL_TRANS_TYPE + " = 'CREDIT'", new String[]{userId});
        try {
            if (cursor.moveToFirst()) {
                total = cursor.getDouble(0);
            }
        } finally {
            cursor.close();
        }
        return total;
    }

    public double getTotalExpenseAllTime(String userId) {
        double total = 0.0;
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT SUM(" + COL_TRANS_AMOUNT + ") FROM " + TABLE_TRANSACTIONS +
                " WHERE " + COL_TRANS_USER_ID + " = ? AND " + COL_TRANS_TYPE + " = 'DEBIT'", new String[]{userId});
        try {
            if (cursor.moveToFirst()) {
                total = cursor.getDouble(0);
            }
        } finally {
            cursor.close();
        }
        return total;
    }

    public int deleteTransaction(String id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_TRANSACTIONS, COL_TRANS_ID + " = ?", new String[]{id});
    }

    private Transaction cursorToTransaction(Cursor cursor) {
        String id = cursor.getString(cursor.getColumnIndexOrThrow(COL_TRANS_ID));
        String userId = cursor.getString(cursor.getColumnIndexOrThrow(COL_TRANS_USER_ID));
        String type = cursor.getString(cursor.getColumnIndexOrThrow(COL_TRANS_TYPE));
        double amount = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_TRANS_AMOUNT));
        String accountName = cursor.getString(cursor.getColumnIndexOrThrow(COL_TRANS_ACCOUNT_NAME));
        String categoryId = cursor.getString(cursor.getColumnIndexOrThrow(COL_TRANS_CATEGORY_ID));
        String description = cursor.getString(cursor.getColumnIndexOrThrow(COL_TRANS_DESCRIPTION));
        String date = cursor.getString(cursor.getColumnIndexOrThrow(COL_TRANS_DATE));
        long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_TRANS_CREATED_AT));
        return new Transaction(id, userId, type, amount, accountName, categoryId, description, date, createdAt);
    }

    // ==========================================
    // NOTIFICATION CRUD
    // ==========================================
    public long insertNotification(Notification item) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NOTIF_ID, item.getId());
        values.put(COL_NOTIF_USER_ID, item.getUserId());
        values.put(COL_NOTIF_TITLE, item.getTitle());
        values.put(COL_NOTIF_MESSAGE, item.getMessage());
        values.put(COL_NOTIF_TYPE, item.getType());
        values.put(COL_NOTIF_IS_READ, item.isRead() ? 1 : 0);
        values.put(COL_NOTIF_CREATED_AT, item.getCreatedAt());
        return db.insertWithOnConflict(TABLE_NOTIFICATIONS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Notification> getNotifications(String userId) {
        List<Notification> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_NOTIFICATIONS, null, COL_NOTIF_USER_ID + " = ?", new String[]{userId},
                null, null, COL_NOTIF_CREATED_AT + " DESC");
        try {
            while (cursor.moveToNext()) {
                list.add(cursorToNotification(cursor));
            }
        } catch (Exception ignored) {}
        finally {
            cursor.close();
        }
        if (list.isEmpty()) {
            Notification welcome = new Notification(
                    UUID.randomUUID().toString(),
                    userId,
                    "Welcome to PennyTrack!",
                    "Your personal finance & budget tracker is active and syncing.",
                    "WELCOME",
                    false,
                    System.currentTimeMillis()
            );
            insertNotification(welcome);
            list.add(welcome);
        }
        return list;
    }

    public boolean hasUnreadNotifications(String userId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_NOTIFICATIONS, null, COL_NOTIF_USER_ID + " = ? AND " + COL_NOTIF_IS_READ + " = 0", new String[]{userId}, null, null, null);
        try {
            return cursor.getCount() > 0;
        } finally {
            cursor.close();
        }
    }

    public int markAllNotificationsAsRead(String userId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NOTIF_IS_READ, 1);
        return db.update(TABLE_NOTIFICATIONS, values, COL_NOTIF_USER_ID + " = ?", new String[]{userId});
    }

    public int markNotificationAsRead(String id) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NOTIF_IS_READ, 1);
        return db.update(TABLE_NOTIFICATIONS, values, COL_NOTIF_ID + " = ?", new String[]{id});
    }

    public boolean notificationExistsRecently(String userId, String title, String type, long windowMs) {
        SQLiteDatabase db = getReadableDatabase();
        long threshold = System.currentTimeMillis() - windowMs;
        Cursor cursor = db.query(TABLE_NOTIFICATIONS, null,
                COL_NOTIF_USER_ID + " = ? AND " + COL_NOTIF_TITLE + " = ? AND " + COL_NOTIF_TYPE + " = ? AND " + COL_NOTIF_CREATED_AT + " > ?",
                new String[]{userId, title, type, String.valueOf(tokenString(threshold))}, null, null, null);
        try {
            return cursor.getCount() > 0;
        } finally {
            cursor.close();
        }
    }

    private String tokenString(long val) {
        return String.valueOf(val);
    }

    public int deleteNotification(String id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_NOTIFICATIONS, COL_NOTIF_ID + " = ?", new String[]{id});
    }

    private Notification cursorToNotification(Cursor cursor) {
        String id = cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTIF_ID));
        String title = cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTIF_TITLE));
        String message = cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTIF_MESSAGE));
        String type = cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTIF_TYPE));
        boolean isRead = cursor.getInt(cursor.getColumnIndexOrThrow(COL_NOTIF_IS_READ)) == 1;
        long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_NOTIF_CREATED_AT));
        return new Notification(id, userIdForNotification(cursor), title, message, type, isRead, createdAt);
    }

    private String userIdForNotification(Cursor cursor) {
        return cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTIF_USER_ID));
    }
}
