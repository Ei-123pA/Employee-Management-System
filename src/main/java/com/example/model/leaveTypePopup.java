package com.example.model;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class leaveTypePopup {

    @FXML private TextField txtLeaveName;
    @FXML private TextField txtTotalDays;
    @FXML private ComboBox<String> cmbStatus;

    private leaveTypesCon parentController;
    private LeaveTypePojo editingItem;
    private boolean isEditMode = false;

    @FXML
    public void initialize() {
        System.out.println("leaveTypePopup initialize called");
        cmbStatus.getItems().clear();
        cmbStatus.getItems().addAll("Active", "Inactive");
        cmbStatus.setValue("Active");
    }

    public void setParentController(leaveTypesCon controller) {
        this.parentController = controller;
        System.out.println("Parent controller set: " + (controller != null));
    }

    public void setEditMode(LeaveTypePojo item) {
        this.editingItem = item;
        this.isEditMode = true;

        txtLeaveName.setText(item.getLeaveName());
        txtTotalDays.setText(String.valueOf(item.getTotalDays()));
        cmbStatus.setValue(item.getStatus());

        System.out.println("Edit mode set for: " + item.getLeaveName());

        Platform.runLater(() -> {
            Stage stage = (Stage) txtLeaveName.getScene().getWindow();
            if (stage != null) {
                stage.setTitle("Edit Leave Type");
            }
        });
    }

    @FXML
    private void saveLeaveType(ActionEvent event) {
        String leaveName = txtLeaveName.getText().trim();
        String totalDaysText = txtTotalDays.getText().trim();
        String status = cmbStatus.getValue();

        if (leaveName.isEmpty()) {
            showAlert("Error", "Please enter leave type name!");
            return;
        }

        if (totalDaysText.isEmpty()) {
            showAlert("Error", "Please enter total days!");
            return;
        }

        int totalDays;
        try {
            totalDays = Integer.parseInt(totalDaysText);
            if (totalDays < 0) {
                showAlert("Error", "Total days cannot be negative!");
                return;
            }
        } catch (NumberFormatException e) {
            showAlert("Error", "Please enter a valid number for total days!");
            return;
        }

        if (status == null || status.isEmpty()) {
            status = "Active";
        }

        if (parentController == null) {
            showAlert("Error", "Parent controller not set!");
            return;
        }

        if (isEditMode && editingItem != null) {
            parentController.updateLeaveType(editingItem.getId(), leaveName, totalDays, status);
        } else {
            parentController.addLeaveType(leaveName, totalDays, status);
        }

        closeWindow();
    }

    @FXML
    private void closePopup(ActionEvent event) {
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) txtLeaveName.getScene().getWindow();
        if (stage != null) {
            stage.close();
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}