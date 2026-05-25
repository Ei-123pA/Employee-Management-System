package com.example.model;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.sql.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import javafx.stage.Stage;
import java.util.Optional;

public class empdbcon {

    @FXML private Button btnViewProfile;
    @FXML private Button btnMarkAttendance;
    @FXML private Button btnReports;
    @FXML private Button btnSalaryHistory;
    @FXML private VBox welBox;
    @FXML private VBox attendanceForm;
    @FXML private Label headerLabel;
    @FXML private HBox tableHeader;
    @FXML private VBox attendanceVBox;

    @FXML private Label statusLabel;
    @FXML private Button btnPunchIn;
    @FXML private TextField chkin;
    @FXML private TextField chkout;
    @FXML private TextField date;
    @FXML private Text dayText;
    @FXML private Button btnCheckIn;
    @FXML private Button btnCheckOut;
    @FXML private ComboBox<String> statusCombo;
    @FXML private VBox dash;
    @FXML private Label userName;
    @FXML private Label role;
    @FXML private ImageView backgroundImage;
    @FXML private VBox darkOverlay;
    @FXML private StackPane profileImageContainer;
    @FXML private Circle profileCircle;

    @FXML private Button homeIconBtn;
    @FXML private Label dashboardLabel;
    @FXML private Button btnLogout;
    @FXML private Label todayDate;
    @FXML private Button btnHome;

    // Icon buttons from FXML
    @FXML private Button btnMarkAttendanceIcon;
    @FXML private Button btnViewProfileIcon;
    @FXML private Button btnReportsIcon;
    @FXML private Button btnSalaryIcon;
    @FXML private Button btnLogoutIcon;
    @FXML private Button btnLogoutText;

    // Active menu tracking
    private Button activeMenu = null;
    private Button activeIcon = null;

    private User currentUser;
    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("h:mm a");

    private static final LocalTime OFFICE_START_TIME = LocalTime.of(9, 0);
    private static final LocalTime OFFICE_END_TIME = LocalTime.of(17, 0);
    private static final int GRACE_PERIOD_MINUTES = 15;

    // ==================== SIDEBAR STYLES SETUP ====================

    private void setupSidebarStyles() {
        Button[] textMenuButtons = {btnMarkAttendance, btnViewProfile, btnReports, btnSalaryHistory};

        for (Button btn : textMenuButtons) {
            if (btn != null) {
                btn.getStyleClass().add("sidebar-menu-btn");

                btn.setOnMouseEntered(e -> {
                    if (btn != activeMenu) {
                        btn.setStyle("-fx-background-color: rgba(255, 255, 255, 0.25); -fx-scale-x: 1.02; -fx-scale-y: 1.02; -fx-background-radius: 10px;");
                    }
                });
                btn.setOnMouseExited(e -> {
                    if (btn != activeMenu) {
                        btn.setStyle("-fx-background-color: transparent; -fx-scale-x: 1; -fx-scale-y: 1;");
                    }
                });
            }
        }

        Button[] iconMenuButtons = {btnMarkAttendanceIcon, btnViewProfileIcon, btnReportsIcon, btnSalaryIcon};

        for (Button iconBtn : iconMenuButtons) {
            if (iconBtn != null) {
                iconBtn.getStyleClass().add("icon-menu-btn");

                iconBtn.setOnMouseEntered(e -> {
                    if (iconBtn != activeIcon) {
                        iconBtn.setStyle("-fx-background-color: rgba(255, 255, 255, 0.25); -fx-background-radius: 10px;");
                    }
                });
                iconBtn.setOnMouseExited(e -> {
                    if (iconBtn != activeIcon) {
                        iconBtn.setStyle("-fx-background-color: transparent;");
                    }
                });
            }
        }

        setActiveMenu(btnMarkAttendance, btnMarkAttendanceIcon);
    }

