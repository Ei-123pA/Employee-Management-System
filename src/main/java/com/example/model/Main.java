package com.example.model;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class
Main extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        AutoAttendanceScheduler.startScheduler();
        // Load FXML file
        Parent root = FXMLLoader.load(getClass().getResource("loginandregi.fxml"));

        // Setup stage
        primaryStage.setTitle("Employee Management System - Login");
        primaryStage.setScene(new Scene(root, 1600, 900));
        //primaryStage.setResizable(false);
        primaryStage.show();
    }

    @Override
    public void stop() {
        // Stop scheduler when application closes
        AutoAttendanceScheduler.stopScheduler();
        System.out.println("Application stopped");
    }

    public static void main(String[] args) {

        // MySQL driver load
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            System.out.println("MySQL Driver loaded successfully!");
        } catch (ClassNotFoundException e) {
            System.err.println("Error: MySQL Driver not found!");
            System.err.println("Please add mysql-connector-java.jar to your classpath");
        }

        launch(args);
    }
}
