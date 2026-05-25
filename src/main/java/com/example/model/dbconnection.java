package com.example.model;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class dbconnection {

    private static final String URL = "jdbc:mysql://localhost:3306/ems";

    private static final String NAME = "root";
    private static final String PASSWORD ="";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL,NAME,PASSWORD);
    }
}
