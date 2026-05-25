package com.example.model;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

public class hourLeaveReport {

    @FXML
    private TableColumn<HourLeavePojo, Void> colAction;
    @FXML
    private TableColumn<HourLeavePojo, String> colEmpId;
    @FXML
    private TableColumn<HourLeavePojo, String> colName;
    @FXML
    private TableColumn<HourLeavePojo, String> colDepartment;
    @FXML
    private TableColumn<HourLeavePojo, String> colRole;
    @FXML
    private TableColumn<HourLeavePojo, String> colStatus;
    @FXML
    private TableColumn<HourLeavePojo, String> leaveDate;
    @FXML
    private TableColumn<HourLeavePojo, String> startTime;
    @FXML
    private TableColumn<HourLeavePojo, String> endTime;
    @FXML
    private TableColumn<HourLeavePojo, String> totalHours;
    @FXML
    private TableView<HourLeavePojo> reportTable;
    @FXML
    private TextField searchField;

    // Statistics labels
    @FXML
    private Label approvedCount;
    @FXML
    private Label pendingCount;
    @FXML
    private Label rejectedCount;
    @FXML
    private Label totalCount;
    @FXML
    private Label showingCount;
    @FXML
    private Label totalCountFooter;

    private ObservableList<HourLeavePojo> dataList = FXCollections.observableArrayList();
    private ObservableList<HourLeavePojo> filteredList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // Map columns to model properties
        colEmpId.setCellValueFactory(new PropertyValueFactory<>("empId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colDepartment.setCellValueFactory(new PropertyValueFactory<>("department"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        leaveDate.setCellValueFactory(new PropertyValueFactory<>("leaveDate"));
        startTime.setCellValueFactory(new PropertyValueFactory<>("startTime"));
        endTime.setCellValueFactory(new PropertyValueFactory<>("endTime"));
        totalHours.setCellValueFactory(new PropertyValueFactory<>("totalHours"));

        // Status cell styling
        colStatus.setCellFactory(c -> new TableCell<HourLeavePojo, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                setText(status);
                setAlignment(Pos.CENTER);

                switch (status.toUpperCase()) {
                    case "APPROVED":
                        setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold; -fx-background-color: #e8f5e9; -fx-background-radius: 15; -fx-padding: 2 8;");
                        break;
                    case "REJECTED":
                        setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold; -fx-background-color: #ffebee; -fx-background-radius: 15; -fx-padding: 2 8;");
                        break;
                    case "PENDING":
                        setStyle("-fx-text-fill: #f39c12; -fx-font-weight: bold; -fx-background-color: #fff3e0; -fx-background-radius: 15; -fx-padding: 2 8;");
                        break;
                    default:
                        setStyle("");
                }
            }
        });

