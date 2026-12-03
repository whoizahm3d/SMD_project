package com.example.smd_project.models;

public class TransactionListItem {
    public static final int TYPE_HEADER = 0;
    public static final int TYPE_ITEM = 1;

    private int type;
    private String dateHeader;
    private double dailyTotal;
    private Transaction transaction;

    // Header Constructor
    public TransactionListItem(String dateHeader, double dailyTotal) {
        this.type = TYPE_HEADER;
        this.dateHeader = dateHeader;
        this.dailyTotal = dailyTotal;
    }

    // Item Constructor
    public TransactionListItem(Transaction transaction) {
        this.type = TYPE_ITEM;
        this.transaction = transaction;
    }

    public int getType() {
        return type;
    }

    public String getDateHeader() {
        return dateHeader;
    }

    public double getDailyTotal() {
        return dailyTotal;
    }

    public Transaction getTransaction() {
        return transaction;
    }
}
