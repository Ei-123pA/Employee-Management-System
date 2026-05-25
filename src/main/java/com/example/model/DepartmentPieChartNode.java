package com.example.model;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class DepartmentPieChartNode {

    private VBox container;
    private PieChart pieChart;
    private VBox detailsBox;
    private Label selectedDeptLabel;
    private Label rolesCountLabel;
    private Label employeesCountLabel;
    private VBox employeeListBox;

    // Data maps using actual database schema
    private Map<String, Integer> deptEmployeeCount = new HashMap<>();
    private Map<String, Integer> deptRoleCount = new HashMap<>();
    private Map<String, ObservableList<String[]>> deptEmployeesMap = new HashMap<>(); // [emp_code, full_name]

    public Node getNode() {
        if (container == null) {
            createNode();
        }
        return container;
    }

    private void createNode() {
        container = new VBox(15);
        container.setStyle("-fx-background-color: white; -fx-background-radius: 15; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 10, 0, 0, 2);");
        container.setPadding(new Insets(20));

        Label titleLabel = new Label("🏢 Department Overview");
        titleLabel.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        HBox contentBox = new HBox(20);
        contentBox.setAlignment(Pos.CENTER);

        // Load data from REAL database (using your actual schema)
        loadDepartmentDataFromDB();

        // Create Pie Chart
        pieChart = new PieChart();
        pieChart.setTitle("Employees by Department");
        pieChart.setLegendVisible(true);
        pieChart.setLabelLineLength(10);
        pieChart.setStartAngle(90);
        pieChart.setPrefSize(350, 350);
        pieChart.setStyle("-fx-font-size: 12px;");

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        for (Map.Entry<String, Integer> entry : deptEmployeeCount.entrySet()) {
            if (entry.getValue() > 0) {
                PieChart.Data data = new PieChart.Data(entry.getKey() + " (" + entry.getValue() + ")", entry.getValue());
                pieData.add(data);
            }
        }

        if (pieData.isEmpty()) {
            pieChart.setData(FXCollections.observableArrayList());
            pieChart.setTitle("No Departments Found");
        } else {
            pieChart.setData(pieData);
        }

        // Colorful slices with click events
        String[] colors = {"#9b59b6", "#3498db", "#e74c3c", "#2ecc71", "#f39c12", "#1abc9c", "#e67e22", "#95a5a6"};
        int colorIndex = 0;
        for (PieChart.Data data : pieChart.getData()) {
            String color = colors[colorIndex % colors.length];
            String deptName = data.getName().split(" \\(")[0];

            Platform.runLater(() -> {
                data.getNode().setStyle("-fx-pie-color: " + color + ";");
                Tooltip tooltip = new Tooltip(deptName + " - " + data.getNode().getUserData());
                Tooltip.install(data.getNode(), tooltip);
            });

            data.getNode().setOnMouseClicked(e -> showDepartmentDetails(deptName));
            colorIndex++;
        }

        // Details Panel
        detailsBox = new VBox(12);
        detailsBox.setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 12; -fx-padding: 15;");
        detailsBox.setPrefWidth(320);

        selectedDeptLabel = new Label("👆 Click on a department");
        selectedDeptLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #9b59b6;");

        HBox statsBox = new HBox(15);
        statsBox.setAlignment(Pos.CENTER);

        // Roles box
        VBox rolesBox = new VBox(5);
        rolesBox.setAlignment(Pos.CENTER);
        rolesBox.setStyle("-fx-background-color: #e8f4f8; -fx-background-radius: 10; -fx-padding: 10;");
        Label rolesIcon = new Label("👔");
        rolesIcon.setStyle("-fx-font-size: 24;");
        rolesCountLabel = new Label("0");
        rolesCountLabel.setStyle("-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #3498db;");
        Label rolesText = new Label("Roles");
        rolesText.setStyle("-fx-font-size: 11; -fx-text-fill: #555;");
        rolesBox.getChildren().addAll(rolesIcon, rolesCountLabel, rolesText);

        // Employees box
        VBox employeesBox = new VBox(5);
        employeesBox.setAlignment(Pos.CENTER);
        employeesBox.setStyle("-fx-background-color: #e8f4e8; -fx-background-radius: 10; -fx-padding: 10;");
        Label empIcon = new Label("👥");
        empIcon.setStyle("-fx-font-size: 24;");
        employeesCountLabel = new Label("0");
        employeesCountLabel.setStyle("-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #2ecc71;");
        Label empText = new Label("Employees");
        empText.setStyle("-fx-font-size: 11; -fx-text-fill: #555;");
        employeesBox.getChildren().addAll(empIcon, employeesCountLabel, empText);

        statsBox.getChildren().addAll(rolesBox, employeesBox);

        Label employeeListTitle = new Label("📋 Employee List");
        employeeListTitle.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #555;");

        employeeListBox = new VBox(8);
        employeeListBox.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 10;");

        ScrollPane employeeScroll = new ScrollPane(employeeListBox);
        employeeScroll.setFitToWidth(true);
        employeeScroll.setPrefHeight(200);
        employeeScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        employeeScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        employeeScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        detailsBox.getChildren().addAll(selectedDeptLabel, statsBox, employeeListTitle, employeeScroll);
        contentBox.getChildren().addAll(pieChart, detailsBox);
        container.getChildren().addAll(titleLabel, contentBox);
    }

    private void loadDepartmentDataFromDB() {
        deptEmployeeCount.clear();
        deptRoleCount.clear();
        deptEmployeesMap.clear();

        // Using your actual table names: departments, employees, roles, register
        // departments table: department_id, department_name
        // employees table: emp_code, department_id (fk_departments), status
        // roles table: role_id, department, rolename
        // register table: id, fullname

        // Query 1: Employee count per department (active employees only)
        String empCountSql =
                "SELECT d.department_name, COUNT(e.emp_code) as emp_count " +
                        "FROM departments d " +
                        "LEFT JOIN employees e ON d.department_id = e.department_id AND (e.status = 'Active' OR e.status IS NULL) " +
                        "GROUP BY d.department_id, d.department_name";

        // Query 2: Role count per department (from roles table)
        String roleCountSql =
                "SELECT d.department_name, COUNT(r.role_id) as role_count " +
                        "FROM departments d " +
                        "LEFT JOIN roles r ON d.department_name = r.department " +
                        "GROUP BY d.department_id, d.department_name";

        // Query 3: Employee list per department (with name from register table)
        String empListSql =
                "SELECT e.emp_code, r.fullname " +
                        "FROM employees e " +
                        "JOIN register r ON e.reg_id = r.id " +
                        "WHERE e.department_id = ? AND (e.status = 'Active' OR e.status IS NULL)";

        // Query 4: Department list
        String deptSql = "SELECT department_id, department_name FROM departments";

        try (Connection con = dbconnection.getConnection()) {

            // Get employee counts
            try (PreparedStatement ps = con.prepareStatement(empCountSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String deptName = rs.getString("department_name");
                    int count = rs.getInt("emp_count");
                    deptEmployeeCount.put(deptName, count);
                    System.out.println("Dept: " + deptName + " has " + count + " employees");
                }
            }

            // Get role counts
            try (PreparedStatement ps = con.prepareStatement(roleCountSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String deptName = rs.getString("department_name");
                    int count = rs.getInt("role_count");
                    deptRoleCount.put(deptName, count);
                    System.out.println("Dept: " + deptName + " has " + count + " roles");
                }
            }

            // Get department list and employee mapping
            try (PreparedStatement ps = con.prepareStatement(deptSql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    int deptId = rs.getInt("department_id");
                    String deptName = rs.getString("department_name");
                    ObservableList<String[]> employees = FXCollections.observableArrayList();

                    try (PreparedStatement empPs = con.prepareStatement(empListSql)) {
                        empPs.setInt(1, deptId);
                        try (ResultSet empRs = empPs.executeQuery()) {
                            while (empRs.next()) {
                                String empCode = empRs.getString("emp_code");
                                String fullName = empRs.getString("fullname");
                                employees.add(new String[]{empCode, fullName});
                            }
                        }
                    }
                    deptEmployeesMap.put(deptName, employees);
                }
            }

            System.out.println("Department data loaded: " + deptEmployeeCount.size() + " departments");

        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("Error loading department data: " + e.getMessage());
        }
    }

    private void showDepartmentDetails(String departmentName) {
        Platform.runLater(() -> {
            selectedDeptLabel.setText("📌 " + departmentName);

            int roles = deptRoleCount.getOrDefault(departmentName, 0);
            int employees = deptEmployeeCount.getOrDefault(departmentName, 0);

            rolesCountLabel.setText(String.valueOf(roles));
            employeesCountLabel.setText(String.valueOf(employees));

            employeeListBox.getChildren().clear();

            ObservableList<String[]> employeesList = deptEmployeesMap.getOrDefault(departmentName, FXCollections.observableArrayList());

            if (employeesList.isEmpty()) {
                Label emptyLabel = new Label("No active employees in this department");
                emptyLabel.setStyle("-fx-text-fill: #999; -fx-font-style: italic; -fx-padding: 10;");
                employeeListBox.getChildren().add(emptyLabel);
            } else {
                for (String[] emp : employeesList) {
                    HBox empRow = new HBox(10);
                    empRow.setAlignment(Pos.CENTER_LEFT);
                    empRow.setStyle("-fx-background-color: #f8f9fa; -fx-padding: 8; -fx-background-radius: 8;");
                    empRow.setPrefHeight(35);

                    Label iconLabel = new Label("👤");
                    iconLabel.setStyle("-fx-font-size: 14;");

                    Label codeLabel = new Label(emp[0]);
                    codeLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #666; -fx-font-weight: bold;");
                    codeLabel.setPrefWidth(70);

                    Label nameLabel = new Label(emp[1]);
                    nameLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #333;");

                    Region spacer = new Region();
                    HBox.setHgrow(spacer, Priority.ALWAYS);

                    Label statusLabel = new Label("● Active");
                    statusLabel.setStyle("-fx-text-fill: #2ecc71; -fx-font-size: 11; -fx-font-weight: bold;");

                    empRow.getChildren().addAll(iconLabel, codeLabel, nameLabel, spacer, statusLabel);
                    employeeListBox.getChildren().add(empRow);
                }
            }
        });
    }

    public void refreshData() {
        loadDepartmentDataFromDB();

        Platform.runLater(() -> {
            if (pieChart != null) {
                ObservableList<PieChart.Data> newData = FXCollections.observableArrayList();
                for (Map.Entry<String, Integer> entry : deptEmployeeCount.entrySet()) {
                    if (entry.getValue() > 0) {
                        newData.add(new PieChart.Data(entry.getKey() + " (" + entry.getValue() + ")", entry.getValue()));
                    }
                }
                pieChart.setData(newData);

                String[] colors = {"#9b59b6", "#3498db", "#e74c3c", "#2ecc71", "#f39c12", "#1abc9c", "#e67e22", "#95a5a6"};
                int idx = 0;
                for (PieChart.Data data : pieChart.getData()) {
                    String color = colors[idx % colors.length];
                    String deptName = data.getName().split(" \\(")[0];
                    data.getNode().setStyle("-fx-pie-color: " + color + ";");
                    data.getNode().setOnMouseClicked(e -> showDepartmentDetails(deptName));
                    idx++;
                }
            }
        });
    }
}