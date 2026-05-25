package com.example.model;

public class userautofill {

    private static int userId;

    private userautofill() {}

    public static void setUserId(int id) {
        userId = id;
    }

    public static int getUserId() {
        return userId;
    }
}
