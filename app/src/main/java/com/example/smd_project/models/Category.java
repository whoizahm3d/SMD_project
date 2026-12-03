package com.example.smd_project.models;

public class Category {
    private String id;
    private String userId;
    private String name;
    private String icon;
    private String type; // DEBIT or CREDIT
    private String description;

    public Category() {
    }

    public Category(String id, String userId, String name, String icon, String type) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.icon = icon;
        this.type = type;
        this.description = "Custom category";
    }

    public Category(String id, String userId, String name, String icon, String type, String description) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.icon = icon;
        this.type = type;
        this.description = description != null ? description : "Custom category";
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
