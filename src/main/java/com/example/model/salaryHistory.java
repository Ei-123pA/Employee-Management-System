package com.example.model;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class salaryHistory implements Initializable {

    @FXML private TableView<SalaryHistoryPojo> tableView;
    @FXML private TableColumn<SalaryHistoryPojo, String> colEmployeeCode;
    @FXML private TableColumn<SalaryHistoryPojo, String> colEmployeeName;
    @FXML private TableColumn<SalaryHistoryPojo, Double> colBasicSalary;
    @FXML private TableColumn<SalaryHistoryPojo, Double> colBonus;
    @FXML private TableColumn<SalaryHistoryPojo, Double> colDeductions;
    @FXML private TableColumn<SalaryHistoryPojo, Double> colNetSalary;
    @FXML private TableColumn<SalaryHistoryPojo, String> colPayPeriod;
    @FXML private TableColumn<SalaryHistoryPojo, String> colStatus;

    @FXML private TextField txtSearch;
    @FXML private ComboBox<String> cmbMonth;
    @FXML private ComboBox<String> cmbYear;
    @FXML private Button btnFilter;
    @FXML private Button btnReset;
    @FXML private Label lblTotalAmount;
    @FXML private Label lblTotalEmployees;
    @FXML private Label lblTotalBasicSalary;
    @FXML private Label lblTotalBonus;
    @FXML private Label lblTotalDeductions;
    @FXML private Label lblTotalNetSalary;

    private final ObservableList<SalaryHistoryPojo> salaryList = FXCollections.observableArrayList();
    private String currentFilterMonth = "";
    private String currentFilterYear = "";
    private String currentSearchText = "";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupColumns();
        setupStatusCellFactory();
        setupComboBoxes();
        setupSearch();
        setupFilterButtons();

        // Initial load with default values
        loadData();
    }

    private void setupColumns() {
        colEmployeeCode.setCellValueFactory(new PropertyValueFactory<>("employeeCode"));
        colEmployeeName.setCellValueFactory(new PropertyValueFactory<>("employeeName"));
        colBasicSalary.setCellValueFactory(new PropertyValueFactory<>("basicSalary"));
        colBonus.setCellValueFactory(new PropertyValueFactory<>("bonus"));
        colDeductions.setCellValueFactory(new PropertyValueFactory<>("deductions"));
        colNetSalary.setCellValueFactory(new PropertyValueFactory<>("netSalary"));
        colPayPeriod.setCellValueFactory(new PropertyValueFactory<>("payPeriod"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        // Set alignment for number columns
        colBasicSalary.setStyle("-fx-alignment: CENTER_RIGHT;");
        colBonus.setStyle("-fx-alignment: CENTER_RIGHT;");
        colDeductions.setStyle("-fx-alignment: CENTER_RIGHT;");
        colNetSalary.setStyle("-fx-alignment: CENTER_RIGHT;");
        colPayPeriod.setStyle("-fx-alignment: CENTER;");
        colStatus.setStyle("-fx-alignment: CENTER;");
    }

    private void setupStatusCellFactory() {
        colStatus.setCellFactory(col -> new TableCell<SalaryHistoryPojo, String>() {
            private final Label statusLabel = new Label();
            {
                statusLabel.setAlignment(Pos.CENTER);
                statusLabel.setMaxWidth(Double.MAX_VALUE);
                statusLabel.setStyle("-fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold; -fx-font-size: 12px;");
                setGraphic(statusLabel);
            }

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                } else {
                    statusLabel.setText(status);
                    if ("Paid".equalsIgnoreCase(status)) {
                        statusLabel.setStyle("-fx-background-color: #D4EDDA; -fx-text-fill: #155724; -fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold;");
                    } else if ("Pending".equalsIgnoreCase(status)) {
                        statusLabel.setStyle("-fx-background-color: #FFF9C4; -fx-text-fill: #856404; -fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold;");
                    } else {
                        statusLabel.setStyle("-fx-background-color: #F8D7DA; -fx-text-fill: #721C24; -fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold;");
                    }
                    setGraphic(statusLabel);
                    setText(null);
                }
            }
        });
    }

    private void setupComboBoxes() {
        // Months
        String[] months = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};
        cmbMonth.getItems().addAll(months);

        // Years (last 3 years to next 1 year)
        int currentYear = LocalDate.now().getYear();
        for (int i = currentYear - 2; i <= currentYear + 1; i++) {
            cmbYear.getItems().add(String.valueOf(i));
        }

        // Set current month and year as default
        cmbMonth.setValue(months[LocalDate.now().getMonthValue() - 1]);
        cmbYear.setValue(String.valueOf(currentYear));
    }

    private void setupSearch() {
        txtSearch.textProperty().addListener((obs, old, newVal) -> {
            currentSearchText = newVal == null ? "" : newVal;
            applyFilters();
        });
    }

    private void setupFilterButtons() {
        btnFilter.setOnAction(e -> applyFilters());
        btnReset.setOnAction(e -> resetFilters());
    }

    private void applyFilters() {
        String month = cmbMonth.getValue();
        String year = cmbYear.getValue();

        if (month != null && year != null && !month.isEmpty() && !year.isEmpty()) {
            currentFilterMonth = month;
            currentFilterYear = year;
            loadData();
        }
    }

    private void resetFilters() {
        // Reset to current month and year
        String[] months = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};
        int currentYear = LocalDate.now().getYear();

        cmbMonth.setValue(months[LocalDate.now().getMonthValue() - 1]);
        cmbYear.setValue(String.valueOf(currentYear));
        txtSearch.clear();

        currentFilterMonth = cmbMonth.getValue();
        currentFilterYear = cmbYear.getValue();
        currentSearchText = "";

        loadData();
    }

    private void loadData() {
        salaryList.clear();

        // Check if filter values are valid
        if (currentFilterMonth == null || currentFilterMonth.isEmpty() ||
                currentFilterYear == null || currentFilterYear.isEmpty()) {
            // Set default values if empty
            String[] months = {"January", "February", "March", "April", "May", "June",
                    "July", "August", "September", "October", "November", "December"};
            currentFilterMonth = months[LocalDate.now().getMonthValue() - 1];
            currentFilterYear = String.valueOf(LocalDate.now().getYear());
        }

        String sql = """
            SELECT 
                pd.employee_id,
                r.fullname as employee_name,
                pd.basic_salary,
                pd.bonus,
                pd.deductions,
                pd.net_salary,
                DATE_FORMAT(pd.start_date, '%M %Y') as pay_period,
                pd.payroll_status as status
            FROM payroll_details pd
            JOIN employees e ON pd.employee_id = e.emp_code
            JOIN register r ON e.reg_id = r.id
            WHERE MONTH(pd.start_date) = ? AND YEAR(pd.start_date) = ?
            ORDER BY pd.start_date DESC, r.fullname
        """;

        int month = getMonthNumber(currentFilterMonth);
        int year;

        try {
            year = Integer.parseInt(currentFilterYear);
        } catch (NumberFormatException e) {
            // If parsing fails, use current year
            year = LocalDate.now().getYear();
        }

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, month);
            ps.setInt(2, year);
            ResultSet rs = ps.executeQuery();

            double totalNetSalary = 0;
            double totalBasicSalary = 0;
            double totalBonus = 0;
            double totalDeductions = 0;
            int employeeCount = 0;

            while (rs.next()) {
                String employeeCode = rs.getString("employee_id");
                String employeeName = rs.getString("employee_name");
                String payPeriod = rs.getString("pay_period");
                String status = rs.getString("status");
                if (status == null) status = "Pending";

                // Apply search filter
                if (!currentSearchText.isEmpty()) {
                    if (!employeeCode.toLowerCase().contains(currentSearchText.toLowerCase()) &&
                            !employeeName.toLowerCase().contains(currentSearchText.toLowerCase())) {
                        continue;
                    }
                }

                double basicSalary = rs.getDouble("basic_salary");
                double bonus = rs.getDouble("bonus");
                double deductions = rs.getDouble("deductions");
                double netSalary = rs.getDouble("net_salary");

                totalBasicSalary += basicSalary;
                totalBonus += bonus;
                totalDeductions += deductions;
                totalNetSalary += netSalary;
                employeeCount++;

                salaryList.add(new SalaryHistoryPojo(
                        employeeCode,
                        employeeName,
                        basicSalary,
                        bonus,
                        deductions,
                        netSalary,
                        payPeriod,
                        status
                ));
            }

            tableView.setItems(salaryList);

            // Update summary
            lblTotalEmployees.setText(String.valueOf(employeeCount));
            lblTotalBasicSalary.setText(formatCurrency(totalBasicSalary));
            lblTotalBonus.setText(formatCurrency(totalBonus));
            lblTotalDeductions.setText(formatCurrency(totalDeductions));
            lblTotalNetSalary.setText(formatCurrency(totalNetSalary));
            lblTotalAmount.setText("Total: " + formatCurrency(totalNetSalary));

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Failed to load salary data: " + e.getMessage());
        }
    }

    private int getMonthNumber(String monthName) {
        if (monthName == null || monthName.isEmpty()) {
            return LocalDate.now().getMonthValue();
        }
        String[] months = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};
        for (int i = 0; i < months.length; i++) {
            if (months[i].equalsIgnoreCase(monthName)) {
                return i + 1;
            }
        }
        return LocalDate.now().getMonthValue();
    }

    private String formatCurrency(double amount) {
        return String.format("%,.0f MMK", amount);
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Inner class for Salary History Data
    public static class SalaryHistoryPojo {
        private String employeeCode;
        private String employeeName;
        private double basicSalary;
        private double bonus;
        private double deductions;
        private double netSalary;
        private String payPeriod;
        private String status;

        public SalaryHistoryPojo(String employeeCode, String employeeName,
                                 double basicSalary, double bonus, double deductions,
                                 double netSalary, String payPeriod, String status) {
            this.employeeCode = employeeCode;
            this.employeeName = employeeName;
            this.basicSalary = basicSalary;
            this.bonus = bonus;
            this.deductions = deductions;
            this.netSalary = netSalary;
            this.payPeriod = payPeriod;
            this.status = status;
        }

        public String getEmployeeCode() { return employeeCode; }
        public String getEmployeeName() { return employeeName; }
        public double getBasicSalary() { return basicSalary; }
        public double getBonus() { return bonus; }
        public double getDeductions() { return deductions; }
        public double getNetSalary() { return netSalary; }
        public String getPayPeriod() { return payPeriod; }
        public String getStatus() { return status; }
    }
}