    private void setActiveMenu(Button textBtn, Button iconBtn) {
        if (activeMenu != null) {
            activeMenu.getStyleClass().remove("active");
            activeMenu.setStyle("-fx-background-color: transparent; -fx-text-fill: white;");
        }
        if (activeIcon != null) {
            activeIcon.getStyleClass().remove("active");
            activeIcon.setStyle("-fx-background-color: transparent;");
        }
        if (textBtn != null) {
            activeMenu = textBtn;
            activeMenu.getStyleClass().add("active");
            activeMenu.setStyle("-fx-background-color: #8e24aa; -fx-text-fill: #fffd89; -fx-border-color: white; -fx-border-width: 0 4px 0 0; -fx-border-radius: 10px; -fx-background-radius: 10px;");
        }
        if (iconBtn != null) {
            activeIcon = iconBtn;
            activeIcon.getStyleClass().add("active");
            activeIcon.setStyle("-fx-background-color: #8e24aa; -fx-text-fill: #fffd89; -fx-background-radius: 10px;");
        }
    }

    // ==================== USER SETUP ====================

    public void setUser(User user) {
        this.currentUser = user;

        System.out.println("=== EMPLOYEECON: User Info ===");
        System.out.println("Full Name: " + (user != null ? user.getFullName() : "null"));
        System.out.println("User ID: " + (user != null ? user.getId() : "null"));

        updateUI();
        initStatus();
        loadProfileImageFromDatabase();
        setToday();

        // Load attendance data (records already created by auto scheduler)
        loadAttendanceHistory();
        checkTodayAttendance();
        updatePunchButtonText();
        updateStatusLabel();
    }

    @FXML
    public void initialize() {
        System.out.println("Initializing empdbcon...");
        setupSidebarStyles();

        if (chkin != null) {
            chkin.setText(LocalTime.now().format(timeFormatter));
            chkin.setEditable(true);
        }
        if (chkout != null) {
            chkout.clear();
            chkout.setEditable(true);
        }
        if (userName != null) {
            userName.setText("Hello, " + (currentUser != null ? currentUser.getFullName() : "User"));
        }
        initStatus();
    }

    // ==================== HELPER METHODS ====================

    private String getEmployeeCode() {
        if (currentUser == null) return null;

        String sql = "SELECT emp_code FROM employees WHERE reg_id = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, currentUser.getId());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString("emp_code");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private boolean isWorkingDay(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY;
    }

    private boolean isOnApprovedLeave(String empId, LocalDate date) {
        String sql = "SELECT COUNT(*) FROM leavereport WHERE employee_id = ? AND start_date <= ? AND end_date >= ? AND status = 'APPROVED'";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empId);
            ps.setDate(2, Date.valueOf(date));
            ps.setDate(3, Date.valueOf(date));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private double getApprovedHourLeaveForDate(String empId, LocalDate date) {
        String sql = "SELECT SUM(TIMESTAMPDIFF(HOUR, start_time, end_time)) as total_hours FROM hour_leave WHERE employee_id = ? AND date = ? AND status = 'APPROVED'";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empId);
            ps.setDate(2, Date.valueOf(date));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getDouble("total_hours");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    // ==================== UPDATE UI METHODS ====================

