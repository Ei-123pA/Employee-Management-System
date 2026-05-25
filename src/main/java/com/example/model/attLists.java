package com.example.model;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.XYChart;
import javafx.scene.chart.StackedAreaChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class attLists {

    @FXML
    private TableView<attPojo> tableView;
    @FXML
    private TableColumn<attPojo, String> empId;
    @FXML
    private TableColumn<attPojo, String> name;
    @FXML
    private TableColumn<attPojo, String> colDate;
    @FXML
    private TableColumn<attPojo, String> chkIn;
    @FXML
    private TableColumn<attPojo, String> chkOut;
    @FXML
    private TableColumn<attPojo, String> status;
    @FXML
    private ComboBox<String> cmbEmployee;
    @FXML
    private DatePicker dateSearch;
    @FXML
    private Button btnSearch;
    @FXML
    private Label lblRecordCount;
    @FXML
    private StackedAreaChart<String, Number> wavyChart;

    private ObservableList<attPojo> masterList = FXCollections.observableArrayList();
    private ObservableList<String> employeeList = FXCollections.observableArrayList();
    private User currentUser;
    private String selectedEmployeeCode = null;

    @FXML
    public void initialize() {
        System.out.println("attLists initialize called");

        setupTable();
        loadEmployees();
        setupSearchButton();
        setupEmployeeSelection();

        // ✅ Set default date to today
        dateSearch.setValue(LocalDate.now());

        // ✅ Load initial data when page loads
        loadAttendanceData();

        // ✅ Update graph when page loads
        updateGraph();
    }

    public void setUser(User user) {
        this.currentUser = user;
        System.out.println("attLists setUser called: " + (user != null ? user.getUsername() : "null"));
        Platform.runLater(() -> {
            if (currentUser != null && currentUser.getRole().equals("Admin")) {
                loadEmployees();
                loadAttendanceData();
                updateGraph();
            }
        });
    }

    private void setupTable() {
        empId.setCellValueFactory(new PropertyValueFactory<>("empId"));
        name.setCellValueFactory(new PropertyValueFactory<>("name"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        chkIn.setCellValueFactory(new PropertyValueFactory<>("checkIn"));
        chkOut.setCellValueFactory(new PropertyValueFactory<>("checkOut"));
        status.setCellValueFactory(new PropertyValueFactory<>("status"));

        // Status cell with color
        status.setCellFactory(col -> new TableCell<attPojo, String>() {
            private final Circle circle = new Circle(6);

            @Override
            protected void updateItem(String statusText, boolean empty) {
                super.updateItem(statusText, empty);
                if (empty || statusText == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    String displayStatus = statusText;
                    if (statusText.contains("Paid Leave")) {
                        circle.setFill(Color.web("#6f1778"));
                        displayStatus = displayStatus.replace("Paid Leave", "💰 Paid Leave");
                    } else if (statusText.contains("Hour Leave")) {
                        circle.setFill(Color.web("#f39c12"));
                        displayStatus = displayStatus.replace("Hour Leave", "⏰ Hour Leave");
                    } else if (statusText.contains("Present")) {
                        circle.setFill(Color.web("#27ae60"));
                    } else if (statusText.contains("Late")) {
                        circle.setFill(Color.web("#f39c12"));
                    } else if (statusText.contains("Absent")) {
                        circle.setFill(Color.web("#e74c3c"));
                    } else {
                        circle.setFill(Color.web("#95a5a6"));
                    }

                    Label label = new Label(displayStatus);
                    label.setStyle("-fx-font-weight: bold; -fx-text-fill: " +
                            (displayStatus.contains("Paid Leave") ? "#6f1778" :
                                    displayStatus.contains("Hour Leave") ? "#f39c12" :
                                            displayStatus.contains("Present") ? "#27ae60" :
                                                    displayStatus.contains("Late") ? "#f39c12" :
                                                            displayStatus.contains("Absent") ? "#e74c3c" : "#95a5a6"));

                    HBox box = new HBox(6, circle, label);
                    box.setAlignment(Pos.CENTER);
                    setGraphic(box);
                    setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                }
            }
        });

        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void loadEmployees() {
        String sql = """
            SELECT e.emp_code, r.fullname 
            FROM employees e 
            JOIN register r ON e.reg_id = r.id 
            ORDER BY r.fullname
            """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            employeeList.clear();
            employeeList.add("-- All Employees --");

            while (rs.next()) {
                employeeList.add(rs.getString("emp_code") + " - " + rs.getString("fullname"));
            }

            cmbEmployee.setItems(employeeList);
            cmbEmployee.getSelectionModel().select(0);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void setupEmployeeSelection() {
        cmbEmployee.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.equals("-- All Employees --")) {
                selectedEmployeeCode = newVal.split(" - ")[0];
                System.out.println("Selected employee: " + selectedEmployeeCode);
            } else {
                selectedEmployeeCode = null;
                System.out.println("Showing all employees");
            }
            loadAttendanceData();
            updateGraph();
        });
    }

    private void setupSearchButton() {
        btnSearch.setOnAction(e -> {
            System.out.println("Search button clicked");
            loadAttendanceData();
            updateGraph();
        });
    }

    private void loadAttendanceData() {
        masterList.clear();

        LocalDate selectedDate = dateSearch.getValue();
        if (selectedDate == null) {
            selectedDate = LocalDate.now();
        }

        System.out.println("Loading attendance for date: " + selectedDate);
        System.out.println("Selected employee: " + selectedEmployeeCode);

        StringBuilder sql = new StringBuilder("""
            SELECT 
                a.emp_id,
                r.fullname,
                a.attendance_date,
                a.time_in,
                a.time_out,
                a.status
            FROM attendance a
            JOIN employees e ON a.emp_id = e.emp_code
            JOIN register r ON e.reg_id = r.id
            WHERE a.attendance_date = ?
            """);

        if (selectedEmployeeCode != null && !selectedEmployeeCode.isEmpty()) {
            sql.append(" AND e.emp_code = ?");
        }

        sql.append(" ORDER BY r.fullname, a.attendance_date DESC");

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            ps.setDate(1, Date.valueOf(selectedDate));

            if (selectedEmployeeCode != null && !selectedEmployeeCode.isEmpty()) {
                ps.setString(2, selectedEmployeeCode);
            }

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Time timeInSql = rs.getTime("time_in");
                Time timeOutSql = rs.getTime("time_out");

                String timeIn = (timeInSql != null) ?
                        timeInSql.toLocalTime().format(DateTimeFormatter.ofPattern("h:mm a")) : "--:--";
                String timeOut = (timeOutSql != null) ?
                        timeOutSql.toLocalTime().format(DateTimeFormatter.ofPattern("h:mm a")) : "--:--";
                String statusText = rs.getString("status");
                if (statusText == null) statusText = "Absent";

                masterList.add(new attPojo(
                        rs.getString("emp_id"),
                        rs.getString("fullname"),
                        rs.getDate("attendance_date").toString(),
                        timeIn,
                        timeOut,
                        statusText
                ));
            }

            tableView.setItems(masterList);
            lblRecordCount.setText(masterList.size() + " record(s) found");
            System.out.println("Loaded " + masterList.size() + " records");

        } catch (SQLException e) {
            e.printStackTrace();
            lblRecordCount.setText("Error loading data: " + e.getMessage());
        }
    }

    private void updateGraph() {
        wavyChart.getData().clear();

        System.out.println("updateGraph called, selectedEmployeeCode: " + selectedEmployeeCode);

        if (selectedEmployeeCode == null || selectedEmployeeCode.isEmpty()) {
            System.out.println("No employee selected, cannot show graph");
            // Show message in chart
            XYChart.Series<String, Number> emptySeries = new XYChart.Series<>();
            emptySeries.setName("Please select an employee");
            wavyChart.getData().add(emptySeries);
            return;
        }

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(selectedEmployeeCode + " - Working Hours (Last 7 Days)");

        LocalDate endDate = dateSearch.getValue();
        if (endDate == null) {
            endDate = LocalDate.now();
        }
        LocalDate startDate = endDate.minusDays(6);

        System.out.println("Graph date range: " + startDate + " to " + endDate);

        String sql = "SELECT attendance_date, total_hours FROM attendance WHERE emp_id = ? AND attendance_date BETWEEN ? AND ? ORDER BY attendance_date";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, selectedEmployeeCode);
            ps.setDate(2, Date.valueOf(startDate));
            ps.setDate(3, Date.valueOf(endDate));
            ResultSet rs = ps.executeQuery();

            boolean hasData = false;
            while (rs.next()) {
                hasData = true;
                String date = rs.getDate("attendance_date").toString();
                double hours = rs.getDouble("total_hours");
                series.getData().add(new XYChart.Data<>(date, hours));
                System.out.println("Added graph data: " + date + " = " + hours + " hours");
            }

            if (!hasData) {
                series.setName(selectedEmployeeCode + " - No data for selected period");
            }

            wavyChart.getData().add(series);

        } catch (SQLException e) {
            e.printStackTrace();
            XYChart.Series<String, Number> errorSeries = new XYChart.Series<>();
            errorSeries.setName("Error loading data: " + e.getMessage());
            wavyChart.getData().add(errorSeries);
        }
    }
}