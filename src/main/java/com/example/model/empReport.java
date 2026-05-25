package com.example.model;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

public class empReport {

    @FXML private Label Txt;
    @FXML private Label dateTxt;
    @FXML private VBox reportContainer;
    @FXML private ComboBox<String> leaveTypeReport;
    @FXML private Spinner<Integer> startHourSpinner;
    @FXML private Spinner<Integer> startMinuteSpinner;
    @FXML private Spinner<String> startAmPmSpinner;
    @FXML private Spinner<Integer> endHourSpinner;
    @FXML private Spinner<Integer> endMinuteSpinner;
    @FXML private Spinner<String> endAmPmSpinner;
    @FXML private TextField departmentField;
    @FXML private TextField empIdField;
    @FXML private VBox endDateBox;
    @FXML private VBox startTimeBox;
    @FXML private VBox endTimeBox;
    @FXML private DatePicker endDatePicker;
    @FXML private TextField nameField;
    @FXML private TextArea reasonArea;
    @FXML private ComboBox<String> reportTypeCombo;
    @FXML private TextField roleField;
    @FXML private VBox startDateBox;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker workDatePicker;
    @FXML private VBox formContainer;
    @FXML private Label employeeNameLabel;
    @FXML private Label employeeCodeLabel;
    @FXML private Label departmentLabel;
    @FXML private Label roleLabel;

    private User currentUser;

    private final Map<String, Integer> leaveTypeIdMap = new HashMap<>();
    private final Map<String, Integer> leaveTotalDaysMap = new HashMap<>();
    private final Map<String, Integer> leaveUsedDaysMap = new HashMap<>();
    private final Map<String, Integer> leaveRemainingMap = new HashMap<>();

    @FXML
    public void initialize() {
        reportTypeCombo.getItems().setAll("Work Report", "Leave Report", "Hour Leave");
        reportTypeCombo.setValue("Work Report");

        setupTimeSpinners();

        reportTypeCombo.setOnAction(e -> updateFieldsByReportType());
        leaveTypeReport.setOnAction(e -> updateFieldsByLeaveType());

        workDatePicker.setValue(LocalDate.now());
        startDatePicker.setValue(LocalDate.now());
        endDatePicker.setValue(LocalDate.now());

        updateFieldsByReportType();
    }

