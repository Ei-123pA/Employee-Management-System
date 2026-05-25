package com.example.model;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.Duration;
import javafx.animation.PauseTransition;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class payroll {

    @FXML private TableView<Employee> employeeTable;
    @FXML private TextField basicSalaryField;
    @FXML private TextField bonusField;
    @FXML private TextField deductionsField;
    @FXML private TextField netSalaryField;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private Button generatePayrollButton;
    @FXML private Button clearButton;
    @FXML private Label statusLabel;
    @FXML private Label recordCountLabel;
    @FXML private ComboBox<String> monthFilterCombo;
    @FXML private ComboBox<Integer> yearFilterCombo;
    @FXML private Button filterButton;
    @FXML private TextField searchField;
    @FXML private Button clearFilterButton;
    @FXML private Label periodStartLabel;
    @FXML private Label periodEndLabel;
    @FXML private Label netPayableLabel;

    private ObservableList<Employee> employeeList = FXCollections.observableArrayList();
    private ObservableList<Employee> filteredList = FXCollections.observableArrayList();
    private Connection conn;

    private final DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("MMMM");

    // Payroll calculation constants
    private static final double OVERTIME_RATE_MULTIPLIER = 1.5;
    private static final int FREE_LATE_COUNT = 2;
    private static final int FREE_ABSENT_COUNT = 2;
    private static final int STANDARD_WORKING_HOURS_PER_DAY = 8;
    private static final LocalTime OFFICE_START_TIME = LocalTime.of(9, 0);
    private static final int GRACE_PERIOD_MINUTES = 15;

    @FXML
    public void initialize() {
        connectDB();
        loadEmployees();
        setupEmployeeTable();
        setupStatusColumnCellFactory();
        setupFilters();

        employeeTable.setItems(filteredList);

        employeeTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, emp) -> {
            if(emp != null) {
                basicSalaryField.setText(String.format("%,.2f", emp.getSalary()));
                calculateBonusAndDeductions(emp);
                updateStatusMessage("Selected employee: " + emp.getName() + " (" + emp.getEmpCode() + ")", "info");
            }
        });

        startDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            Employee selected = employeeTable.getSelectionModel().getSelectedItem();
            if(selected != null && newVal != null && endDatePicker.getValue() != null) {
                calculateBonusAndDeductions(selected);
            }
        });

        endDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            Employee selected = employeeTable.getSelectionModel().getSelectedItem();
            if(selected != null && newVal != null && startDatePicker.getValue() != null) {
                calculateBonusAndDeductions(selected);
            }
        });

        basicSalaryField.textProperty().addListener((obs, oldVal, newVal) -> calculateNetSalary());
        bonusField.textProperty().addListener((obs, oldVal, newVal) -> calculateNetSalary());
        deductionsField.textProperty().addListener((obs, oldVal, newVal) -> calculateNetSalary());

        setCurrentMonth();
    }

    private void setupFilters() {
        monthFilterCombo.setItems(FXCollections.observableArrayList(
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
        ));

        int currentYear = LocalDate.now().getYear();
        ObservableList<Integer> years = FXCollections.observableArrayList();
        for (int i = currentYear - 2; i <= currentYear + 1; i++) {
            years.add(i);
        }
        yearFilterCombo.setItems(years);

        monthFilterCombo.setValue(LocalDate.now().format(monthFormatter));
        yearFilterCombo.setValue(currentYear);

        filterButton.setOnAction(e -> filterByMonth());
        clearFilterButton.setOnAction(e -> clearFilter());

        searchField.textProperty().addListener((obs, oldVal, newVal) -> filterBySearch());
    }

    private void filterBySearch() {
        String searchText = searchField.getText().toLowerCase();
        if (searchText.isEmpty()) {
            filterByMonth();
            return;
        }

        ObservableList<Employee> searchList = FXCollections.observableArrayList();
        for (Employee emp : filteredList) {
            if (emp.getName().toLowerCase().contains(searchText) ||
                    emp.getEmpCode().toLowerCase().contains(searchText) ||
                    emp.getDepartmentName().toLowerCase().contains(searchText)) {
                searchList.add(emp);
            }
        }
        employeeTable.setItems(searchList);
        recordCountLabel.setText("(" + searchList.size() + " records)");
    }

    private void clearFilter() {
        monthFilterCombo.setValue(LocalDate.now().format(monthFormatter));
        yearFilterCombo.setValue(LocalDate.now().getYear());
        searchField.clear();
        filterByMonth();
    }

    private void filterByMonth() {
        String selectedMonth = monthFilterCombo.getValue();
        Integer selectedYear = yearFilterCombo.getValue();

        if (selectedMonth == null || selectedYear == null) return;

        int monthNumber = getMonthNumber(selectedMonth);
        LocalDate startDate = LocalDate.of(selectedYear, monthNumber, 1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());

        startDatePicker.setValue(startDate);
        endDatePicker.setValue(endDate);

        periodStartLabel.setText(startDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        periodEndLabel.setText(endDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

        filterEmployeesByMonth(selectedMonth, selectedYear);
        updateStatusMessage("Filtered for " + selectedMonth + " " + selectedYear, "success");
    }

    private int getMonthNumber(String monthName) {
        switch(monthName) {
            case "January": return 1;
            case "February": return 2;
            case "March": return 3;
            case "April": return 4;
            case "May": return 5;
            case "June": return 6;
            case "July": return 7;
            case "August": return 8;
            case "September": return 9;
            case "October": return 10;
            case "November": return 11;
            case "December": return 12;
            default: return LocalDate.now().getMonthValue();
        }
    }

    private void filterEmployeesByMonth(String month, int year) {
        filteredList.clear();
        int monthNumber = getMonthNumber(month);
        LocalDate monthStart = LocalDate.of(year, monthNumber, 1);
        LocalDate monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth());

        for (Employee emp : employeeList) {
            LocalDate joinDate = emp.getJoinDate();

            if (joinDate == null) {
                boolean hasPayroll = checkPayrollExistsForMonth(emp.getEmpCode(), monthStart, monthEnd);
                emp.setPayrollStatus(hasPayroll ? "Paid" : "Pending");
                filteredList.add(emp);
                continue;
            }

            if (joinDate.isBefore(monthEnd) || joinDate.isEqual(monthEnd)) {
                boolean hasPayroll = checkPayrollExistsForMonth(emp.getEmpCode(), monthStart, monthEnd);
                emp.setPayrollStatus(hasPayroll ? "Paid" : "Pending");
                filteredList.add(emp);
            }
        }

        employeeTable.setItems(filteredList);
        recordCountLabel.setText("(" + filteredList.size() + " records)");

        int hiddenCount = employeeList.size() - filteredList.size();
        if (hiddenCount > 0) {
            updateStatusMessage(hiddenCount + " employee(s) joined after " + month + " " + year + " (not shown)", "info");
        }
    }

    private boolean checkPayrollExistsForMonth(String empCode, LocalDate start, LocalDate end) {
        try {
            String sql = "SELECT COUNT(*) as count FROM payroll_details WHERE employee_id = ? AND start_date >= ? AND end_date <= ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(start));
            ps.setDate(3, Date.valueOf(end));
            ResultSet rs = ps.executeQuery();
            if(rs.next()) return rs.getInt("count") > 0;
        } catch(Exception e) { e.printStackTrace(); }
        return false;
    }

    private void setCurrentMonth() {
        LocalDate today = LocalDate.now();
        startDatePicker.setValue(today.withDayOfMonth(1));
        endDatePicker.setValue(today);
    }

    private void calculateNetSalary() {
        try {
            double basic = parseDoubleSafe(basicSalaryField.getText());
            double bonus = parseDoubleSafe(bonusField.getText());
            double deductions = parseDoubleSafe(deductionsField.getText());
            double netSalary = basic + bonus - deductions;
            netSalaryField.setText(String.format("%,.2f", netSalary));
            if (netPayableLabel != null) {
                netPayableLabel.setText(String.format("%,.2f MMK", netSalary));
            }
        } catch(NumberFormatException e) {
            netSalaryField.setText("Invalid input");
        }
    }

    private double parseDoubleSafe(String value) {
        if (value == null || value.isEmpty()) return 0;
        try {
            return Double.parseDouble(value.replace(",", "").replace("$", "").replace("MMK", "").trim());
        } catch(NumberFormatException e) {
            return 0;
        }
    }

    private void setupEmployeeTable() {
        for (TableColumn<?, ?> column : employeeTable.getColumns()) {
            String text = column.getText();
            if (text.contains("Employee Code") || text.contains("EMP Code")) {
                ((TableColumn<Employee, String>) column).setCellValueFactory(new PropertyValueFactory<>("empCode"));
            } else if (text.contains("Name")) {
                ((TableColumn<Employee, String>) column).setCellValueFactory(new PropertyValueFactory<>("name"));
            } else if (text.contains("Department")) {
                ((TableColumn<Employee, String>) column).setCellValueFactory(new PropertyValueFactory<>("departmentName"));
            } else if (text.contains("Role")) {
                ((TableColumn<Employee, String>) column).setCellValueFactory(new PropertyValueFactory<>("role"));
            } else if (text.contains("Salary")) {
                ((TableColumn<Employee, Double>) column).setCellValueFactory(new PropertyValueFactory<>("salary"));
                ((TableColumn<Employee, Double>) column).setCellFactory(tc -> new TableCell<Employee, Double>() {
                    @Override
                    protected void updateItem(Double price, boolean empty) {
                        super.updateItem(price, empty);
                        setText(empty ? null : String.format("%,.2f", price));
                    }
                });
            } else if (text.contains("Join Date") || text.contains("Start Date")) {
                ((TableColumn<Employee, LocalDate>) column).setCellValueFactory(new PropertyValueFactory<>("joinDate"));
                ((TableColumn<Employee, LocalDate>) column).setCellFactory(tc -> new TableCell<Employee, LocalDate>() {
                    @Override
                    protected void updateItem(LocalDate date, boolean empty) {
                        super.updateItem(date, empty);
                        if (empty || date == null) {
                            setText(null);
                        } else {
                            setText(date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                        }
                    }
                });
            } else if (text.contains("Payroll Status") || text.contains("Status")) {
                ((TableColumn<Employee, String>) column).setCellValueFactory(new PropertyValueFactory<>("payrollStatus"));
            }
        }
    }

    private void setupStatusColumnCellFactory() {
        TableColumn<Employee, String> statusColumn = null;
        for (TableColumn<?, ?> column : employeeTable.getColumns()) {
            String text = column.getText();
            if (text.contains("Payroll Status") || text.contains("Status")) {
                statusColumn = (TableColumn<Employee, String>) column;
                break;
            }
        }

        if (statusColumn != null) {
            statusColumn.setCellFactory(col -> new TableCell<Employee, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        setText(item);
                        if (item.equals("Paid")) {
                            setStyle("-fx-background-color: #c8e6c9; -fx-text-fill: #2e7d32; -fx-font-weight: bold; -fx-alignment: CENTER;");
                        } else if (item.equals("Pending")) {
                            setStyle("-fx-background-color: #fff9c4; -fx-text-fill: #f57f17; -fx-font-weight: bold; -fx-alignment: CENTER;");
                        } else {
                            setStyle("-fx-alignment: CENTER;");
                        }
                    }
                }
            });
        }
    }

    private void connectDB() {
        try {
            conn = dbconnection.getConnection();
            updateStatusMessage("Database connected successfully", "success");
        } catch(Exception e){
            e.printStackTrace();
            updateStatusMessage("DB connection failed: " + e.getMessage(), "error");
        }
    }

    private void loadEmployees() {
        try {
            String sql = "SELECT \n" +
                    "    e.emp_code,\n" +
                    "    r.fullname,\n" +
                    "    d.department_name,\n" +
                    "    ro.rolename,\n" +
                    "    e.salary,\n" +
                    "    e.start_date\n" +
                    "FROM employees e\n" +
                    "JOIN register r ON e.reg_id = r.id\n" +
                    "JOIN roles ro ON e.role_id = ro.role_id\n" +
                    "JOIN departments d ON e.department_id = d.department_id\n" +
                    "WHERE r.status = 'approved'";

            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();
            employeeList.clear();

            while(rs.next()){
                LocalDate joinDate = null;
                Date joinDateSql = rs.getDate("start_date");
                if (joinDateSql != null) {
                    joinDate = joinDateSql.toLocalDate();
                }

                Employee emp = new Employee(
                        rs.getString("emp_code"),
                        rs.getString("fullname"),
                        rs.getString("rolename"),
                        rs.getString("department_name"),
                        rs.getDouble("salary"),
                        joinDate
                );
                employeeList.add(emp);
            }

            filterByMonth();
            updateStatusMessage("Loaded " + employeeList.size() + " employees", "success");
        } catch(Exception e){
            e.printStackTrace();
            updateStatusMessage("Error loading employees: " + e.getMessage(), "error");
        }
    }

    // ==================== ADDED: HOUR LEAVE METHOD ====================
    private double getHourLeaveHours(String empCode, LocalDate start, LocalDate end) {
        double totalHourLeave = 0;
        try {
            String sql = """
                SELECT COALESCE(SUM(TIMESTAMPDIFF(HOUR, start_time, end_time)), 0) as total_hours
                FROM hour_leave
                WHERE employee_id = ?
                AND date BETWEEN ? AND ?
                AND status = 'APPROVED'
            """;
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(start));
            ps.setDate(3, Date.valueOf(end));
            ResultSet rs = ps.executeQuery();
            if(rs.next()) {
                totalHourLeave = rs.getDouble("total_hours");
            }
        } catch(Exception e) {
            e.printStackTrace();
        }
        return totalHourLeave;
    }

    // ==================== FIXED CALCULATION METHODS ====================

    private static class LateRecord {
        LocalDate date;
        int lateMinutes;
        LateRecord(LocalDate date, int lateMinutes) {
            this.date = date;
            this.lateMinutes = lateMinutes;
        }
    }

    private int getWorkingDays(LocalDate start, LocalDate end) {
        int workingDays = 0;
        LocalDate current = start;
        while (!current.isAfter(end)) {
            if (current.getDayOfWeek().getValue() >= 1 && current.getDayOfWeek().getValue() <= 5) {
                workingDays++;
            }
            current = current.plusDays(1);
        }
        return workingDays;
    }

    private double getActualWorkHours(String empCode, LocalDate start, LocalDate end) {
        double hours = 0;
        try {
            String sql = "SELECT COALESCE(SUM(total_hours), 0) as total_hours FROM attendance " +
                    "WHERE emp_id = ? AND attendance_date BETWEEN ? AND ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(start));
            ps.setDate(3, Date.valueOf(end));
            ResultSet rs = ps.executeQuery();
            if(rs.next()) hours = rs.getDouble("total_hours");
        } catch(Exception e){ e.printStackTrace(); }
        return hours;
    }

    private int getAbsentDays(String empCode, LocalDate start, LocalDate end) {
        int days = 0;
        try {
            String sql = "SELECT COUNT(*) as absent_count FROM attendance " +
                    "WHERE emp_id = ? AND status='Absent' AND attendance_date BETWEEN ? AND ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(start));
            ps.setDate(3, Date.valueOf(end));
            ResultSet rs = ps.executeQuery();
            if(rs.next()) days = rs.getInt("absent_count");
        } catch(Exception e){ e.printStackTrace(); }
        return days;
    }

    private List<LateRecord> getLateRecordsWithMinutes(String empCode, LocalDate start, LocalDate end) {
        List<LateRecord> records = new ArrayList<>();
        try {
            String sql = "SELECT attendance_date, time_in FROM attendance " +
                    "WHERE emp_id = ? AND status='Late' AND attendance_date BETWEEN ? AND ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(start));
            ps.setDate(3, Date.valueOf(end));
            ResultSet rs = ps.executeQuery();

            while(rs.next()) {
                LocalDate date = rs.getDate("attendance_date").toLocalDate();
                Time timeIn = rs.getTime("time_in");
                if(timeIn != null) {
                    LocalTime checkInTime = timeIn.toLocalTime();
                    LocalTime graceTime = OFFICE_START_TIME.plusMinutes(GRACE_PERIOD_MINUTES);
                    if(checkInTime.isAfter(graceTime)) {
                        long lateMinutes = ChronoUnit.MINUTES.between(graceTime, checkInTime);
                        records.add(new LateRecord(date, (int)lateMinutes));
                    }
                }
            }
        } catch(Exception e){ e.printStackTrace(); }
        return records;
    }

    private int getApprovedLeaveDays(String empCode, LocalDate start, LocalDate end) {
        int days = 0;
        try {
            String sql = "SELECT COALESCE(SUM(totalToday), 0) as total_leave_days " +
                    "FROM leavereport WHERE employee_id = ? AND status = 'APPROVED' " +
                    "AND ((start_date BETWEEN ? AND ?) OR (end_date BETWEEN ? AND ?) " +
                    "OR (start_date <= ? AND end_date >= ?))";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(start));
            ps.setDate(3, Date.valueOf(end));
            ps.setDate(4, Date.valueOf(start));
            ps.setDate(5, Date.valueOf(end));
            ps.setDate(6, Date.valueOf(start));
            ps.setDate(7, Date.valueOf(end));
            ResultSet rs = ps.executeQuery();
            if(rs.next()) {
                days = rs.getInt("total_leave_days");
            }
        } catch(Exception e){ e.printStackTrace(); }
        return days;
    }

    private double getOvertimeHoursFromAttendance(String empCode, LocalDate start, LocalDate end) {
        double overtimeHours = 0;
        try {
            String sql = "SELECT attendance_date, total_hours FROM attendance " +
                    "WHERE emp_id = ? AND attendance_date BETWEEN ? AND ? AND status NOT IN ('Absent', 'Weekend')";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, empCode);
            ps.setDate(2, Date.valueOf(start));
            ps.setDate(3, Date.valueOf(end));
            ResultSet rs = ps.executeQuery();

            while(rs.next()) {
                double dailyHours = rs.getDouble("total_hours");
                if(dailyHours > STANDARD_WORKING_HOURS_PER_DAY) {
                    overtimeHours += (dailyHours - STANDARD_WORKING_HOURS_PER_DAY);
                }
            }
        } catch(Exception e){ e.printStackTrace(); }
        return overtimeHours;
    }

    // ==================== FIXED CALCULATION WITH LEAVE AND HOUR LEAVE ====================
    private void calculateBonusAndDeductions(Employee emp) {
        try {
            LocalDate start = startDatePicker.getValue();
            LocalDate end = endDatePicker.getValue();

            if(start == null || end == null) return;
            if(end.isBefore(start)) {
                updateStatusMessage("End date must be after start date", "error");
                return;
            }

            double basicSalary = emp.getSalary();
            int workingDays = getWorkingDays(start, end);

            if(workingDays == 0) {
                updateStatusMessage("No working days in selected period", "error");
                return;
            }

            double dailySalary = basicSalary / workingDays;
            double hourlyRate = dailySalary / STANDARD_WORKING_HOURS_PER_DAY;
            double minuteRate = hourlyRate / 60;

            // Get attendance data
            int absentDays = getAbsentDays(emp.getEmpCode(), start, end);
            int approvedLeaveDays = getApprovedLeaveDays(emp.getEmpCode(), start, end);
            double actualWorkHours = getActualWorkHours(emp.getEmpCode(), start, end);
            double hourLeaveHours = getHourLeaveHours(emp.getEmpCode(), start, end);

            // Get late records
            List<LateRecord> lateRecords = getLateRecordsWithMinutes(emp.getEmpCode(), start, end);

            // ========== FREE ALLOWANCES ==========
            int freeAbsentDays = Math.min(absentDays, FREE_ABSENT_COUNT);
            int paidAbsentDays = Math.max(0, absentDays - FREE_ABSENT_COUNT);

            // ✅ FIX: Present days for salary (On Paid Leave ကို ထည့်တွက်)
            int presentDaysForSalary = (workingDays - absentDays - approvedLeaveDays) + freeAbsentDays + approvedLeaveDays;
            if(presentDaysForSalary < 0) presentDaysForSalary = 0;

            // ========== OVERTIME BONUS ==========
            double overtimeHours = getOvertimeHoursFromAttendance(emp.getEmpCode(), start, end);
            double bonus = overtimeHours * hourlyRate * OVERTIME_RATE_MULTIPLIER;

            // ========== LATE DEDUCTION ==========
            int lateCount = lateRecords.size();
            double lateDeduction = 0;

            for (int i = 0; i < lateRecords.size(); i++) {
                LateRecord record = lateRecords.get(i);
                if (i >= FREE_LATE_COUNT) {
                    lateDeduction += record.lateMinutes * minuteRate;
                }
            }

            // ========== ABSENT DEDUCTION ==========
            double absentDeduction = paidAbsentDays * dailySalary;

            // ✅ FIX: HOUR LEAVE DEDUCTION
            double hourLeavePenalty = hourLeaveHours * hourlyRate;

            double totalDeductions = lateDeduction + absentDeduction + hourLeavePenalty;

            // ========== UPDATE UI ==========
            basicSalaryField.setText(String.format("%,.2f", basicSalary));
            bonusField.setText(String.format("%,.2f", bonus));
            deductionsField.setText(String.format("%,.2f", totalDeductions));

            calculateNetSalary();

            double netSalary = basicSalary + bonus - totalDeductions;

            // Debug output
            System.out.println("\n=== FIXED PAYROLL CALCULATION WITH LEAVES ===");
            System.out.println("Working Days: " + workingDays);
            System.out.println("Absent Days: " + absentDays);
            System.out.println("Free Absent Days: " + freeAbsentDays);
            System.out.println("Paid Absent Days: " + paidAbsentDays);
            System.out.println("Leave Days (On Paid Leave): " + approvedLeaveDays);
            System.out.println("Hour Leave Hours: " + hourLeaveHours);
            System.out.println("Present Days (for salary): " + presentDaysForSalary);
            System.out.println("Overtime Hours: " + overtimeHours);
            System.out.println("Bonus: " + bonus);
            System.out.println("Late Deduction: " + lateDeduction);
            System.out.println("Absent Deduction: " + absentDeduction);
            System.out.println("Hour Leave Penalty: " + hourLeavePenalty);
            System.out.println("Total Deductions: " + totalDeductions);
            System.out.println("NET SALARY: " + netSalary);

            String summary = String.format(
                    "╔══════════════════════════════════════════════════════════════════════════════════════════╗\n" +
                            "║                              📋 %s - %s %d PAYROLL                                      ║\n" +
                            "╠══════════════════════════════════════════════════════════════════════════════════════════╣\n" +
                            "║                                                                                          ║\n" +
                            "║  💰 Basic Salary: %,.0f MMK                                                              ║\n" +
                            "║  📅 Period: %s to %s (%d working days)                                                  ║\n" +
                            "║                                                                                          ║\n" +
                            "║  ┌────────────────────────────────────────────────────────────────────────────────────┐ ║\n" +
                            "║  │                                    📉 DEDUCTIONS                                    │ ║\n" +
                            "║  ├────────────────────────────────────────────────────────────────────────────────────┤ ║\n" +
                            "║  │  • Absent: %d days (free %d) → %d day(s) × %,.0f = %,.0f MMK                       │ ║\n" +
                            "║  │  • Late: %d times (free %d) → %d time(s) = %,.0f MMK                                │ ║\n" +
                            "║  │  • Hour Leave: %.1f hours × %,.0f = %,.0f MMK                                      │ ║\n" +
                            "║  │  ──────────────────────────────────────────────────────────────────────────────────│ ║\n" +
                            "║  │  💸 Total Deductions: %,.0f MMK                                                      │ ║\n" +
                            "║  └────────────────────────────────────────────────────────────────────────────────────┘ ║\n" +
                            "║                                                                                          ║\n" +
                            "║  ┌────────────────────────────────────────────────────────────────────────────────────┐ ║\n" +
                            "║  │                                    ⭐ BONUS                                         │ ║\n" +
                            "║  ├────────────────────────────────────────────────────────────────────────────────────┤ ║\n" +
                            "║  │  • Overtime: %.1f hours × %.1f × %,.0f = %,.0f MMK                                  │ ║\n" +
                            "║  │  • On Paid Leave: %d days (FULL PAY)                                               │ ║\n" +
                            "║  │  ──────────────────────────────────────────────────────────────────────────────────│ ║\n" +
                            "║  │  ✨ Total Bonus: %,.0f MMK                                                           │ ║\n" +
                            "║  └────────────────────────────────────────────────────────────────────────────────────┘ ║\n" +
                            "║                                                                                          ║\n" +
                            "║  ════════════════════════════════════════════════════════════════════════════════════  ║\n" +
                            "║                                                                                          ║\n" +
                            "║  💵 NET SALARY = %,.0f - %,.0f + %,.0f = %,.0f MMK                                     ║\n" +
                            "║                                                                                          ║\n" +
                            "╚══════════════════════════════════════════════════════════════════════════════════════════╝",
                    emp.getEmpCode(), start.getMonth().toString(), start.getYear(),
                    basicSalary, start, end, workingDays,
                    absentDays, FREE_ABSENT_COUNT, paidAbsentDays, dailySalary, absentDeduction,
                    lateCount, FREE_LATE_COUNT, Math.max(0, lateCount - FREE_LATE_COUNT), lateDeduction,
                    hourLeaveHours, hourlyRate, hourLeavePenalty,
                    totalDeductions,
                    overtimeHours, OVERTIME_RATE_MULTIPLIER, hourlyRate, bonus,
                    approvedLeaveDays,
                    bonus,
                    basicSalary, totalDeductions, bonus, netSalary
            );

            updateStatusMessage(summary, "info");

        } catch(Exception e){
            e.printStackTrace();
            updateStatusMessage("Error calculating: " + e.getMessage(), "error");
        }
    }

    @FXML
    private void generatePayroll(ActionEvent event) {
        try {
            Employee emp = employeeTable.getSelectionModel().getSelectedItem();
            if(emp == null) {
                updateStatusMessage("Please select an employee first", "error");
                return;
            }

            LocalDate start = startDatePicker.getValue();
            LocalDate end = endDatePicker.getValue();
            if(start == null || end == null) {
                updateStatusMessage("Please select payroll period", "error");
                return;
            }

            double basic = emp.getSalary();
            double bonus = parseDoubleSafe(bonusField.getText());
            double deductions = parseDoubleSafe(deductionsField.getText());
            double netSalary = basic + bonus - deductions;
            double actualWorkHours = getActualWorkHours(emp.getEmpCode(), start, end);
            int absentDays = getAbsentDays(emp.getEmpCode(), start, end);
            int lateCount = getLateRecordsWithMinutes(emp.getEmpCode(), start, end).size();
            int leaveDays = getApprovedLeaveDays(emp.getEmpCode(), start, end);
            double hourLeaveHours = getHourLeaveHours(emp.getEmpCode(), start, end);
            int workingDays = getWorkingDays(start, end);

            int freeAbsentDays = Math.min(absentDays, FREE_ABSENT_COUNT);
            int paidAbsentDays = Math.max(0, absentDays - FREE_ABSENT_COUNT);
            double dailySalary = workingDays > 0 ? basic / workingDays : 0;
            double absentDeduction = paidAbsentDays * dailySalary;

            List<LateRecord> lateRecords = getLateRecordsWithMinutes(emp.getEmpCode(), start, end);
            double minuteRate = dailySalary / STANDARD_WORKING_HOURS_PER_DAY / 60;
            double lateDeduction = 0;
            for (int i = FREE_LATE_COUNT; i < lateRecords.size(); i++) {
                lateDeduction += lateRecords.get(i).lateMinutes * minuteRate;
            }

            double hourlyRate = dailySalary / STANDARD_WORKING_HOURS_PER_DAY;
            double hourLeavePenalty = hourLeaveHours * hourlyRate;

            double totalDeductionsActual = absentDeduction + lateDeduction + hourLeavePenalty;
            double grossSalary = basic + bonus;

            if(netSalary < 0) {
                netSalary = 0;
            }

            // Check if payroll already exists
            String checkSql = "SELECT COUNT(*) as count FROM payroll_details WHERE employee_id = ? AND start_date >= ? AND end_date <= ?";
            PreparedStatement checkPs = conn.prepareStatement(checkSql);
            checkPs.setString(1, emp.getEmpCode());
            checkPs.setDate(2, Date.valueOf(start));
            checkPs.setDate(3, Date.valueOf(end));
            ResultSet checkRs = checkPs.executeQuery();
            boolean exists = checkRs.next() && checkRs.getInt("count") > 0;

            if(exists) {
                Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                alert.setTitle("Payroll Exists");
                alert.setHeaderText("Payroll already generated for this period");
                alert.setContentText("Do you want to update the existing payroll?");

                if(alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                    String updateSql = "UPDATE payroll_details SET " +
                            "basic_salary = ?, bonus = ?, deductions = ?, leave_deduction = ?, " +
                            "gross_salary = ?, net_salary = ?, total_work_hours = ?, " +
                            "leave_days = ?, payroll_status = 'Paid', updated_at = CURRENT_TIMESTAMP " +
                            "WHERE employee_id = ? AND start_date >= ? AND end_date <= ?";

                    PreparedStatement ps = conn.prepareStatement(updateSql);
                    ps.setDouble(1, basic);
                    ps.setDouble(2, bonus);
                    ps.setDouble(3, totalDeductionsActual);
                    ps.setDouble(4, hourLeavePenalty);
                    ps.setDouble(5, grossSalary);
                    ps.setDouble(6, netSalary);
                    ps.setDouble(7, actualWorkHours);
                    ps.setInt(8, leaveDays);
                    ps.setString(9, emp.getEmpCode());
                    ps.setDate(10, Date.valueOf(start));
                    ps.setDate(11, Date.valueOf(end));
                    ps.executeUpdate();

                    updateStatusMessage("Payroll updated successfully for " + emp.getName(), "success");
                } else {
                    return;
                }
            } else {
                String insertSql = "INSERT INTO payroll_details(" +
                        "employee_id, start_date, end_date, " +
                        "basic_salary, bonus, deductions, leave_deduction, gross_salary, net_salary, " +
                        "total_work_hours, leave_days, payroll_status, created_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'Paid', CURRENT_TIMESTAMP)";

                PreparedStatement ps = conn.prepareStatement(insertSql);
                ps.setString(1, emp.getEmpCode());
                ps.setDate(2, Date.valueOf(start));
                ps.setDate(3, Date.valueOf(end));
                ps.setDouble(4, basic);
                ps.setDouble(5, bonus);
                ps.setDouble(6, totalDeductionsActual);
                ps.setDouble(7, hourLeavePenalty);
                ps.setDouble(8, grossSalary);
                ps.setDouble(9, netSalary);
                ps.setDouble(10, actualWorkHours);
                ps.setInt(11, leaveDays);
                ps.executeUpdate();

                updateStatusMessage("Payroll generated successfully for " + emp.getName(), "success");
            }

            filterByMonth();
            emp.setPayrollStatus("Paid");
            employeeTable.refresh();

            // Success alert
            Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
            successAlert.setTitle("Payroll Generated");
            successAlert.setHeaderText("✅ Payroll Generated Successfully");
            successAlert.setContentText(String.format(
                    "EMPLOYEE: %s (%s)\n" +
                            "PERIOD: %s to %s\n" +
                            "Working Days: %d\n" +
                            "\n" +
                            "Salary Details\n" +
                            "--------------\n" +
                            "Basic Salary     : %,.0f MMK\n" +
                            "Bonus            : %,.0f MMK\n" +
                            "Deductions       : %,.0f MMK\n" +
                            "  • Absent       : %,.0f MMK\n" +
                            "  • Late         : %,.0f MMK\n" +
                            "  • Hour Leave   : %,.0f MMK\n" +
                            "\n" +
                            "NET SALARY       : %,.0f MMK\n",
                    emp.getName(), emp.getEmpCode(),
                    start, end, workingDays,
                    basic, bonus, totalDeductionsActual,
                    absentDeduction, lateDeduction, hourLeavePenalty,
                    netSalary
            ));
            successAlert.showAndWait();

        } catch(Exception e) {
            e.printStackTrace();
            updateStatusMessage("Error generating payroll: " + e.getMessage(), "error");
        }
    }

    @FXML
    private void clear(ActionEvent event) {
        basicSalaryField.clear();
        bonusField.clear();
        deductionsField.clear();
        netSalaryField.clear();
        employeeTable.getSelectionModel().clearSelection();
        setCurrentMonth();
        filterByMonth();
        updateStatusMessage("Fields cleared. Select an employee to continue", "info");
    }

    private void updateStatusMessage(String message, String type) {
        String shortMsg = message.length() > 500 ? message.substring(0, 500) + "..." : message;
        statusLabel.setText(shortMsg);
        statusLabel.setTooltip(new Tooltip(message));

        switch(type) {
            case "error":
                statusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold; -fx-font-size: 11px;");
                break;
            case "success":
                statusLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold; -fx-font-size: 11px;");
                break;
            default:
                statusLabel.setStyle("-fx-text-fill: #3498db; -fx-font-weight: bold; -fx-font-size: 11px;");
                break;
        }
    }

    public static class Employee {
        private String empCode;
        private String name;
        private String role;
        private String departmentName;
        private double salary;
        private String payrollStatus;
        private LocalDate joinDate;

        public Employee(String empCode, String name, String role,
                        String departmentName, double salary, LocalDate joinDate) {
            this.empCode = empCode;
            this.name = name;
            this.role = role;
            this.departmentName = departmentName;
            this.salary = salary;
            this.payrollStatus = "Pending";
            this.joinDate = joinDate;
        }

        public String getEmpCode() { return empCode; }
        public String getName() { return name; }
        public String getRole() { return role; }
        public String getDepartmentName() { return departmentName; }
        public double getSalary() { return salary; }
        public String getPayrollStatus() { return payrollStatus; }
        public LocalDate getJoinDate() { return joinDate; }

        public void setPayrollStatus(String status) { this.payrollStatus = status; }
    }
}