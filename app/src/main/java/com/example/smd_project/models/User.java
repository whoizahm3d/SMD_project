package com.example.smd_project.models;

public class User {
    private String uid;
    private String name;
    private String username;
    private String email;
    private String gender;
    private int age;
    private String accountName;
    private String photo; // Base64 encoded JPEG string

    public User() {
    }

    public User(String uid, String name, String email, String gender, int age, String accountName) {
        this.uid = uid;
        this.name = name;
        this.username = "";
        this.email = email;
        this.gender = gender;
        this.age = age;
        this.accountName = accountName;
        this.photo = "";
    }

    public User(String uid, String name, String username, String email, String gender, int age, String accountName) {
        this.uid = uid;
        this.name = name;
        this.username = username;
        this.email = email;
        this.gender = gender;
        this.age = age;
        this.accountName = accountName;
        this.photo = "";
    }

    public User(String uid, String name, String username, String email, String gender, int age, String accountName, String photo) {
        this.uid = uid;
        this.name = name;
        this.username = username;
        this.email = email;
        this.gender = gender;
        this.age = age;
        this.accountName = accountName;
        this.photo = photo;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String accountName) {
        this.accountName = accountName;
    }

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }
}
