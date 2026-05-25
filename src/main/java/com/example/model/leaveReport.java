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
import javafx.util.Callback;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class leaveReport {

    @FXML
    private TableColumn<workReportPojo, Void> colAction;
    @FXML
    private TableColumn<workReportPojo, String> leaveType;
    @FXML
    private TableColumn<workReportPojo, String> colDepartment;
    @FXML
    private TableColumn<workReportPojo, String> colEmpId;
    @FXML
    private TableColumn<workReportPojo, String> colName;
    @FXML
    private TableColumn<workReportPojo, String> colRole;
    @FXML
    private TableColumn<workReportPojo, String> colStatus;
    @FXML
    private TableColumn<workReportPojo, String> endDate;
    @FXML
    private TableView<workReportPojo> reportTable;
    @FXML
    private TextField searchField;
    @FXML
    private TableColumn<workReportPojo, String> startDate;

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

    private ObservableList<workReportPojo> dataList = FXCollections.observableArrayList();
    private ObservableList<workReportPojo> filteredList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // Map columns to model properties
        colEmpId.setCellValueFactory(new PropertyValueFactory<>("empId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colDepartment.setCellValueFactory(new PropertyValueFactory<>("department"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colAction.setCellValueFactory(new PropertyValueFactory<>("action"));
        leaveType.setCellValueFactory(new PropertyValueFactory<>("leaveType"));
        startDate.setCellValueFactory(new PropertyValueFactory<>("stdate"));
        endDate.setCellValueFactory(new PropertyValueFactory<>("endate"));

        // Status cell styling
        colStatus.setCellFactory(c -> new TableCell<workReportPojo, String>() {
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
            for (workReportPojo report : dataList) {
                if (report.getName().toLowerCase().contains(lowerCaseFilter) ||
                        report.getEmpId().toLowerCase().contains(lowerCaseFilter) ||
                        report.getDepartment().toLowerCase().contains(lowerCaseFilter) ||
                        report.getRole().toLowerCase().contains(lowerCaseFilter) ||
                        report.getLeaveType().toLowerCase().contains(lowerCaseFilter)) {
                    filteredList.add(report);
                }
            }
        }
        reportTable.setItems(filteredList);
        updateStatistics();
    }

    private void updateStatistics() {
        int approved = 0, pending = 0, rejected = 0;

        for (workReportPojo report : filteredList) {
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

    private void showCardBox(workReportPojo data) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Leave Report Details");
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

        // Leave Details Card
        VBox leaveCard = new VBox(10);
        leaveCard.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);");

        Label leaveHeader = new Label("🏖️ Leave Request Details");
        leaveHeader.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #6f1778;");

        HBox leaveTypeBox = new HBox(10);
        leaveTypeBox.setAlignment(Pos.CENTER_LEFT);
        leaveTypeBox.getChildren().addAll(new Label("📌"), new Label("Leave Type: "), new Label(data.getLeaveType()));
        ((Label)leaveTypeBox.getChildren().get(2)).setStyle("-fx-font-weight: bold; -fx-text-fill: #6f1778;");

        HBox dateRangeBox = new HBox(20);
        dateRangeBox.setAlignment(Pos.CENTER_LEFT);
        dateRangeBox.getChildren().addAll(
                new Label("📅"), new Label("From: " + data.getStdate()),
                new Label("➡"), new Label("To: " + data.getEndate())
        );

        // Calculate duration
        int duration = calculateDuration(data.getStdate(), data.getEndate());
        HBox durationBox = new HBox(10);
        durationBox.setAlignment(Pos.CENTER_LEFT);
        durationBox.getChildren().addAll(new Label("⏱️"), new Label("Duration: " + duration + " day(s)"));

        HBox statusBox = new HBox(10);
        statusBox.setAlignment(Pos.CENTER_LEFT);
        statusBox.getChildren().addAll(new Label("📊"), new Label("Status: "), new Label(data.getStatus()));
        ((Label)statusBox.getChildren().get(2)).setStyle(getStatusStyle(data.getStatus()));

        leaveCard.getChildren().addAll(leaveHeader, leaveTypeBox, dateRangeBox, durationBox, statusBox);

        // Reason Card
        VBox reasonCard = new VBox(10);
        reasonCard.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);");

        Label reasonHeader = new Label("📝 Reason for Leave");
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
            updateStatusDB(data.getEmpId(), "APPROVED");
            data.setStatus("APPROVED");
            refreshTableData();
            dialog.close();
            showSuccessDialog("Leave Request Approved Successfully!");
        });

        Button rejectBtn = new Button("✗ Reject");
        rejectBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;");
        rejectBtn.setOnAction(e -> {
            updateStatusDB(data.getEmpId(), "REJECTED");
            data.setStatus("REJECTED");
            refreshTableData();
            dialog.close();
            showSuccessDialog("Leave Request Rejected!");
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

    // ✅ ဒီအတိုင်း ပြင်ပါ
    private int calculateDuration(String startDate, String endDate) {
        try {
            java.time.LocalDate start = java.time.LocalDate.parse(startDate);
            java.time.LocalDate end = java.time.LocalDate.parse(endDate);

            // ရက်အရေအတွက်တွက်ခြင်း (start နဲ့ end နှစ်ရက်လုံးပါဝင်)
            long days = java.time.temporal.ChronoUnit.DAYS.between(start, end);
            int duration = (int) days + 1;  // +1 because both start and end days are included

            return duration;
        } catch (Exception e) {
            e.printStackTrace();
            return 1;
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

    private void updateStatusDB(String empId, String status) {
        String sql = "UPDATE leavereport SET status=? WHERE employee_id=?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, empId);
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
                    workReportPojo rowData = getTableView().getItems().get(getIndex());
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
        String query = "SELECT\n" +
                "    lr.leave_report_id,\n" +
                "    lr.employee_id,\n" +
                "    r.fullname AS employee_name,\n" +
                "    lt.leave_name,\n" +
                "    lr.start_date,\n" +
                "    lr.end_date,\n" +
                "    lr.totalToday,\n" +
                "    lr.reason,\n" +
                "    lr.department,\n" +
                "    lr.role,\n" +
                "    lr.status,\n" +
                "    lr.created_at\n" +
                "FROM leavereport lr\n" +
                "JOIN leave_types lt ON lr.leave_type_id = lt.leave_type_id\n" +
                "JOIN employees e ON lr.employee_id = e.emp_code\n" +
                "JOIN register r ON e.reg_id = r.id\n" +
                "ORDER BY lr.leave_report_id DESC";

        try (Connection conn = dbconnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                dataList.add(new workReportPojo(
                        rs.getString("employee_id"),
                        rs.getString("employee_name"),
                        rs.getString("department"),
                        rs.getString("role"),
                        rs.getString("leave_name"),
                        rs.getString("start_date"),
                        rs.getString("end_date"),
                        rs.getString("status"),
                        rs.getString("reason")
                ));
            }
            filteredList.setAll(dataList);
            reportTable.setItems(filteredList);
            updateStatistics();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}