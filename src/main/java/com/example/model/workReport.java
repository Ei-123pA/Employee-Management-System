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

import java.sql.*;
import java.util.Optional;

public class workReport {

    @FXML
    private TableColumn<workReportPojo, Void> colAction;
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
    private TableColumn<workReportPojo, String> date;
    @FXML
    private TableView<workReportPojo> reportTable;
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
        date.setCellValueFactory(new PropertyValueFactory<>("date"));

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
        dialog.setTitle("Work Report Details");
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

        HBox dateBox = new HBox(10);
        dateBox.setAlignment(Pos.CENTER_LEFT);
        dateBox.getChildren().addAll(new Label("📅"), new Label("Report Date: " + data.getDate()));
        ((Label)dateBox.getChildren().get(1)).setStyle("-fx-font-size: 14; -fx-text-fill: #7f8c8d;");

        HBox statusBox = new HBox(10);
        statusBox.setAlignment(Pos.CENTER_LEFT);
        statusBox.getChildren().addAll(new Label("📊"), new Label("Status: "), new Label(data.getStatus()));
        ((Label)statusBox.getChildren().get(2)).setStyle(getStatusStyle(data.getStatus()));

        infoCard.getChildren().addAll(headerLabel, nameBox, empIdBox, deptRoleBox, dateBox, statusBox);

        // Work Report Card
        VBox reportCard = new VBox(10);
        reportCard.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);");

        Label reportHeader = new Label("📝 Work Report");
        reportHeader.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #6f1778;");

        TextArea reasonArea = new TextArea(data.getReason());
        reasonArea.setEditable(false);
        reasonArea.setWrapText(true);
        reasonArea.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 14; -fx-background-color: #f8f9fa;");
        reasonArea.setPrefRowCount(6);

        reportCard.getChildren().addAll(reportHeader, reasonArea);

        // Action Buttons
        HBox actionBox = new HBox(15);
        actionBox.setAlignment(Pos.CENTER_RIGHT);
        actionBox.setPadding(new Insets(10, 0, 0, 0));

        Button approveBtn = new Button("✓ Approve");
        approveBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;");
        approveBtn.setOnAction(e -> {
            updateStatusDB(data.getId(), "APPROVED");
            data.setStatus("APPROVED");
            refreshTableData();
            dialog.close();
            showSuccessDialog("Report Approved Successfully!");
        });

        Button rejectBtn = new Button("✗ Reject");
        rejectBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;");
        rejectBtn.setOnAction(e -> {
            updateStatusDB(data.getId(), "REJECTED");
            data.setStatus("REJECTED");
            refreshTableData();
            dialog.close();
            showSuccessDialog("Report Rejected!");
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
        mainContainer.getChildren().addAll(infoCard, reportCard, actionBox);

        dialog.getDialogPane().setContent(mainContainer);
        dialog.getDialogPane().setPrefWidth(550);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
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

    private void updateStatusDB(Integer reportId, String status) {
        String sql = "UPDATE report SET status=? WHERE id=?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, reportId);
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
        String query = "SELECT id, emp_id, name, department, role, work_date, status, reason FROM report WHERE report_type = ? ORDER BY id DESC";

        try (Connection conn = dbconnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, "Work Report");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                dataList.add(new workReportPojo(
                        rs.getInt("id"),
                        rs.getString("emp_id"),
                        rs.getString("name"),
                        rs.getString("department"),
                        rs.getString("role"),
                        rs.getString("status"),
                        rs.getString("work_date"),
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