    private void updatePunchButtonText() {
        if (currentUser == null || btnPunchIn == null) return;

        LocalDate today = LocalDate.now();

        if (!isWorkingDay(today)) {
            btnPunchIn.setText("⛔ Weekend/Holiday");
            btnPunchIn.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 25; -fx-padding: 10 20; -fx-cursor: default;");
            btnPunchIn.setDisable(true);
            return;
        }

        String empCode = getEmployeeCode();

        if (empCode == null) {
            btnPunchIn.setText("⏰ Punch In");
            btnPunchIn.setDisable(false);
            return;
        }

        String sql = "SELECT time_in, time_out FROM attendance WHERE emp_id=? AND attendance_date=?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(today));
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                Time timeIn = rs.getTime("time_in");
                Time timeOut = rs.getTime("time_out");

                if (timeIn != null && timeOut == null) {
                    btnPunchIn.setText("🏃 Punch Out");
                    btnPunchIn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 25; -fx-padding: 10 20; -fx-cursor: hand;");
                    btnPunchIn.setDisable(false);
                } else {
                    btnPunchIn.setText("⏰ Punch In");
                    btnPunchIn.setStyle("-fx-background-color: #2ecc71; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 25; -fx-padding: 10 20; -fx-cursor: hand;");
                    btnPunchIn.setDisable(false);
                }
            } else {
                btnPunchIn.setText("⏰ Punch In");
                btnPunchIn.setStyle("-fx-background-color: #2ecc71; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 25; -fx-padding: 10 20; -fx-cursor: hand;");
                btnPunchIn.setDisable(false);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void updateStatusLabel() {
        if (statusLabel == null || currentUser == null) return;

        LocalDate today = LocalDate.now();

        if (!isWorkingDay(today)) {
            statusLabel.setText("🌴 Weekend - No work today");
            statusLabel.setStyle("-fx-text-fill: #f39c12; -fx-font-weight: bold; -fx-font-size: 14;");
            return;
        }

        String empCode = getEmployeeCode();

        if (empCode == null) {
            statusLabel.setText("⏳ Not Checked In Yet");
            statusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
            return;
        }

        // ✅ Check for Hour Leave first
        double hourLeave = getApprovedHourLeaveForDate(empCode, today);
        if (hourLeave > 0) {
            statusLabel.setText("⏰ On Hour Leave Today (" + hourLeave + " hours)");
            statusLabel.setStyle("-fx-text-fill: #f39c12; -fx-font-weight: bold; -fx-font-size: 14;");
            return;
        }

        // Check if on approved full day leave
        boolean isOnLeave = isOnApprovedLeave(empCode, today);
        if (isOnLeave) {
            statusLabel.setText("🌴 On Approved Leave Today");
            statusLabel.setStyle("-fx-text-fill: #9b59b6; -fx-font-weight: bold; -fx-font-size: 14;");
            return;
        }

        String sql = "SELECT time_in, time_out, status FROM attendance WHERE emp_id=? AND attendance_date=?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(today));
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                Time timeIn = rs.getTime("time_in");
                Time timeOut = rs.getTime("time_out");
                String status = rs.getString("status");

                if (timeIn != null && timeOut == null) {
                    statusLabel.setText("✅ Checked In - Working");
                    statusLabel.setStyle("-fx-text-fill: #2ecc71; -fx-font-weight: bold; -fx-font-size: 14;");
                } else if (timeIn != null && timeOut != null) {
                    statusLabel.setText("✓ Completed - Checked Out");
                    statusLabel.setStyle("-fx-text-fill: #3498db; -fx-font-weight: bold; -fx-font-size: 14;");
                } else {
                    statusLabel.setText("⏳ Not Checked In Yet");
                    statusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold; -fx-font-size: 14;");
                }
            } else {
                statusLabel.setText("⏳ Not Checked In Yet");
                statusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold; -fx-font-size: 14;");
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ==================== ATTENDANCE METHODS ====================

    @FXML
    void handleCheckIn(ActionEvent event) {
        if (currentUser == null) { showAlert("Error", "User not found"); return; }
        LocalDate attDate = LocalDate.parse(date.getText());

        if (!isWorkingDay(attDate)) {
            showAlert("Holiday", "Cannot check in on weekend/holiday! 🌴");
            return;
        }

        String empCode = getEmployeeCode();
        if (empCode == null) { showAlert("Error", "Employee code not found"); return; }

        String checkSql = "SELECT time_in FROM attendance WHERE emp_id=? AND attendance_date=?";
        try (Connection con = dbconnection.getConnection(); PreparedStatement checkPs = con.prepareStatement(checkSql)) {
            checkPs.setString(1, empCode);
            checkPs.setDate(2, Date.valueOf(attDate));
            ResultSet rs = checkPs.executeQuery();
            if (rs.next()) {
                Time existingTimeIn = rs.getTime("time_in");
                if (existingTimeIn != null) {
                    showAlert("Warning", "You have already checked in today!\nCheck-in time: " + existingTimeIn.toLocalTime().format(timeFormatter));
                    return;
                }
            }
        } catch (Exception e) { e.printStackTrace(); }

        LocalTime timeIn;
        try { timeIn = LocalTime.parse(chkin.getText().trim(), timeFormatter); }
        catch (Exception e) { showAlert("Error", "Invalid Check-In time (hh:mm AM/PM)"); return; }

        LocalTime graceTime = OFFICE_START_TIME.plusMinutes(GRACE_PERIOD_MINUTES);
        boolean isLate = timeIn.isAfter(graceTime);

        // Check if on leave
        boolean isOnLeave = isOnApprovedLeave(empCode, attDate);
        double hourLeave = getApprovedHourLeaveForDate(empCode, attDate);

        String status;
        if (isOnLeave) {
            status = "🌴 On Paid Leave";
            if (hourLeave > 0) {
                status = "🌴 Paid Leave + Hour Leave (" + hourLeave + "h)";
            }
        } else if (hourLeave > 0) {
            status = "Present (Hour Leave: " + hourLeave + "h)";
        } else if (isLate) {
            status = "Late";
        } else {
            status = "Present";
        }

        // Update or insert attendance record
        String sql = "INSERT INTO attendance (emp_id, attendance_date, time_in, status, total_hours, total_minutes) " +
                "VALUES (?, ?, ?, ?, 0, 0) " +
                "ON DUPLICATE KEY UPDATE time_in = ?, status = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(attDate));
            ps.setTime(3, Time.valueOf(timeIn));
            ps.setString(4, status);
            ps.setTime(5, Time.valueOf(timeIn));
            ps.setString(6, status);
            ps.executeUpdate();

            if (btnCheckIn != null) btnCheckIn.setDisable(true);
            if (btnCheckOut != null) btnCheckOut.setDisable(false);
            if (chkout != null) { chkout.setText(LocalTime.now().format(timeFormatter)); chkout.setEditable(true); }

            updatePunchButtonText();
            updateStatusLabel();
            loadAttendanceHistory();

            String message = "✓ Check-In successful!\nTime: " + timeIn.format(timeFormatter);
            showAlert(isLate ? "Late Check-In" : "Success", isLate ? String.format("⚠️ You are LATE!\n\nCheck-In time: %s\nOffice starts at: %s\nGrace period: %d minutes", timeIn.format(timeFormatter), OFFICE_START_TIME.format(timeFormatter), GRACE_PERIOD_MINUTES) : message);

        } catch (Exception e) { e.printStackTrace(); showAlert("Error", e.getMessage()); }
    }

    @FXML
    void handleCheckOut(ActionEvent event) {
        if (currentUser == null) { showAlert("Error", "User not found"); return; }
        LocalDate attDate = LocalDate.parse(date.getText());

        if (!isWorkingDay(attDate)) {
            showAlert("Holiday", "Cannot check out on weekend/holiday! 🌴");
            return;
        }

        String empCode = getEmployeeCode();
        if (empCode == null) { showAlert("Error", "Employee code not found"); return; }

        // Get current time in
        LocalTime timeIn = null;
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT time_in, status FROM attendance WHERE emp_id=? AND attendance_date=?")) {
            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(attDate));
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) { showAlert("Error", "No check-in record found. Please check in first."); return; }
            Time timeInSql = rs.getTime("time_in");
            if (timeInSql == null) { showAlert("Error", "No check-in time recorded."); return; }
            timeIn = timeInSql.toLocalTime();
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Database error");
            return;
        }

        LocalTime timeOut;
        String text = chkout.getText().trim();
        if (text.isEmpty()) {
            timeOut = LocalTime.now();
            if (chkout != null) chkout.setText(timeOut.format(timeFormatter));
        } else {
            try { timeOut = LocalTime.parse(text.toUpperCase(), timeFormatter); }
            catch (Exception e) { showAlert("Error", "Invalid Check-Out time (hh:mm AM/PM)"); return; }
        }

        if (timeOut.isBefore(timeIn)) {
            showAlert("Error", "Check-Out cannot be before Check-In!");
            return;
        }

        // Calculate work hours
        java.time.Duration duration = java.time.Duration.between(timeIn, timeOut);
        long totalMinutes = duration.toMinutes();
        double totalHours = totalMinutes / 60.0;
        double hourLeave = getApprovedHourLeaveForDate(empCode, attDate);
        double actualWorkHours = totalHours - hourLeave;
        if (actualWorkHours < 0) actualWorkHours = 0;

        // Update attendance record
        String sql = "UPDATE attendance SET time_out = ?, total_hours = ?, total_minutes = ? WHERE emp_id = ? AND attendance_date = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTime(1, Time.valueOf(timeOut));
            ps.setDouble(2, actualWorkHours);
            ps.setInt(3, (int) Math.round(actualWorkHours * 60));
            ps.setString(4, empCode);
            ps.setDate(5, Date.valueOf(attDate));
            ps.executeUpdate();

            if (btnCheckIn != null) btnCheckIn.setDisable(true);
            if (btnCheckOut != null) btnCheckOut.setDisable(false);

            updatePunchButtonText();
            updateStatusLabel();
            loadAttendanceHistory();

            StringBuilder msg = new StringBuilder("✓ Check-Out successful!\n\n");
            msg.append(String.format("Date: %s\n", attDate));
            msg.append(String.format("Check-In: %s\n", timeIn.format(timeFormatter)));
            msg.append(String.format("Check-Out: %s\n", timeOut.format(timeFormatter)));
            msg.append(String.format("Total Hours: %.2f hours\n", totalHours));
            if (hourLeave > 0) msg.append(String.format("Actual Work Hours: %.2f hours\n", actualWorkHours));
            showAlert("Check-Out Summary", msg.toString());

        } catch (Exception e) { e.printStackTrace(); showAlert("Error", e.getMessage()); }
    }

    public void loadAttendanceHistory() {
        if (attendanceVBox == null || currentUser == null) return;
        attendanceVBox.getChildren().clear();

        String empCode = getEmployeeCode();
        if (empCode == null) {
            Label errorLabel = new Label("No employee record found");
            errorLabel.setStyle("-fx-text-fill: white; -fx-font-size: 14;");
            attendanceVBox.getChildren().add(errorLabel);
            return;
        }

        LocalDate today = LocalDate.now();
        LocalDate thirtyDaysAgo = today.minusDays(30);

        // ✅ MODIFIED: Include Hour Leave information
        String sql = """
        SELECT 
            a.attendance_date,
            a.time_in,
            a.time_out,
            a.status as attendance_status,
            a.total_hours,
            -- Check for Full Day Leave (APPROVED)
            CASE 
                WHEN lr.status = 'APPROVED' AND lr.start_date <= a.attendance_date AND lr.end_date >= a.attendance_date 
                THEN CONCAT('🌴 On Leave (', lt.leave_name, ')')
                -- Check for Hour Leave (APPROVED)
                WHEN hl.status = 'APPROVED' AND hl.date = a.attendance_date
                THEN CONCAT('⏰ On Hour Leave (', TIME_FORMAT(hl.start_time, '%h:%i %p'), ' - ', TIME_FORMAT(hl.end_time, '%h:%i %p'), ')')
                ELSE a.status
            END as display_status
        FROM attendance a
        LEFT JOIN leavereport lr ON a.emp_id = lr.employee_id 
            AND a.attendance_date BETWEEN lr.start_date AND lr.end_date
            AND lr.status = 'APPROVED'
        LEFT JOIN leave_types lt ON lr.leave_type_id = lt.leave_type_id
        LEFT JOIN hour_leave hl ON a.emp_id = hl.employee_id 
            AND a.attendance_date = hl.date
            AND hl.status = 'APPROVED'
        WHERE a.emp_id = ? 
        AND a.attendance_date BETWEEN ? AND ?
        ORDER BY a.attendance_date DESC
        LIMIT 30
    """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(thirtyDaysAgo));
            ps.setDate(3, Date.valueOf(today));
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                LocalDate attDate = rs.getDate("attendance_date").toLocalDate();
                String d = rs.getDate("attendance_date").toString();

                String in = "";
                Time timeIn = rs.getTime("time_in");
                if (timeIn != null) in = timeIn.toLocalTime().format(timeFormatter);
                else in = "--:--";

                Time tOut = rs.getTime("time_out");
                String out = (tOut == null) ? "--:--" : tOut.toLocalTime().format(timeFormatter);

                String status = rs.getString("display_status");
                if (status == null || status.isEmpty()) {
                    status = rs.getString("attendance_status");
                }
                if (status == null || status.isEmpty()) {
                    status = "Absent";
                }

                double totalHours = rs.getDouble("total_hours");
                String hoursDisplay = totalHours > 0 ? String.format(" (%.1fh)", totalHours) : "";

                String finalStatus = status + hoursDisplay;
                attendanceVBox.getChildren().add(createAttendanceCard(empCode, d, in, out, finalStatus));
            }

            if (attendanceVBox.getChildren().isEmpty()) {
                Label emptyLabel = new Label("No attendance records found for the last 30 days");
                emptyLabel.setStyle("-fx-text-fill: white; -fx-font-size: 14; -fx-padding: 20;");
                emptyLabel.setAlignment(Pos.CENTER);
                attendanceVBox.getChildren().add(emptyLabel);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private HBox createAttendanceCard(String empId, String dateText, String timeIn, String timeOut, String statusText) {
        HBox row = new HBox();
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPrefHeight(70);
        row.setStyle("-fx-border-color:#2a2a40; -fx-border-width:0 0 1 0; -fx-padding:10 20;");
        row.setSpacing(10);
        row.getChildren().addAll(createLabel(empId, 150), createLabel(dateText, 120), createLabel(timeIn, 120), createLabel(timeOut, 120), createStatusLabel(statusText));
        return row;
    }

    private Label createLabel(String text, double width) {
        Label label = new Label(text);
        label.setPrefWidth(width);
        label.setStyle("-fx-text-fill:white; -fx-font-size:13px;");
        label.setAlignment(Pos.CENTER);
        return label;
    }

    private Label createStatusLabel(String statusText) {
        Label label = new Label(statusText);
        label.setPrefWidth(300);
        label.setWrapText(true);
        label.setAlignment(Pos.CENTER);
        Tooltip tooltip = new Tooltip(statusText);
        Tooltip.install(label, tooltip);
        String displayText = statusText.length() > 45 ? statusText.substring(0, 42) + "..." : statusText;
        label.setText(displayText);
        String style = "-fx-padding:3 8; -fx-background-radius:15; -fx-font-size:11px; -fx-font-weight:bold;";
        if (statusText.contains("Weekend")) style += "-fx-text-fill:#3498db; -fx-background-color:#e8f0fe;";
        else if (statusText.contains("Paid Leave")) style += "-fx-text-fill:#6f1778; -fx-background-color:#e8d5f0;";
        else if (statusText.contains("Hour Leave")) style += "-fx-text-fill:#f39c12; -fx-background-color:#fff3e0;";
        else if (statusText.contains("Present")) style += "-fx-text-fill:#20c997; -fx-background-color:#1e3a3a;";
        else if (statusText.contains("Late")) style += "-fx-text-fill:#ffc107; -fx-background-color:#3a2a1e;";
        else if (statusText.contains("Absent")) style += "-fx-text-fill:#dc3545; -fx-background-color:#3a1e1e;";
        else style += "-fx-text-fill:#95a5a6; -fx-background-color:#2a2a40;";
        label.setStyle(style);
        return label;
    }

    private void checkTodayAttendance() {
        if (currentUser == null) return;
        LocalDate today = LocalDate.now();

        if (!isWorkingDay(today)) {
            if (btnCheckIn != null) btnCheckIn.setDisable(true);
            if (btnCheckOut != null) btnCheckOut.setDisable(true);
            return;
        }

        String empCode = getEmployeeCode();
        if (empCode == null) {
            if (btnCheckIn != null) btnCheckIn.setDisable(false);
            if (btnCheckOut != null) btnCheckOut.setDisable(true);
            return;
        }

        String sql = "SELECT time_in, time_out FROM attendance WHERE emp_id=? AND attendance_date=?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(today));
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                Time timeIn = rs.getTime("time_in");
                Time timeOut = rs.getTime("time_out");
                if (timeIn != null && timeOut == null) {
                    if (btnCheckIn != null) btnCheckIn.setDisable(true);
                    if (btnCheckOut != null) btnCheckOut.setDisable(false);
                    if (chkin != null) chkin.setText(timeIn.toLocalTime().format(timeFormatter));
                    if (chkout != null) chkout.setText(LocalTime.now().format(timeFormatter));
                } else if (timeIn != null && timeOut != null) {
                    if (btnCheckIn != null) btnCheckIn.setDisable(true);
                    if (btnCheckOut != null) btnCheckOut.setDisable(false);
                    if (chkin != null) chkin.setText(timeIn.toLocalTime().format(timeFormatter));
                    if (chkout != null) chkout.setText(timeOut.toLocalTime().format(timeFormatter));
                } else {
                    if (btnCheckIn != null) btnCheckIn.setDisable(false);
                    if (btnCheckOut != null) btnCheckOut.setDisable(true);
                    if (chkin != null) chkin.setText(LocalTime.now().format(timeFormatter));
                    if (chkout != null) chkout.clear();
                }
            } else {
                if (btnCheckIn != null) btnCheckIn.setDisable(false);
                if (btnCheckOut != null) btnCheckOut.setDisable(true);
                if (chkin != null) chkin.setText(LocalTime.now().format(timeFormatter));
                if (chkout != null) chkout.clear();
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ==================== UI METHODS ====================

    private void loadProfileImageFromDatabase() {
        if (currentUser == null) return;

        String sql = "SELECT profile_image FROM employees WHERE reg_id = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement pstmt = con.prepareStatement(sql)) {

            pstmt.setInt(1, currentUser.getId());
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                Blob blob = rs.getBlob("profile_image");
                if (blob != null) {
                    byte[] imageData = blob.getBytes(1, (int) blob.length());
                    if (imageData != null && imageData.length > 0) {
                        Image profileImage = new Image(new ByteArrayInputStream(imageData));
                        ImageView imageView = new ImageView(profileImage);
                        imageView.setFitHeight(120);
                        imageView.setFitWidth(120);
                        imageView.setPreserveRatio(true);
                        Circle clip = new Circle(60);
                        clip.setCenterX(60);
                        clip.setCenterY(60);
                        imageView.setClip(clip);
                        if (profileImageContainer != null) {
                            profileImageContainer.getChildren().clear();
                            profileImageContainer.getChildren().add(imageView);
                        }
                        return;
                    }
                }
            }
            setDefaultProfileImage();

        } catch (SQLException e) {
            e.printStackTrace();
            setDefaultProfileImage();
        } catch (Exception e) {
            e.printStackTrace();
            setDefaultProfileImage();
        }
    }

    private void setDefaultProfileImage() {
        if (profileImageContainer != null) {
            profileImageContainer.getChildren().clear();
            Label defaultIcon = new Label("👤");
            defaultIcon.setStyle("-fx-font-size: 40px;");
            profileImageContainer.getChildren().add(defaultIcon);
        }
    }

    private void updateUI() {
        if (currentUser != null) {
            if (userName != null) userName.setText(currentUser.getFullName());
            if (role != null) role.setText(currentUser.getRole());
        }
    }

    private void initStatus() {
        if (attendanceForm != null) { attendanceForm.setVisible(false); attendanceForm.setManaged(false); }
        if (headerLabel != null) { headerLabel.setVisible(false); headerLabel.setManaged(false); }
        if (tableHeader != null) { tableHeader.setVisible(false); tableHeader.setManaged(false); }
        if (attendanceVBox != null) { attendanceVBox.setVisible(false); attendanceVBox.setManaged(false); }
        if (welBox != null) { welBox.setVisible(true); welBox.setManaged(true); }
    }

    private void setToday() {
        LocalDate today = LocalDate.now();
        if (date != null) date.setText(today.toString());
        if (dayText != null) {
            dayText.setText(today.getDayOfWeek().toString());
            dayText.setStyle("-fx-text-fill: black;");
        }
        if (todayDate != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy");
            todayDate.setText(today.format(formatter));
        }
    }

    // ==================== MENU HANDLERS ====================

    @FXML
    private void handleHomeClick() {
        showDashboard();
    }

    @FXML
    private void showDashboard() {
        showDashboardContent();
    }

    private void showDashboardContent() {
        if (welBox != null) { welBox.setVisible(true); welBox.setManaged(true); }
        if (backgroundImage != null) { backgroundImage.setVisible(true); backgroundImage.setManaged(true); }
        if (darkOverlay != null) { darkOverlay.setVisible(true); darkOverlay.setManaged(true); }
        if (attendanceForm != null) { attendanceForm.setVisible(false); attendanceForm.setManaged(false); }
        if (headerLabel != null) { headerLabel.setVisible(false); headerLabel.setManaged(false); }
        if (tableHeader != null) { tableHeader.setVisible(false); tableHeader.setManaged(false); }
        if (attendanceVBox != null) { attendanceVBox.setVisible(false); attendanceVBox.setManaged(false); }

        setActiveMenu(null, null);

        loadAttendanceHistory();
        checkTodayAttendance();
        updatePunchButtonText();
        updateStatusLabel();
    }

    @FXML
    private void handlePunchIn() {
        LocalDate today = LocalDate.now();
        if (!isWorkingDay(today)) {
            showAlert("Holiday", "Today is weekend/holiday! No work today! 🌴");
            return;
        }
        showAttendanceForm();
    }

    private void showAttendanceForm() {
        if (backgroundImage != null) { backgroundImage.setVisible(false); backgroundImage.setManaged(false); }
        if (darkOverlay != null) { darkOverlay.setVisible(false); darkOverlay.setManaged(false); }
        if (welBox != null) { welBox.setVisible(false); welBox.setManaged(false); }
        if (attendanceForm != null) { attendanceForm.setVisible(true); attendanceForm.setManaged(true); }
        if (headerLabel != null) { headerLabel.setVisible(true); headerLabel.setManaged(true); }
        if (tableHeader != null) { tableHeader.setVisible(true); tableHeader.setManaged(true); }
        if (attendanceVBox != null) { attendanceVBox.setVisible(true); attendanceVBox.setManaged(true); }
        updateStatusLabel();
        if (chkin != null) { chkin.setText(LocalTime.now().format(timeFormatter)); chkin.setEditable(true); }
        loadAttendanceHistory();
        checkTodayAttendance();
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Logout");
        alert.setHeaderText("Are you sure you want to logout?");
        alert.setContentText("You will be returned to the home page.");
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                UserSession.getInstance().clearSession();
                Stage currentStage = (Stage) btnLogout.getScene().getWindow();
                currentStage.close();
                FXMLLoader loader = new FXMLLoader(getClass().getResource("loginandregi.fxml"));
                Parent root = loader.load();
                Stage newStage = new Stage();
                newStage.setScene(new Scene(root));
                newStage.setTitle("HR Management System");
                newStage.setMaximized(true);
                newStage.show();
            } catch (IOException e) {
                e.printStackTrace();
                showAlert("Error", "Error during logout: " + e.getMessage());
            }
        }
    }

    @FXML
    void handleMenuClick(ActionEvent event) {
        Button clickedBtn = (Button) event.getSource();
        String id = clickedBtn.getId();

        Button textBtn = null;
        Button iconBtn = null;

        if (id != null) {
            switch (id) {
                case "btnMarkAttendanceIcon":
                    textBtn = btnMarkAttendance;
                    iconBtn = btnMarkAttendanceIcon;
                    handlePunchIn();
                    break;
                case "btnViewProfileIcon":
                    textBtn = btnViewProfile;
                    iconBtn = btnViewProfileIcon;
                    loadView("profileview.fxml");
                    break;
                case "btnReportsIcon":
                    textBtn = btnReports;
                    iconBtn = btnReportsIcon;
                    loadView("empreport.fxml");
                    break;
                case "btnSalaryIcon":
                    textBtn = btnSalaryHistory;
                    iconBtn = btnSalaryIcon;
                    loadView("empsalary.fxml");
                    break;
                case "btnMarkAttendance":
                    textBtn = btnMarkAttendance;
                    iconBtn = btnMarkAttendanceIcon;
                    handlePunchIn();
                    break;
                case "btnViewProfile":
                    textBtn = btnViewProfile;
                    iconBtn = btnViewProfileIcon;
                    loadView("profileview.fxml");
                    break;
                case "btnReports":
                    textBtn = btnReports;
                    iconBtn = btnReportsIcon;
                    loadView("empreport.fxml");
                    break;
                case "btnSalaryHistory":
                    textBtn = btnSalaryHistory;
                    iconBtn = btnSalaryIcon;
                    loadView("empsalary.fxml");
                    break;
                default:
                    return;
            }
        }

        setActiveMenu(textBtn, iconBtn);
    }

    private void loadView(String fxml) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/model/" + fxml));
            Parent view = loader.load();
            Object controller = loader.getController();
            if (controller instanceof empReport er) er.setUser(currentUser);
            if (controller instanceof profileview pc) pc.setUser(currentUser);
            if (controller instanceof empsalary pc) pc.setUser(currentUser);
            dash.getChildren().setAll(view);
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void showAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}