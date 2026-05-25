package com.example.model;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;

public class deptpopup {

    @FXML private TextField txtDepartmentName;
    @FXML private TextField txtRoleName;

    private deparmentscon roleController;  // For Role Management
    private deptdashboard deptController;   // For Department Management

    // For Role Management
    public void setMainController(deparmentscon controller) {
        this.roleController = controller;
    }

    // For Department Management - ADD THIS METHOD
    public void setDeptController(deptdashboard controller) {
        this.deptController = controller;
    }

    @FXML
    void closeFun(ActionEvent event) {
        closeWindow();
    }

    @FXML
    void createFun(ActionEvent event) {
        String deptCode = txtDepartmentName.getText().trim();
        String deptName = txtRoleName.getText().trim();

        if (deptCode.isEmpty()) {
            showAlert("Department code required");
            return;
        }
        if (deptName.isEmpty()) {
            showAlert("Department name required");
            return;
        }

        String sql = "INSERT INTO departments (department_id, department_name, status) VALUES (?, ?, 'Active')";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, deptCode);
            ps.setString(2, deptName);
            ps.executeUpdate();

            showAlert("Department added successfully");
            closeWindow();

            // Auto refresh - Refresh both if needed
            if (roleController != null) {
                roleController.loadData();  // Refresh Role Management
            }
            if (deptController != null) {
                deptController.loadDepartments();  // Refresh Department Management
            }

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error: " + e.getMessage());
        }
    }

    private void closeWindow() {
        Stage stage = (Stage) txtDepartmentName.getScene().getWindow();
        stage.close();
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}