        loadData();
        setupSearch();
        addButtonToTable();
    }

    @FXML
    private void clearSearch() {
        searchField.clear();
    }

    private void setupSearch() {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filterData(newValue);
        });
    }

    private void filterData(String searchText) {
        filteredList.clear();

        if (searchText == null || searchText.trim().isEmpty()) {
            filteredList.addAll(dataList);
        } else {
            String lowerCaseFilter = searchText.toLowerCase().trim();
            for (HourLeavePojo report : dataList) {
                if (report.getName().toLowerCase().contains(lowerCaseFilter) ||
                        report.getEmpId().toLowerCase().contains(lowerCaseFilter) ||
                        report.getDepartment().toLowerCase().contains(lowerCaseFilter) ||
                        report.getRole().toLowerCase().contains(lowerCaseFilter)) {
                    filteredList.add(report);
                }
            }
        }
        reportTable.setItems(filteredList);
        updateStatistics();
    }

    private void updateStatistics() {
        int approved = 0, pending = 0, rejected = 0;

        for (HourLeavePojo report : filteredList) {
            switch (report.getStatus().toUpperCase()) {
                case "APPROVED": approved++; break;
                case "PENDING": pending++; break;
                case "REJECTED": rejected++; break;
            }
        }

        approvedCount.setText(String.valueOf(approved));
        pendingCount.setText(String.valueOf(pending));
        rejectedCount.setText(String.valueOf(rejected));
        totalCount.setText(String.valueOf(filteredList.size()));
        totalCountFooter.setText(String.valueOf(filteredList.size()));
        showingCount.setText(String.valueOf(filteredList.size()));
    }

    /**
     * Calculate total hours between start and end time
     * Returns formatted string like "0.75 hrs" or "45 min"
     */
    private String calculateTotalHours(String startTimeStr, String endTimeStr) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
            LocalTime start = LocalTime.parse(startTimeStr, formatter);
            LocalTime end = LocalTime.parse(endTimeStr, formatter);

            long minutes = ChronoUnit.MINUTES.between(start, end);

            if (minutes < 0) {
                return "0 hrs";
            }

            long hours = minutes / 60;
            long remainingMinutes = minutes % 60;

            if (hours == 0) {
                return remainingMinutes + " min";
            } else if (remainingMinutes == 0) {
                return hours + " hrs";
            } else {
                // Return as decimal (e.g., 0.75 hrs)
                double totalHours = minutes / 60.0;
                return String.format("%.2f", totalHours) + " hrs";
            }

        } catch (Exception e) {
            e.printStackTrace();
            return "0 hrs";
        }
    }

    /**
     * Alternative: Calculate as double value
     */
    private double calculateHoursAsDouble(String startTimeStr, String endTimeStr) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
            LocalTime start = LocalTime.parse(startTimeStr, formatter);
            LocalTime end = LocalTime.parse(endTimeStr, formatter);
            long minutes = ChronoUnit.MINUTES.between(start, end);
            double hours = minutes / 60.0;
            return Math.round(hours * 100.0) / 100.0;
        } catch (Exception e) {
            return 0;
        }
    }

    private void showCardBox(HourLeavePojo data) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Hour Leave Report Details");
        dialog.setHeaderText(null);

        VBox mainContainer = new VBox(15);
        mainContainer.setPadding(new Insets(20));
        mainContainer.setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 10;");

        // Employee Info Card
        VBox infoCard = new VBox(8);
        infoCard.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);");

        Label headerLabel = new Label("Employee Information");
        headerLabel.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #6f1778;");

        HBox nameBox = new HBox(10);
        nameBox.setAlignment(Pos.CENTER_LEFT);
        nameBox.getChildren().addAll(new Label("👤"), new Label(data.getName()));
        ((Label)nameBox.getChildren().get(1)).setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        HBox empIdBox = new HBox(10);
        empIdBox.setAlignment(Pos.CENTER_LEFT);
        empIdBox.getChildren().addAll(new Label("🆔"), new Label("Employee ID: " + data.getEmpId()));
        ((Label)empIdBox.getChildren().get(1)).setStyle("-fx-font-size: 14; -fx-text-fill: #7f8c8d;");

        HBox deptRoleBox = new HBox(20);
        deptRoleBox.setAlignment(Pos.CENTER_LEFT);
        deptRoleBox.getChildren().addAll(
                new Label("🏢"), new Label("Department: " + data.getDepartment()),
                new Label("💼"), new Label("Role: " + data.getRole())
        );
        for (int i = 1; i < deptRoleBox.getChildren().size(); i += 2) {
            ((Label)deptRoleBox.getChildren().get(i)).setStyle("-fx-font-size: 14; -fx-text-fill: #7f8c8d;");
        }

        infoCard.getChildren().addAll(headerLabel, nameBox, empIdBox, deptRoleBox);

        // Hour Leave Details Card
        VBox leaveCard = new VBox(10);
        leaveCard.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);");

        Label leaveHeader = new Label("⏰ Hour Leave Request Details");
        leaveHeader.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #6f1778;");

        HBox dateBox = new HBox(10);
        dateBox.setAlignment(Pos.CENTER_LEFT);
        dateBox.getChildren().addAll(new Label("📅"), new Label("Date: "), new Label(data.getLeaveDate()));
        ((Label)dateBox.getChildren().get(2)).setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        HBox timeRangeBox = new HBox(20);
        timeRangeBox.setAlignment(Pos.CENTER_LEFT);
        timeRangeBox.getChildren().addAll(
                new Label("🕐"), new Label("Start Time: " + data.getStartTime()),
                new Label("➡"), new Label("End Time: " + data.getEndTime())
        );

        String totalHoursStr = calculateTotalHours(data.getStartTime(), data.getEndTime());
        HBox hoursBox = new HBox(10);
        hoursBox.setAlignment(Pos.CENTER_LEFT);
        hoursBox.getChildren().addAll(new Label("⏱️"), new Label("Total Hours: " + totalHoursStr));
        ((Label)hoursBox.getChildren().get(1)).setStyle("-fx-font-weight: bold; -fx-text-fill: #6f1778;");

        HBox statusBox = new HBox(10);
        statusBox.setAlignment(Pos.CENTER_LEFT);
        statusBox.getChildren().addAll(new Label("📊"), new Label("Status: "), new Label(data.getStatus()));
        ((Label)statusBox.getChildren().get(2)).setStyle(getStatusStyle(data.getStatus()));

        leaveCard.getChildren().addAll(leaveHeader, dateBox, timeRangeBox, hoursBox, statusBox);

        // Reason Card
        VBox reasonCard = new VBox(10);
        reasonCard.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);");

        Label reasonHeader = new Label("📝 Reason for Hour Leave");
        reasonHeader.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #6f1778;");

        TextArea reasonArea = new TextArea(data.getReason());
        reasonArea.setEditable(false);
        reasonArea.setWrapText(true);
        reasonArea.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 14; -fx-background-color: #f8f9fa;");
        reasonArea.setPrefRowCount(4);

        reasonCard.getChildren().addAll(reasonHeader, reasonArea);

        // Action Buttons
        HBox actionBox = new HBox(15);
        actionBox.setAlignment(Pos.CENTER_RIGHT);
        actionBox.setPadding(new Insets(10, 0, 0, 0));

        Button approveBtn = new Button("✓ Approve");
        approveBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;");
        approveBtn.setOnAction(e -> {
            updateStatusDB(data.getId(), "APPROVED");
            updateAttendanceForHourLeave(data);
            data.setStatus("APPROVED");
            refreshTableData();
            dialog.close();
            showSuccessDialog("Hour Leave Request Approved Successfully!");
        });

        Button rejectBtn = new Button("✗ Reject");
        rejectBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;");
        rejectBtn.setOnAction(e -> {
            updateStatusDB(data.getId(), "REJECTED");
            data.setStatus("REJECTED");
            refreshTableData();
            dialog.close();
            showSuccessDialog("Hour Leave Request Rejected!");
        });

        Button closeBtn = new Button("Close");
        closeBtn.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-font-size: 14; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> dialog.close());

        if (!"PENDING".equalsIgnoreCase(data.getStatus())) {
            approveBtn.setDisable(true);
            approveBtn.setStyle("-fx-background-color: #95a5a6;");
            rejectBtn.setDisable(true);
            rejectBtn.setStyle("-fx-background-color: #95a5a6;");
        }

        actionBox.getChildren().addAll(approveBtn, rejectBtn, closeBtn);
        mainContainer.getChildren().addAll(infoCard, leaveCard, reasonCard, actionBox);

        dialog.getDialogPane().setContent(mainContainer);
        dialog.getDialogPane().setPrefWidth(550);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    /**
     * Update attendance table when hour leave is approved
     */
    private void updateAttendanceForHourLeave(HourLeavePojo data) {
        String updateAttendanceSql = """
            UPDATE attendance 
            SET status = 'On Hour Leave',
                time_in = NULL,
                time_out = NULL
            WHERE emp_id = ? 
            AND attendance_date = ?
        """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(updateAttendanceSql)) {
            ps.setString(1, data.getEmpId());
            ps.setDate(2, java.sql.Date.valueOf(data.getLeaveDate()));
            int updated = ps.executeUpdate();
            System.out.println("Updated " + updated + " attendance record for hour leave");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private String getStatusStyle(String status) {
        switch (status.toUpperCase()) {
            case "APPROVED": return "-fx-text-fill: #27ae60; -fx-font-weight: bold; -fx-font-size: 14;";
            case "REJECTED": return "-fx-text-fill: #e74c3c; -fx-font-weight: bold; -fx-font-size: 14;";
            case "PENDING": return "-fx-text-fill: #f39c12; -fx-font-weight: bold; -fx-font-size: 14;";
            default: return "-fx-text-fill: #7f8c8d; -fx-font-size: 14;";
        }
    }

    private void showSuccessDialog(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Success");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void refreshTableData() {
        loadData();
        filterData(searchField.getText());
    }

    private void updateStatusDB(int id, String status) {
        String sql = "UPDATE hour_leave SET status=? WHERE hour_leave_id=?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void addButtonToTable() {
        colAction.setCellFactory(param -> new TableCell<>() {
            private final Button btn = new Button("👁 View Details");
            {
                btn.setStyle("-fx-background-color: #6f1778; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12; -fx-padding: 5 12; -fx-background-radius: 5; -fx-cursor: hand;");
                btn.setOnAction(event -> {
                    HourLeavePojo rowData = getTableView().getItems().get(getIndex());
                    showCardBox(rowData);
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
    }

    private void loadData() {
        dataList.clear();
        String query = """
            SELECT 
                hl.hour_leave_id, 
                hl.employee_id, 
                hl.date, 
                hl.start_time, 
                hl.end_time, 
                hl.reason, 
                hl.status, 
                hl.department, 
                hl.role, 
                r.fullname as employee_name,
                ROUND(TIMESTAMPDIFF(MINUTE, hl.start_time, hl.end_time) / 60.0, 2) as total_hours_calc
            FROM hour_leave hl 
            LEFT JOIN employees e ON hl.employee_id = e.emp_code 
            LEFT JOIN register r ON e.reg_id = r.id 
            WHERE hl.report_type = 'Hour Leave' OR hl.report_type IS NULL 
            ORDER BY hl.hour_leave_id DESC
        """;

        try (Connection conn = dbconnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String name = rs.getString("employee_name");
                if (name == null || name.isEmpty()) {
                    name = "Unknown";
                }

                String startTimeStr = rs.getString("start_time");
                String endTimeStr = rs.getString("end_time");

                // Calculate total hours using SQL result or Java calculation
                double totalHoursDecimal = rs.getDouble("total_hours_calc");
                String totalHoursFormatted;

                if (totalHoursDecimal > 0) {
                    // Format based on value
                    if (totalHoursDecimal < 1) {
                        int minutes = (int)(totalHoursDecimal * 60);
                        totalHoursFormatted = minutes + " min";
                    } else if (totalHoursDecimal == Math.floor(totalHoursDecimal)) {
                        totalHoursFormatted = (int)totalHoursDecimal + " hrs";
                    } else {
                        totalHoursFormatted = String.format("%.2f", totalHoursDecimal) + " hrs";
                    }
                } else {
                    totalHoursFormatted = calculateTotalHours(startTimeStr, endTimeStr);
                }

                HourLeavePojo pojo = new HourLeavePojo(
                        rs.getInt("hour_leave_id"),
                        rs.getString("employee_id"),
                        name,
                        rs.getString("department"),
                        rs.getString("role"),
                        rs.getString("date"),
                        startTimeStr,
                        endTimeStr,
                        rs.getString("status"),
                        rs.getString("reason")
                );
                pojo.setTotalHours(totalHoursFormatted);
                dataList.add(pojo);
            }
            filteredList.setAll(dataList);
            reportTable.setItems(filteredList);
            updateStatistics();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}