    private void setupTimeSpinners() {
        startHourSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 12, 9));
        startMinuteSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 59, 0));
        startAmPmSpinner.setValueFactory(new SpinnerValueFactory.ListSpinnerValueFactory<>(
                FXCollections.observableArrayList("AM", "PM")
        ));
        startAmPmSpinner.getValueFactory().setValue("AM");

        endHourSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 12, 10));
        endMinuteSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 59, 0));
        endAmPmSpinner.setValueFactory(new SpinnerValueFactory.ListSpinnerValueFactory<>(
                FXCollections.observableArrayList("AM", "PM")
        ));
        endAmPmSpinner.getValueFactory().setValue("AM");

        startHourSpinner.setEditable(true);
        startMinuteSpinner.setEditable(true);
        endHourSpinner.setEditable(true);
        endMinuteSpinner.setEditable(true);
    }

    public void setUser(User user) {
        this.currentUser = user;
        Platform.runLater(() -> {
            if (currentUser != null) {
                loadEmployeeData();
            }
        });
    }

    private void loadEmployeeData() {
        String sql = """
            SELECT 
                e.emp_code,
                r.fullname,
                d.department_name,
                ro.rolename
            FROM employees e
            JOIN register r ON e.reg_id = r.id
            JOIN roles ro ON e.role_id = ro.role_id
            JOIN departments d ON e.department_id = d.department_id
            WHERE r.fullname = ? OR e.emp_code = ?
        """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            String searchValue = currentUser.getFullName();
            ps.setString(1, searchValue);
            ps.setString(2, searchValue);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String empCode = rs.getString("emp_code");
                    String fullName = rs.getString("fullname");
                    String department = rs.getString("department_name");
                    String role = rs.getString("rolename");

                    empIdField.setText(empCode);
                    nameField.setText(fullName);
                    departmentField.setText(department);
                    roleField.setText(role);

                    if (employeeCodeLabel != null) employeeCodeLabel.setText(empCode);
                    if (employeeNameLabel != null) employeeNameLabel.setText(fullName);
                    if (departmentLabel != null) departmentLabel.setText(department);
                    if (roleLabel != null) roleLabel.setText(role);

                    loadLeaveTypesFromDatabase();
                } else {
                    clearEmployeeFields();
                    showCustomAlert("Employee Not Found", "Employee information was not found.", "warning");
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            showCustomAlert("Database Error", e.getMessage(), "error");
        }
    }

    private void clearEmployeeFields() {
        empIdField.clear();
        nameField.clear();
        departmentField.clear();
        roleField.clear();
    }

    private void loadLeaveTypesFromDatabase() {
        leaveTypeReport.getItems().clear();
        leaveTypeIdMap.clear();
        leaveTotalDaysMap.clear();
        leaveUsedDaysMap.clear();
        leaveRemainingMap.clear();

        String empCode = empIdField.getText();

        if (empCode == null || empCode.trim().isEmpty()) {
            return;
        }

        int currentYear = LocalDate.now().getYear();

        String sql = """
            SELECT 
                lt.leave_type_id,
                lt.leave_name,
                lt.total_days,
                COALESCE(SUM(
                    CASE
                        WHEN UPPER(lr.status) IN ('APPROVED', 'PENDING')
                        THEN lr.totalToday
                        ELSE 0
                    END
                ), 0) AS used_days
            FROM leave_types lt
            LEFT JOIN leavereport lr
                ON lt.leave_type_id = lr.leave_type_id
                AND lr.employee_id = ?
                AND YEAR(lr.start_date) = ?
            WHERE lt.status = 'Active'
            GROUP BY lt.leave_type_id, lt.leave_name, lt.total_days
            ORDER BY lt.leave_name
        """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, empCode);
            ps.setInt(2, currentYear);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int leaveTypeId = rs.getInt("leave_type_id");
                    String leaveName = rs.getString("leave_name");
                    int totalDays = rs.getInt("total_days");
                    int usedDays = rs.getInt("used_days");
                    int remainingDays = Math.max(totalDays - usedDays, 0);

                    leaveTypeReport.getItems().add(leaveName);
                    leaveTypeIdMap.put(leaveName, leaveTypeId);
                    leaveTotalDaysMap.put(leaveName, totalDays);
                    leaveUsedDaysMap.put(leaveName, usedDays);
                    leaveRemainingMap.put(leaveName, remainingDays);
                }
            }

            if (!leaveTypeReport.getItems().isEmpty()) {
                leaveTypeReport.getSelectionModel().selectFirst();
            } else {
                leaveTypeReport.setPromptText("No leave type available");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            showCustomAlert("Database Error", "Failed to load leave types.\n" + e.getMessage(), "error");
        }
    }

    private void updateFieldsByReportType() {
        String type = reportTypeCombo.getValue();

        setVisibleManaged(workDatePicker, false);
        setVisibleManaged(dateTxt, false);
        setVisibleManaged(startDateBox, false);
        setVisibleManaged(endDateBox, false);
        setVisibleManaged(leaveTypeReport, false);
        setVisibleManaged(startTimeBox, false);
        setVisibleManaged(endTimeBox, false);

        if ("Work Report".equals(type)) {
            setVisibleManaged(workDatePicker, true);
            setVisibleManaged(dateTxt, true);
            dateTxt.setText("Select Work Date:");

        } else if ("Leave Report".equals(type)) {
            setVisibleManaged(startDateBox, true);
            setVisibleManaged(endDateBox, true);
            setVisibleManaged(leaveTypeReport, true);
            loadLeaveTypesFromDatabase();

        } else if ("Hour Leave".equals(type)) {
            setVisibleManaged(workDatePicker, true);
            setVisibleManaged(dateTxt, true);
            dateTxt.setText("Select Date:");
            setVisibleManaged(startTimeBox, true);
            setVisibleManaged(endTimeBox, true);
        }
    }

    private void setVisibleManaged(Node node, boolean value) {
        if (node != null) {
            node.setVisible(value);
            node.setManaged(value);
        }
    }

    private void updateFieldsByLeaveType() {
        String leaveType = leaveTypeReport.getValue();
        if (leaveType == null) return;

        int total = leaveTotalDaysMap.getOrDefault(leaveType, 0);
        int used = leaveUsedDaysMap.getOrDefault(leaveType, 0);
        int remaining = leaveRemainingMap.getOrDefault(leaveType, 0);

        System.out.println("Leave Type: " + leaveType);
        System.out.println("Total: " + total);
        System.out.println("Used: " + used);
        System.out.println("Remaining: " + remaining);
    }

    @FXML
    void saveReport(ActionEvent event) {
        if (currentUser == null) {
            showCustomAlert("Error", "User not logged in.", "error");
            return;
        }

        String reportType = reportTypeCombo.getValue();
        String empCode = empIdField.getText();
        String name = nameField.getText();
        String department = departmentField.getText();
        String role = roleField.getText();
        String reason = reasonArea.getText();

        if (empCode == null || empCode.trim().isEmpty()) {
            showCustomAlert("Error", "Employee ID is missing.", "error");
            return;
        }

        if (reason == null || reason.trim().isEmpty()) {
            showCustomAlert("Error", "Please enter reason.", "error");
            return;
        }

        try (Connection con = dbconnection.getConnection()) {
            if ("Leave Report".equals(reportType)) {
                saveLeaveReport(con, empCode, department, role, reason.trim());
            } else if ("Work Report".equals(reportType)) {
                saveWorkReport(con, empCode, name, department, role, reason.trim());
            } else if ("Hour Leave".equals(reportType)) {
                saveHourLeave(con, empCode, department, role, reason.trim());
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showCustomAlert("Database Error", e.getMessage(), "error");
        }
    }

    private void saveLeaveReport(Connection con, String empCode,
                                 String department, String role, String reason) throws SQLException {

        LocalDate startDate = startDatePicker.getValue();
        LocalDate endDate = endDatePicker.getValue();

        if (startDate == null || endDate == null) {
            showCustomAlert("Error", "Please select start date and end date.", "error");
            return;
        }

        if (startDate.isAfter(endDate)) {
            showCustomAlert("Error", "Start date cannot be after end date.", "error");
            return;
        }

        String leaveType = leaveTypeReport.getValue();

        if (leaveType == null || leaveType.trim().isEmpty()) {
            showCustomAlert("Error", "Please select leave type.", "error");
            return;
        }

        Integer leaveTypeId = leaveTypeIdMap.get(leaveType);

        if (leaveTypeId == null) {
            showCustomAlert("Error", "Invalid leave type selected.", "error");
            return;
        }

        int requestedDays = (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;

        LeaveBalance balance = getLeaveBalance(con, empCode, leaveTypeId, startDate.getYear());

        int totalAllowed = balance.totalAllowed;
        int alreadyUsed = balance.usedDays;
        int remainingDays = Math.max(totalAllowed - alreadyUsed, 0);

        if (requestedDays > remainingDays) {
            showLeaveLimitExceededDialog(leaveType, requestedDays, remainingDays, totalAllowed, alreadyUsed);
            return;
        }

        String sql = """
            INSERT INTO leavereport
            (employee_id, department, role, leave_type_id, start_date, end_date, totalToday, reason, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')
        """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empCode);
            ps.setString(2, department);
            ps.setString(3, role);
            ps.setInt(4, leaveTypeId);
            ps.setDate(5, Date.valueOf(startDate));
            ps.setDate(6, Date.valueOf(endDate));
            ps.setInt(7, requestedDays);
            ps.setString(8, reason);
            ps.executeUpdate();
        }

        int newUsed = alreadyUsed + requestedDays;
        int newRemaining = Math.max(totalAllowed - newUsed, 0);

        showLeaveSuccessDialog(leaveType, startDate, endDate, requestedDays, totalAllowed, alreadyUsed, newRemaining);

        clearForm();
        loadLeaveTypesFromDatabase();
    }

    private LeaveBalance getLeaveBalance(Connection con, String empCode,
                                         int leaveTypeId, int year) throws SQLException {

        String sql = """
            SELECT 
                lt.total_days,
                COALESCE(SUM(
                    CASE
                        WHEN UPPER(lr.status) IN ('APPROVED', 'PENDING')
                        THEN lr.totalToday
                        ELSE 0
                    END
                ), 0) AS used_days
            FROM leave_types lt
            LEFT JOIN leavereport lr
                ON lt.leave_type_id = lr.leave_type_id
                AND lr.employee_id = ?
                AND YEAR(lr.start_date) = ?
            WHERE lt.leave_type_id = ?
            GROUP BY lt.total_days
        """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empCode);
            ps.setInt(2, year);
            ps.setInt(3, leaveTypeId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new LeaveBalance(rs.getInt("total_days"), rs.getInt("used_days"));
                }
            }
        }

        return new LeaveBalance(0, 0);
    }

    private static class LeaveBalance {
        int totalAllowed;
        int usedDays;

        LeaveBalance(int totalAllowed, int usedDays) {
            this.totalAllowed = totalAllowed;
            this.usedDays = usedDays;
        }
    }

    private void saveWorkReport(Connection con, String empCode, String name,
                                String department, String role, String reason) throws SQLException {

        if (workDatePicker.getValue() == null) {
            showCustomAlert("Error", "Please select work date.", "error");
            return;
        }

        String sql = """
            INSERT INTO report
            (report_type, emp_id, name, department, role, work_date, reason, status)
            VALUES ('Work Report', ?, ?, ?, ?, ?, ?, 'PENDING')
        """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empCode);
            ps.setString(2, name);
            ps.setString(3, department);
            ps.setString(4, role);
            ps.setDate(5, Date.valueOf(workDatePicker.getValue()));
            ps.setString(6, reason);
            ps.executeUpdate();
        }

        showWorkReportSuccessDialog(workDatePicker.getValue());
        clearForm();
    }

    private void saveHourLeave(Connection con, String empCode,
                               String department, String role, String reason) throws SQLException {

        if (workDatePicker.getValue() == null) {
            showCustomAlert("Error", "Please select date.", "error");
            return;
        }

        LocalTime startTime = convertToLocalTime(startHourSpinner.getValue(), startMinuteSpinner.getValue(), startAmPmSpinner.getValue());
        LocalTime endTime = convertToLocalTime(endHourSpinner.getValue(), endMinuteSpinner.getValue(), endAmPmSpinner.getValue());

        if (!endTime.isAfter(startTime)) {
            showCustomAlert("Error", "End time must be after start time.", "error");
            return;
        }

        long minutes = ChronoUnit.MINUTES.between(startTime, endTime);
        double hours = minutes / 60.0;

        String sql = """
            INSERT INTO hour_leave
            (employee_id, date, start_time, end_time, reason, status, department, role, report_type)
            VALUES (?, ?, ?, ?, ?, 'PENDING', ?, ?, 'Hour Leave')
        """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(workDatePicker.getValue()));
            ps.setTime(3, Time.valueOf(startTime));
            ps.setTime(4, Time.valueOf(endTime));
            ps.setString(5, reason);
            ps.setString(6, department);
            ps.setString(7, role);
            ps.executeUpdate();
        }

        showHourLeaveSuccessDialog(workDatePicker.getValue(), startTime, endTime, hours);
        clearForm();
    }

    private LocalTime convertToLocalTime(int hour, int minute, String amPm) {
        if ("PM".equals(amPm) && hour != 12) hour += 12;
        if ("AM".equals(amPm) && hour == 12) hour = 0;
        return LocalTime.of(hour, minute);
    }

    private void clearForm() {
        reasonArea.clear();
        workDatePicker.setValue(LocalDate.now());
        startDatePicker.setValue(LocalDate.now());
        endDatePicker.setValue(LocalDate.now());

        startHourSpinner.getValueFactory().setValue(9);
        startMinuteSpinner.getValueFactory().setValue(0);
        startAmPmSpinner.getValueFactory().setValue("AM");

        endHourSpinner.getValueFactory().setValue(10);
        endMinuteSpinner.getValueFactory().setValue(0);
        endAmPmSpinner.getValueFactory().setValue("AM");
    }

    // ==================== CUSTOM BEAUTIFUL DIALOGS ====================

    private void showCustomAlert(String title, String message, String type) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.initModality(Modality.APPLICATION_MODAL);

        Stage stage = (Stage) formContainer.getScene().getWindow();
        if (stage != null) {
            dialog.initOwner(stage);
        }

        VBox contentBox = new VBox(20);
        contentBox.setStyle("-fx-background-color: white; -fx-padding: 25; -fx-background-radius: 15;");
        contentBox.setAlignment(Pos.CENTER);
        contentBox.setPrefWidth(400);

        String icon = "ℹ️";
        String iconColor = "#3498db";

        if ("error".equals(type)) {
            icon = "❌";
            iconColor = "#e74c3c";
        } else if ("warning".equals(type)) {
            icon = "⚠️";
            iconColor = "#f39c12";
        } else if ("success".equals(type)) {
            icon = "✅";
            iconColor = "#27ae60";
        }

        Label iconLabel = new Label(icon);
        iconLabel.setStyle("-fx-font-size: 48px;");

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: " + iconColor + ";");

        TextArea messageArea = new TextArea(message);
        messageArea.setEditable(false);
        messageArea.setWrapText(true);
        messageArea.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 13px; -fx-background-color: #f8f9fa; -fx-border-color: #e0e0e0; -fx-border-radius: 8;");
        messageArea.setPrefHeight(100);
        messageArea.setMaxHeight(150);

        Button okButton = new Button("OK");
        okButton.setStyle("-fx-background-color: " + iconColor + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 30; -fx-background-radius: 25; -fx-cursor: hand; -fx-font-size: 14px;");
        okButton.setOnAction(e -> dialog.close());

        HBox buttonBox = new HBox();
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.getChildren().add(okButton);

        contentBox.getChildren().addAll(iconLabel, titleLabel, messageArea, buttonBox);

        ScrollPane scrollPane = new ScrollPane(contentBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");

        dialog.getDialogPane().setContent(scrollPane);
        dialog.getDialogPane().setPrefWidth(450);
        dialog.getDialogPane().setPrefHeight(350);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Node closeButton = dialog.getDialogPane().lookupButton(ButtonType.CLOSE);
        closeButton.setVisible(false);

        dialog.showAndWait();
    }

    private void showLeaveSuccessDialog(String leaveType, LocalDate startDate, LocalDate endDate,
                                        int requestedDays, int totalDays,
                                        int usedDaysBefore, int remainingDays) {

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Leave Request Submitted");
        dialog.initModality(Modality.APPLICATION_MODAL);

        Stage stage = (Stage) formContainer.getScene().getWindow();
        if (stage != null) {
            dialog.initOwner(stage);
        }

        VBox mainContainer = new VBox(15);
        mainContainer.setStyle("-fx-background-color: white; -fx-padding: 25; -fx-background-radius: 15;");
        mainContainer.setPrefWidth(500);

        // Header
        HBox headerBox = new HBox(10);
        headerBox.setAlignment(Pos.CENTER);

        Label iconLabel = new Label("✅");
        iconLabel.setStyle("-fx-font-size: 40px;");

        Label headerLabel = new Label("LEAVE REQUEST SUBMITTED SUCCESSFULLY!");
        headerLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #27ae60;");

        headerBox.getChildren().addAll(iconLabel, headerLabel);

        Separator separator1 = new Separator();
        separator1.setPadding(new Insets(5, 0, 10, 0));

        // Leave Details Card
        Label detailsTitle = new Label("📋 LEAVE DETAILS");
        detailsTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2c3e50; -fx-padding: 0 0 10 0;");

        GridPane detailsGrid = new GridPane();
        detailsGrid.setHgap(15);
        detailsGrid.setVgap(12);
        detailsGrid.setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 10; -fx-padding: 15;");

        addGridRow(detailsGrid, "Leave Type:", leaveType, 0);
        addGridRow(detailsGrid, "From:", startDate.toString(), 1);
        addGridRow(detailsGrid, "To:", endDate.toString(), 2);
        addGridRow(detailsGrid, "Requested Days:", requestedDays + " day(s)", 3);

        Label statusValue = new Label("PENDING APPROVAL");
        statusValue.setStyle("-fx-text-fill: #f39c12; -fx-font-weight: bold; -fx-background-color: #fff3e0; -fx-padding: 4 12; -fx-background-radius: 15;");
        addGridRowWithNode(detailsGrid, "Status:", statusValue, 4);

        Separator separator2 = new Separator();
        separator2.setPadding(new Insets(5, 0, 10, 0));

        // Balance Summary Card
        Label balanceTitle = new Label("📊 LEAVE BALANCE SUMMARY (This Year)");
        balanceTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2c3e50; -fx-padding: 0 0 10 0;");

        GridPane balanceGrid = new GridPane();
        balanceGrid.setHgap(15);
        balanceGrid.setVgap(12);
        balanceGrid.setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 10; -fx-padding: 15;");

        addGridRow(balanceGrid, "Yearly Allowance:", totalDays + " day(s)", 0);

        Label usedValue = new Label(usedDaysBefore + " day(s)");
        usedValue.setStyle("-fx-text-fill: #e74c3c;");
        addGridRowWithNode(balanceGrid, "Previously Used:", usedValue, 1);

        Label requestedValue = new Label(requestedDays + " day(s)");
        requestedValue.setStyle("-fx-text-fill: #f39c12; -fx-font-weight: bold;");
        addGridRowWithNode(balanceGrid, "This Request:", requestedValue, 2);

        Label newUsedValue = new Label((usedDaysBefore + requestedDays) + " day(s)");
        newUsedValue.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
        addGridRowWithNode(balanceGrid, "Total Used (After):", newUsedValue, 3);

        Separator lineSep = new Separator();
        lineSep.setStyle("-fx-background-color: #3498db;");
        balanceGrid.add(lineSep, 0, 4, 2, 1);

        Label remainingLabel = new Label("REMAINING DAYS:");
        remainingLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50; -fx-font-size: 13px;");
        Label remainingValue = new Label(remainingDays + " day(s)");
        remainingValue.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold; -fx-font-size: 18px;");
        balanceGrid.add(remainingLabel, 0, 5);
        balanceGrid.add(remainingValue, 1, 5);

        Separator separator3 = new Separator();
        separator3.setPadding(new Insets(5, 0, 10, 0));

        // Footer
        VBox footerBox = new VBox(8);
        footerBox.setAlignment(Pos.CENTER);

        Label info1 = new Label("📌 Your request has been sent to HR/Admin for approval.");
        info1.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 12px;");

        Label info2 = new Label("📧 You will be notified once the decision is made.");
        info2.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 12px;");

        footerBox.getChildren().addAll(info1, info2);

        // Close Button
        Button closeButton = new Button("✓ OK");
        closeButton.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 35; -fx-background-radius: 25; -fx-cursor: hand; -fx-font-size: 14px;");
        closeButton.setOnAction(e -> dialog.close());

        HBox buttonBox = new HBox();
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(15, 0, 0, 0));
        buttonBox.getChildren().add(closeButton);

        mainContainer.getChildren().addAll(
                headerBox, separator1,
                detailsTitle, detailsGrid,
                separator2,
                balanceTitle, balanceGrid,
                separator3,
                footerBox, buttonBox
        );

        ScrollPane scrollPane = new ScrollPane(mainContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
        scrollPane.setPrefHeight(580);

        dialog.getDialogPane().setContent(scrollPane);
        dialog.getDialogPane().setPrefWidth(550);
        dialog.getDialogPane().setPrefHeight(620);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Node closeButtonNode = dialog.getDialogPane().lookupButton(ButtonType.CLOSE);
        closeButtonNode.setVisible(false);

        dialog.showAndWait();
    }

    private void showLeaveLimitExceededDialog(String leaveType, int requestedDays,
                                              int remainingDays, int totalDays,
                                              int alreadyUsed) {

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Leave Limit Exceeded");
        dialog.initModality(Modality.APPLICATION_MODAL);

        Stage stage = (Stage) formContainer.getScene().getWindow();
        if (stage != null) {
            dialog.initOwner(stage);
        }

        VBox mainContainer = new VBox(15);
        mainContainer.setStyle("-fx-background-color: white; -fx-padding: 25; -fx-background-radius: 15;");
        mainContainer.setPrefWidth(500);

        // Header
        HBox headerBox = new HBox(10);
        headerBox.setAlignment(Pos.CENTER);

        Label iconLabel = new Label("❌");
        iconLabel.setStyle("-fx-font-size: 48px;");

        Label headerLabel = new Label("LEAVE LIMIT EXCEEDED");
        headerLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #e74c3c;");

        headerBox.getChildren().addAll(iconLabel, headerLabel);

        Separator separator = new Separator();
        separator.setPadding(new Insets(5, 0, 10, 0));

        // Info Card
        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(15);
        infoGrid.setVgap(12);
        infoGrid.setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 10; -fx-padding: 15;");

        addGridRow(infoGrid, "Leave Type:", leaveType, 0);
        addGridRow(infoGrid, "Yearly Allowance:", totalDays + " day(s)", 1);
        addGridRow(infoGrid, "Already Used:", alreadyUsed + " day(s)", 2);
        addGridRow(infoGrid, "Requested Days:", requestedDays + " day(s)", 3);

        Separator lineSep = new Separator();
        lineSep.setStyle("-fx-background-color: #e74c3c;");
        infoGrid.add(lineSep, 0, 4, 2, 1);

        Label remainingLabel = new Label("REMAINING DAYS:");
        remainingLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50; -fx-font-size: 13px;");
        Label remainingValue = new Label(remainingDays + " day(s)");
        remainingValue.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold; -fx-font-size: 18px;");
        infoGrid.add(remainingLabel, 0, 5);
        infoGrid.add(remainingValue, 1, 5);

        // Message
        Label messageLabel = new Label(String.format(
                "You cannot request %d days because you only have %d days remaining for %s this year.",
                requestedDays, remainingDays, leaveType
        ));
        messageLabel.setStyle("-fx-text-fill: #555; -fx-font-size: 13px; -fx-wrap-text: true;");
        messageLabel.setWrapText(true);

        VBox messageBox = new VBox();
        messageBox.setPadding(new Insets(10, 0, 0, 0));
        messageBox.getChildren().add(messageLabel);

        // Close Button
        Button closeButton = new Button("OK");
        closeButton.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 35; -fx-background-radius: 25; -fx-cursor: hand; -fx-font-size: 14px;");
        closeButton.setOnAction(e -> dialog.close());

        HBox buttonBox = new HBox();
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(15, 0, 0, 0));
        buttonBox.getChildren().add(closeButton);

        mainContainer.getChildren().addAll(
                headerBox, separator,
                infoGrid,
                messageBox,
                buttonBox
        );

        dialog.getDialogPane().setContent(mainContainer);
        dialog.getDialogPane().setPrefWidth(550);
        dialog.getDialogPane().setPrefHeight(450);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Node closeButtonNode = dialog.getDialogPane().lookupButton(ButtonType.CLOSE);
        closeButtonNode.setVisible(false);

        dialog.showAndWait();
    }

    private void showWorkReportSuccessDialog(LocalDate workDate) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Work Report Submitted");
        dialog.initModality(Modality.APPLICATION_MODAL);

        Stage stage = (Stage) formContainer.getScene().getWindow();
        if (stage != null) {
            dialog.initOwner(stage);
        }

        VBox mainContainer = new VBox(15);
        mainContainer.setStyle("-fx-background-color: white; -fx-padding: 30; -fx-background-radius: 15;");
        mainContainer.setAlignment(Pos.CENTER);
        mainContainer.setPrefWidth(400);

        Label iconLabel = new Label("✅");
        iconLabel.setStyle("-fx-font-size: 48px;");

        Label headerLabel = new Label("WORK REPORT SUBMITTED SUCCESSFULLY!");
        headerLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #27ae60; -fx-padding: 0 0 10 0;");

        Separator separator = new Separator();
        separator.setPadding(new Insets(5, 0, 10, 0));

        VBox infoBox = new VBox(8);
        infoBox.setAlignment(Pos.CENTER);

        Label dateLabel = new Label("📅 Date: " + workDate.toString());
        dateLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #2c3e50;");

        Label statusLabel = new Label("Status: PENDING APPROVAL");
        statusLabel.setStyle("-fx-text-fill: #f39c12; -fx-font-weight: bold; -fx-background-color: #fff3e0; -fx-padding: 5 15; -fx-background-radius: 20;");

        infoBox.getChildren().addAll(dateLabel, statusLabel);

        Label infoLabel = new Label("📌 Your work report has been sent to HR/Admin for approval.");
        infoLabel.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 12px; -fx-padding: 10 0 0 0;");

        Button closeButton = new Button("✓ OK");
        closeButton.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 35; -fx-background-radius: 25; -fx-cursor: hand; -fx-font-size: 14px;");
        closeButton.setOnAction(e -> dialog.close());

        HBox buttonBox = new HBox();
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(15, 0, 0, 0));
        buttonBox.getChildren().add(closeButton);

        mainContainer.getChildren().addAll(iconLabel, headerLabel, separator, infoBox, infoLabel, buttonBox);

        dialog.getDialogPane().setContent(mainContainer);
        dialog.getDialogPane().setPrefWidth(450);
        dialog.getDialogPane().setPrefHeight(380);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Node closeButtonNode = dialog.getDialogPane().lookupButton(ButtonType.CLOSE);
        closeButtonNode.setVisible(false);

        dialog.showAndWait();
    }

    private void showHourLeaveSuccessDialog(LocalDate date, LocalTime startTime, LocalTime endTime, double hours) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Hour Leave Submitted");
        dialog.initModality(Modality.APPLICATION_MODAL);

        Stage stage = (Stage) formContainer.getScene().getWindow();
        if (stage != null) {
            dialog.initOwner(stage);
        }

        DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("h:mm a");

        VBox mainContainer = new VBox(15);
        mainContainer.setStyle("-fx-background-color: white; -fx-padding: 30; -fx-background-radius: 15;");
        mainContainer.setAlignment(Pos.CENTER);
        mainContainer.setPrefWidth(420);

        Label iconLabel = new Label("✅");
        iconLabel.setStyle("-fx-font-size: 48px;");

        Label headerLabel = new Label("HOUR LEAVE REQUEST SUBMITTED SUCCESSFULLY!");
        headerLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #27ae60; -fx-padding: 0 0 10 0;");

        Separator separator = new Separator();
        separator.setPadding(new Insets(5, 0, 10, 0));

        VBox infoBox = new VBox(8);
        infoBox.setAlignment(Pos.CENTER);

        Label dateLabel = new Label("📅 Date: " + date.toString());
        dateLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #2c3e50;");

        Label timeLabel = new Label("⏰ Time: " + startTime.format(timeFormat) + " - " + endTime.format(timeFormat));
        timeLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #555;");

        Label hoursLabel = new Label("📊 Total Hours: " + String.format("%.1f", hours) + " hour(s)");
        hoursLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #555;");

        Label statusLabel = new Label("Status: PENDING APPROVAL");
        statusLabel.setStyle("-fx-text-fill: #f39c12; -fx-font-weight: bold; -fx-background-color: #fff3e0; -fx-padding: 5 15; -fx-background-radius: 20;");

        infoBox.getChildren().addAll(dateLabel, timeLabel, hoursLabel, statusLabel);

        Label infoLabel = new Label("📌 Your hour leave request has been sent to HR/Admin for approval.");
        infoLabel.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 12px; -fx-padding: 10 0 0 0;");

        Button closeButton = new Button("✓ OK");
        closeButton.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 35; -fx-background-radius: 25; -fx-cursor: hand; -fx-font-size: 14px;");
        closeButton.setOnAction(e -> dialog.close());

        HBox buttonBox = new HBox();
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(15, 0, 0, 0));
        buttonBox.getChildren().add(closeButton);

        mainContainer.getChildren().addAll(iconLabel, headerLabel, separator, infoBox, infoLabel, buttonBox);

        dialog.getDialogPane().setContent(mainContainer);
        dialog.getDialogPane().setPrefWidth(470);
        dialog.getDialogPane().setPrefHeight(430);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Node closeButtonNode = dialog.getDialogPane().lookupButton(ButtonType.CLOSE);
        closeButtonNode.setVisible(false);

        dialog.showAndWait();
    }

    private void addGridRow(GridPane grid, String label, String value, int row) {
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
        Label val = new Label(value);
        val.setStyle("-fx-text-fill: #333;");
        grid.add(lbl, 0, row);
        grid.add(val, 1, row);
    }

    private void addGridRowWithNode(GridPane grid, String label, Node valueNode, int row) {
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
        grid.add(lbl, 0, row);
        grid.add(valueNode, 1, row);
    }

    // ==================== VIEW REPORT METHOD ====================

    @FXML
    void viewReport(ActionEvent event) {
        formContainer.setVisible(false);
        formContainer.setManaged(false);

        reportContainer.setVisible(true);
        reportContainer.setManaged(true);
        reportContainer.getChildren().clear();

        reportContainer.setFillWidth(true);
        reportContainer.setSpacing(18);
        reportContainer.setPadding(new Insets(20, 18, 20, 18));

        HBox topBar = new HBox();
        topBar.setAlignment(Pos.CENTER_RIGHT);
        topBar.setMaxWidth(Double.MAX_VALUE);

        Button backBtn = new Button("← Back");
        backBtn.setStyle("""
            -fx-background-color: #74b6cc;
            -fx-text-fill: white;
            -fx-font-size: 14px;
            -fx-font-weight: bold;
            -fx-padding: 8 16 8 16;
            -fx-background-radius: 6;
            -fx-cursor: hand;
        """);

        backBtn.setOnAction(e -> {
            reportContainer.setVisible(false);
            reportContainer.setManaged(false);
            formContainer.setVisible(true);
            formContainer.setManaged(true);
        });

        topBar.getChildren().add(backBtn);
        reportContainer.getChildren().add(topBar);

        Image reportImg = null;
        try {
            reportImg = new Image(getClass().getResourceAsStream("/com/example/model/report.png"));
        } catch (Exception ignored) {}

        String empCode = empIdField.getText();

        try (Connection con = dbconnection.getConnection()) {

            String sqlWork = """
                SELECT report_type, work_date, status 
                FROM report 
                WHERE emp_id = ? 
                ORDER BY id DESC
            """;

            try (PreparedStatement ps = con.prepareStatement(sqlWork)) {
                ps.setString(1, empCode);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        createReportCard(
                                reportContainer,
                                reportImg,
                                rs.getString("report_type"),
                                rs.getDate("work_date"),
                                rs.getString("status")
                        );
                    }
                }
            }

            String sqlLeave = """
                SELECT 
                    l.status,
                    l.start_date,
                    l.end_date,
                    t.leave_name
                FROM leavereport l
                JOIN leave_types t ON l.leave_type_id = t.leave_type_id
                WHERE l.employee_id = ?
                ORDER BY l.leave_report_id DESC
            """;

            try (PreparedStatement ps = con.prepareStatement(sqlLeave)) {
                ps.setString(1, empCode);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String leaveInfo = "Leave Report - " + rs.getString("leave_name") +
                                " Leave (" + rs.getDate("start_date") +
                                " to " + rs.getDate("end_date") + ")";

                        createReportCard(
                                reportContainer,
                                reportImg,
                                leaveInfo,
                                rs.getDate("start_date"),
                                rs.getString("status")
                        );
                    }
                }
            }

            String sqlHour = """
                SELECT date, start_time, end_time, status 
                FROM hour_leave 
                WHERE employee_id = ? 
                ORDER BY hour_leave_id DESC
            """;

            try (PreparedStatement ps = con.prepareStatement(sqlHour)) {
                ps.setString(1, empCode);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String timeInfo = "Hour Leave (" +
                                formatTime(rs.getTime("start_time")) + " - " +
                                formatTime(rs.getTime("end_time")) + ")";

                        createReportCard(
                                reportContainer,
                                reportImg,
                                timeInfo,
                                rs.getDate("date"),
                                rs.getString("status")
                        );
                    }
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            Label error = new Label("Failed to load reports.");
            reportContainer.getChildren().add(error);
        }
    }

    private void createReportCard(VBox container, Image img, String type, Date date, String status) {
        HBox card = new HBox(16);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setMinHeight(82);
        card.setPrefHeight(Region.USE_COMPUTED_SIZE);

        card.setStyle("""
            -fx-background-color: white;
            -fx-padding: 12 20 12 20;
            -fx-background-radius: 10;
            -fx-border-radius: 10;
            -fx-border-color: #dddddd;
            -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.13), 7, 0, 0, 2);
        """);

        HBox.setHgrow(card, Priority.ALWAYS);
        VBox.setVgrow(card, Priority.NEVER);

        if (img != null) {
            ImageView imgView = new ImageView(img);
            imgView.setFitWidth(50);
            imgView.setFitHeight(50);
            imgView.setPreserveRatio(true);
            card.getChildren().add(imgView);
        }

        Label titleLbl = new Label(type);
        titleLbl.setStyle("""
            -fx-font-weight: bold;
            -fx-font-size: 14px;
            -fx-text-fill: #222222;
        """);
        titleLbl.setWrapText(true);
        titleLbl.setMinWidth(0);
        titleLbl.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(titleLbl, Priority.ALWAYS);

        Label dateLbl = new Label("Date: " + (date != null ? date.toString() : "-"));
        dateLbl.setStyle("""
            -fx-font-size: 13px;
            -fx-text-fill: #555555;
        """);
        dateLbl.setMinWidth(150);
        dateLbl.setPrefWidth(150);
        dateLbl.setMaxWidth(150);
        dateLbl.setAlignment(Pos.CENTER_RIGHT);

        Label statusLbl = new Label(status == null ? "PENDING" : status.toUpperCase());
        statusLbl.setMinWidth(115);
        statusLbl.setPrefWidth(115);
        statusLbl.setMaxWidth(115);
        statusLbl.setAlignment(Pos.CENTER);

        String normalizedStatus = status == null ? "PENDING" : status.toUpperCase();

        if ("APPROVED".equals(normalizedStatus)) {
            statusLbl.setStyle("""
                -fx-text-fill: green;
                -fx-font-weight: bold;
                -fx-background-color: #e8f5e9;
                -fx-padding: 6 15 6 15;
                -fx-background-radius: 18;
            """);
        } else if ("REJECTED".equals(normalizedStatus)) {
            statusLbl.setStyle("""
                -fx-text-fill: red;
                -fx-font-weight: bold;
                -fx-background-color: #ffebee;
                -fx-padding: 6 15 6 15;
                -fx-background-radius: 18;
            """);
        } else {
            statusLbl.setStyle("""
                -fx-text-fill: orange;
                -fx-font-weight: bold;
                -fx-background-color: #fff3e0;
                -fx-padding: 6 15 6 15;
                -fx-background-radius: 18;
            """);
        }

        card.getChildren().addAll(titleLbl, dateLbl, statusLbl);
        container.getChildren().add(card);
    }

    private String formatTime(Time time) {
        if (time == null) return "--:--";
        return time.toLocalTime().format(DateTimeFormatter.ofPattern("h:mm a"));
    }
}