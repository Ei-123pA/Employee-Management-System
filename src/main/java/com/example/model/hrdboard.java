package com.example.model;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Modality;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;

public class hrdboard implements Initializable {

    @FXML private VBox dash;
    @FXML private HBox profileBox;
    @FXML private ImageView hrImageView;
    @FXML private Label hrNameLabel;
    @FXML private Label hrRoleLabel;
    @FXML private Label greetingLabel;
    @FXML private Label dateLabel;
    @FXML private TableView<LeaveRequest> pendingLeaveTable;
    @FXML private Button homeIconBtn;
    @FXML private Label dashboardLabel;
    @FXML private Button btnLogout;
    @FXML private Label workReportCount;
    @FXML private Label deptCount;
    @FXML private Label roleCount;
    @FXML private Label reportCount;

    // Sidebar menu buttons
    @FXML private Button btnEmployee;
    @FXML private Button btnAttendance;
    @FXML private Button btnReports;
    @FXML private Button btnPayroll;
    @FXML private Button btnTerminated;

    // Icon buttons
    @FXML private Button iconEmployee;
    @FXML private Button iconAttendance;
    @FXML private Button iconReports;
    @FXML private Button iconPayroll;
    @FXML private Button iconTerminated;

    // Reports sub-buttons container
    private HBox reportButtonBar;
    private Button workReportBtn, leaveReportBtn, hourLeaveReportBtn;
    private VBox reportsContainer;
    private HBox overviewContainer;
    private TableView<EmployeeInfo> employeeTableView;

    // Active menu tracking
    private Button activeMenu = null;
    private Button activeIcon = null;

    private User currentUser;
    private URL fxmlLocation;
    private String currentDepartment = "";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        System.out.println("HR Dashboard initialized");
        this.fxmlLocation = location;

        setupTable();
        setupProfileClick();
        updateDateAndGreeting();
        setupHomeAndDashboardButtons();
        setupSidebarStyles();
        createReportButtons();

        setupGreetingUpdater();
        loadDepartmentOverview();
    }

    public void setUser(User user) {
        this.currentUser = user;
        updateUI();
        loadCardBoxData();
        loadPendingLeaveRequests();
        updateDateAndGreeting();

        if (currentUser != null && (currentUser.getProfileImageBytes() == null || currentUser.getProfileImageBytes().length == 0)) {
            loadProfileImageFromDatabase();
        }
    }

    // ==================== GREETING BASED ON TIME ====================

    private void updateDateAndGreeting() {
        if (dateLabel != null) {
            dateLabel.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")));
        }
        updateGreeting();
    }

    private void updateGreeting() {
        if (greetingLabel != null && currentUser != null) {
            LocalTime now = LocalTime.now();
            String greeting;

            if (now.isBefore(LocalTime.NOON)) {
                greeting = "Good Morning";
            } else if (now.isBefore(LocalTime.of(17, 0))) {
                greeting = "Good Afternoon";
            } else {
                greeting = "Good Evening";
            }

            greetingLabel.setText(greeting + " " + currentUser.getDisplayName());
            greetingLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        }
    }

    private void setupGreetingUpdater() {
        Thread greetingThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(60000);
                    Platform.runLater(() -> updateGreeting());
                } catch (InterruptedException e) {
                    break;
                }
            }
        });
        greetingThread.setDaemon(true);
        greetingThread.start();
    }

    // ==================== DEPARTMENT OVERVIEW WITH PIE CHART AND TABLE SIDE BY SIDE ====================

    private void loadDepartmentOverview() {
        int insertIndex = -1;
        for (int i = 0; i < dash.getChildren().size(); i++) {
            Node node = dash.getChildren().get(i);
            if (node instanceof TableView) {
                insertIndex = i + 1;
                break;
            }
        }

        Map<String, Integer> deptCounts = new HashMap<>();
        Map<String, String> deptIds = new HashMap<>();

        String sql = """
            SELECT d.department_id, d.department_name, COUNT(e.emp_code) as emp_count
            FROM departments d
            LEFT JOIN employees e ON d.department_id = e.department_id
            WHERE e.emp_code IS NULL OR e.emp_code NOT IN (SELECT emp_code FROM resign)
            GROUP BY d.department_id, d.department_name
            ORDER BY emp_count DESC
        """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String deptId = rs.getString("department_id");
                String deptName = rs.getString("department_name");
                int count = rs.getInt("emp_count");
                deptCounts.put(deptName, count);
                deptIds.put(deptName, deptId);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Create main container for side-by-side layout
        overviewContainer = new HBox(30);
        overviewContainer.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-padding: 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 10, 0, 0, 2);");
        overviewContainer.setAlignment(Pos.CENTER);

        // ===== LEFT SIDE: PIE CHART =====
        VBox pieChartBox = new VBox(10);
        pieChartBox.setAlignment(Pos.CENTER);
        pieChartBox.setPrefWidth(400);

        PieChart pieChart = new PieChart();
        pieChart.setTitle("Employee Distribution by Department");
        pieChart.setLegendVisible(true);
        pieChart.setLabelsVisible(true);
        pieChart.setStyle("-fx-font-size: 12px; -fx-cursor: hand;");
        pieChart.setPrefSize(450, 450);

        ObservableList<PieChart.Data> pieChartData = FXCollections.observableArrayList();
        final Map<String, String> finalDeptIds = deptIds;

        for (Map.Entry<String, Integer> entry : deptCounts.entrySet()) {
            if (entry.getValue() > 0) {
                PieChart.Data data = new PieChart.Data(entry.getKey() + " (" + entry.getValue() + ")", entry.getValue());
                pieChartData.add(data);
            }
        }

        if (pieChartData.isEmpty()) {
            pieChartData.add(new PieChart.Data("No Data", 1));
        }

        pieChart.setData(pieChartData);

        final String[] colors = {
                "#3498DB", "#2ECC71", "#9B59B6", "#E74C3C",
                "#F39C12", "#1ABC9C", "#E67E22", "#34495E",
                "#16A085", "#27AE60", "#2980B9", "#8E44AD"
        };

        int colorIndex = 0;
        for (PieChart.Data data : pieChartData) {
            String color = colors[colorIndex % colors.length];
            data.getNode().setStyle("-fx-pie-color: " + color + ";");

            String deptName = data.getName().split(" \\(")[0];
            data.getNode().setOnMouseClicked(event -> {
                currentDepartment = deptName;
                loadEmployeesByDepartment(deptName, finalDeptIds.get(deptName));
            });

            data.getNode().setOnMouseEntered(e -> {
                data.getNode().setStyle("-fx-pie-color: " + color + "; -fx-scale-x: 1.05; -fx-scale-y: 1.05;");
                data.getNode().setScaleX(1.05);
                data.getNode().setScaleY(1.05);
            });
            data.getNode().setOnMouseExited(e -> {
                data.getNode().setStyle("-fx-pie-color: " + color + ";");
                data.getNode().setScaleX(1.0);
                data.getNode().setScaleY(1.0);
            });

            colorIndex++;
        }



        Label clickHint = new Label("💡 Click on any department slice to view employees");
        clickHint.setStyle("-fx-font-size: 11px; -fx-text-fill: #7f8c8d; -fx-font-style: italic;");

        pieChartBox.getChildren().addAll( pieChart, clickHint);

        // ===== RIGHT SIDE: EMPLOYEE TABLE =====
        VBox tableBox = new VBox(10);
        tableBox.setAlignment(Pos.TOP_CENTER);
        tableBox.setPrefWidth(700);
        HBox.setHgrow(tableBox, Priority.ALWAYS);

        Label tableTitle = new Label("👥 Active Employees");
        tableTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        employeeTableView = new TableView<>();
        employeeTableView.setStyle("-fx-background-color: white; -fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        employeeTableView.setPrefHeight(400);

        TableColumn<EmployeeInfo, String> empCodeCol = new TableColumn<>("Employee Code");
        empCodeCol.setPrefWidth(120);
        empCodeCol.setCellValueFactory(new PropertyValueFactory<>("empCode"));

        TableColumn<EmployeeInfo, String> empNameCol = new TableColumn<>("Full Name");
        empNameCol.setPrefWidth(200);
        empNameCol.setCellValueFactory(new PropertyValueFactory<>("fullName"));

        TableColumn<EmployeeInfo, String> empEmailCol = new TableColumn<>("Email");
        empEmailCol.setPrefWidth(220);
        empEmailCol.setCellValueFactory(new PropertyValueFactory<>("email"));

        TableColumn<EmployeeInfo, String> empRoleCol = new TableColumn<>("Role");
        empRoleCol.setPrefWidth(150);
        empRoleCol.setCellValueFactory(new PropertyValueFactory<>("role"));

        TableColumn<EmployeeInfo, String> joinDateCol = new TableColumn<>("Join Date");
        joinDateCol.setPrefWidth(120);
        joinDateCol.setCellValueFactory(new PropertyValueFactory<>("joinDate"));

        employeeTableView.getColumns().addAll(empCodeCol, empNameCol, empEmailCol, empRoleCol, joinDateCol);

        // Set alternating row colors
        employeeTableView.setRowFactory(tv -> new TableRow<EmployeeInfo>() {
            @Override
            protected void updateItem(EmployeeInfo item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                } else {
                    if (getIndex() % 2 == 0) {
                        setStyle("-fx-background-color: #F5F5F5;");
                    } else {
                        setStyle("-fx-background-color: white;");
                    }
                }
            }
        });

        ScrollPane tableScrollPane = new ScrollPane(employeeTableView);
        tableScrollPane.setFitToWidth(true);
        tableScrollPane.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");

        Label defaultMsg = new Label("👆 Click on a department slice to view employees");
        defaultMsg.setStyle("-fx-font-size: 14px; -fx-text-fill: #7f8c8d; -fx-padding: 20;");
        defaultMsg.setAlignment(Pos.CENTER);

        tableBox.getChildren().addAll(tableTitle, tableScrollPane);

        // Show default message initially
        employeeTableView.setPlaceholder(defaultMsg);

        overviewContainer.getChildren().addAll(pieChartBox, tableBox);

        if (insertIndex >= 0 && insertIndex <= dash.getChildren().size()) {
            dash.getChildren().add(insertIndex, overviewContainer);
        } else {
            dash.getChildren().add(overviewContainer);
        }
    }

    private void loadEmployeesByDepartment(String deptName, String deptId) {
        if (employeeTableView == null) return;

        ObservableList<EmployeeInfo> employees = FXCollections.observableArrayList();

        String empSql = """
            SELECT e.emp_code, r.fullname, r.email, ro.rolename, e.start_date
            FROM employees e
            JOIN register r ON e.reg_id = r.id
            JOIN roles ro ON e.role_id = ro.role_id
            WHERE e.department_id = ?
            AND e.emp_code NOT IN (SELECT emp_code FROM resign)
            ORDER BY r.fullname
        """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(empSql)) {
            ps.setString(1, deptId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                employees.add(new EmployeeInfo(
                        rs.getString("emp_code"),
                        rs.getString("fullname"),
                        rs.getString("email"),
                        rs.getString("rolename"),
                        rs.getDate("start_date") != null ? rs.getDate("start_date").toLocalDate().toString() : "N/A"
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        employeeTableView.setItems(employees);

        // Update table title to show department name
        Label tableTitle = new Label("👥 Active Employees in " + deptName + " (" + employees.size() + " employees)");
        tableTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #27ae60;");

        // Replace the title in the tableBox
        if (overviewContainer != null && overviewContainer.getChildren().size() > 1) {
            VBox tableBox = (VBox) overviewContainer.getChildren().get(1);
            if (tableBox.getChildren().size() > 0) {
                tableBox.getChildren().set(0, tableTitle);
            }
        }
    }

    // ==================== SIDEBAR STYLES ====================

    private void setupSidebarStyles() {
        Button[] textMenuButtons = {btnEmployee, btnAttendance, btnReports, btnPayroll, btnTerminated};

        for (Button btn : textMenuButtons) {
            if (btn != null) {
                btn.getStyleClass().add("sidebar-menu-btn");
                btn.setAlignment(Pos.CENTER_LEFT);

                btn.setOnMouseEntered(e -> {
                    if (btn != activeMenu) {
                        btn.setStyle("-fx-background-color: rgba(255, 255, 255, 0.25); " +
                                "-fx-text-fill: white; " +
                                "-fx-font-weight: bold; " +
                                "-fx-alignment: CENTER_LEFT; " +
                                "-fx-font-size: 14px;");
                    }
                });
                btn.setOnMouseExited(e -> {
                    if (btn != activeMenu) {
                        btn.setStyle("-fx-background-color: transparent; " +
                                "-fx-text-fill: white; " +
                                "-fx-font-weight: bold; " +
                                "-fx-alignment: CENTER_LEFT; " +
                                "-fx-font-size: 14px;");
                    }
                });
            }
        }
    }

    private void setActiveMenu(Button textBtn) {
        if (activeMenu != null) {
            activeMenu.getStyleClass().remove("active");
            activeMenu.setStyle("-fx-background-color: transparent; " +
                    "-fx-text-fill: white; " +
                    "-fx-font-weight: bold; " +
                    "-fx-alignment: CENTER_LEFT; " +
                    "-fx-font-size: 14px;");
        }

        if (textBtn != null) {
            activeMenu = textBtn;
            activeMenu.getStyleClass().add("active");
            activeMenu.setStyle("-fx-background-color: #8e24aa; " +
                    "-fx-text-fill: #fffd89; " +
                    "-fx-font-weight: bold; " +
                    "-fx-alignment: CENTER_LEFT; " +
                    "-fx-font-size: 14px; " +
                    "-fx-border-color: white; " +
                    "-fx-border-width: 0 4px 0 0; " +
                    "-fx-border-radius: 10px; " +
                    "-fx-background-radius: 10px;");
        }
    }

    // ==================== REPORTS BUTTONS ====================

    private void createReportButtons() {
        reportButtonBar = new HBox(15);
        reportButtonBar.setAlignment(Pos.CENTER_LEFT);
        reportButtonBar.setPadding(new Insets(10, 0, 15, 0));
        reportButtonBar.setStyle("-fx-background-color: #f1bff2;");

        workReportBtn = createReportButton("📝 Work Report", "workReport.fxml");
        leaveReportBtn = createReportButton("🏖️ Leave Report", "leaveReport.fxml");
        hourLeaveReportBtn = createReportButton("⏰ Hour Leave Report", "hourLeaveReport.fxml");

        reportButtonBar.getChildren().addAll(workReportBtn, leaveReportBtn, hourLeaveReportBtn);
    }

    private Button createReportButton(String text, String fxmlFile) {
        Button btn = new Button(text);
        btn.setStyle("-fx-background-color: #9b59b6; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;");
        btn.setOnAction(e -> loadSpecificReport(fxmlFile, btn));
        return btn;
    }

    private void updateReportButtonStyles(Button activeButton) {
        String defaultStyle = "-fx-background-color: #9b59b6; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;";
        String activeStyle = "-fx-background-color: #6f1778; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;";

        workReportBtn.setStyle(defaultStyle);
        leaveReportBtn.setStyle(defaultStyle);
        hourLeaveReportBtn.setStyle(defaultStyle);
        if (activeButton != null) activeButton.setStyle(activeStyle);
    }

    private void loadSpecificReport(String fxmlFile, Button clickedButton) {
        try {
            updateReportButtonStyles(clickedButton);
            dash.getChildren().clear();

            reportsContainer = new VBox(10);
            reportsContainer.setStyle("-fx-background-color: #f1bff2;");
            reportsContainer.setPadding(new Insets(10));
            reportsContainer.getChildren().add(reportButtonBar);

            URL fxmlUrl = getClass().getResource(fxmlFile);
            if (fxmlUrl == null) fxmlUrl = getClass().getResource("/com/example/model/" + fxmlFile);

            if (fxmlUrl != null) {
                reportsContainer.getChildren().add(FXMLLoader.load(fxmlUrl));
            }
            dash.getChildren().add(reportsContainer);
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Error loading " + fxmlFile);
        }
    }

    // ==================== LOAD PROFILE IMAGE ====================

    private void loadProfileImageFromDatabase() {
        if (currentUser == null) return;

        String sql = "SELECT profile_image FROM users WHERE id = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, currentUser.getId());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                byte[] imageBytes = rs.getBytes("profile_image");
                if (imageBytes != null && imageBytes.length > 0) {
                    currentUser.setProfileImageBytes(imageBytes);
                    if (hrImageView != null) {
                        hrImageView.setImage(new Image(new ByteArrayInputStream(imageBytes)));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void setupHomeAndDashboardButtons() {
        if (homeIconBtn != null) {
            homeIconBtn.setOnAction(event -> showDashboard());
        }
        if (dashboardLabel != null) {
            dashboardLabel.setOnMouseClicked(event -> showDashboard());
        }
    }

    @FXML
    private void showDashboard() {
        try {
            User tempUser = this.currentUser;
            Stage stage = (Stage) dash.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("hrdhboard.fxml"));
            Parent newRoot = loader.load();
            hrdboard newController = loader.getController();
            if (tempUser != null) {
                newController.setUser(tempUser);
            }
            stage.getScene().setRoot(newRoot);
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Cannot reload: " + e.getMessage());
        }
    }

    private void setupTable() {
        if (pendingLeaveTable == null || pendingLeaveTable.getColumns().isEmpty()) {
            return;
        }

        TableColumn<LeaveRequest, String> empIdCol = (TableColumn<LeaveRequest, String>) pendingLeaveTable.getColumns().get(0);
        TableColumn<LeaveRequest, String> empNameCol = (TableColumn<LeaveRequest, String>) pendingLeaveTable.getColumns().get(1);
        TableColumn<LeaveRequest, String> leaveTypeCol = (TableColumn<LeaveRequest, String>) pendingLeaveTable.getColumns().get(2);
        TableColumn<LeaveRequest, String> startDateCol = (TableColumn<LeaveRequest, String>) pendingLeaveTable.getColumns().get(3);
        TableColumn<LeaveRequest, String> endDateCol = (TableColumn<LeaveRequest, String>) pendingLeaveTable.getColumns().get(4);
        TableColumn<LeaveRequest, Integer> daysCol = (TableColumn<LeaveRequest, Integer>) pendingLeaveTable.getColumns().get(5);
        TableColumn<LeaveRequest, String> reasonCol = (TableColumn<LeaveRequest, String>) pendingLeaveTable.getColumns().get(6);
        TableColumn<LeaveRequest, Void> actionCol = (TableColumn<LeaveRequest, Void>) pendingLeaveTable.getColumns().get(7);

        empIdCol.setCellValueFactory(new PropertyValueFactory<>("empId"));
        empNameCol.setCellValueFactory(new PropertyValueFactory<>("employeeName"));
        leaveTypeCol.setCellValueFactory(new PropertyValueFactory<>("leaveType"));
        startDateCol.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        endDateCol.setCellValueFactory(new PropertyValueFactory<>("endDate"));
        daysCol.setCellValueFactory(new PropertyValueFactory<>("totalDays"));
        reasonCol.setCellValueFactory(new PropertyValueFactory<>("reason"));

        actionCol.setCellFactory(col -> new TableCell<LeaveRequest, Void>() {
            private final Button approveBtn = new Button("✓ Approve");
            private final Button rejectBtn = new Button("✗ Reject");
            private final HBox buttons = new HBox(10, approveBtn, rejectBtn);

            {
                approveBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 11; -fx-padding: 5 10; -fx-background-radius: 5; -fx-cursor: hand;");
                rejectBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 11; -fx-padding: 5 10; -fx-background-radius: 5; -fx-cursor: hand;");
                buttons.setAlignment(Pos.CENTER);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    LeaveRequest request = getTableView().getItems().get(getIndex());
                    approveBtn.setOnAction(e -> updateLeaveStatus(request, "APPROVED"));
                    rejectBtn.setOnAction(e -> updateLeaveStatus(request, "REJECTED"));
                    setGraphic(buttons);
                }
            }
        });
    }

    private void setupProfileClick() {
        if (profileBox != null) {
            profileBox.setOnMouseClicked(event -> showProfileDetails());
        }
    }

    private void updateUI() {
        if (currentUser != null) {
            if (hrNameLabel != null) {
                hrNameLabel.setText(currentUser.getDisplayName());
            }
            if (hrRoleLabel != null) {
                hrRoleLabel.setText(" " + (currentUser.getRole() != null ? currentUser.getRole() : "Human Resources"));
            }
            if (hrImageView != null) {
                if (currentUser.getProfileImageBytes() != null && currentUser.getProfileImageBytes().length > 0) {
                    hrImageView.setImage(new Image(new ByteArrayInputStream(currentUser.getProfileImageBytes())));
                } else {
                    try {
                        Image defaultImg = new Image(getClass().getResourceAsStream("/com/example/model/hrimg.jpg"));
                        if (defaultImg == null) {
                            defaultImg = new Image(getClass().getResourceAsStream("hrimg.jpg"));
                        }
                        hrImageView.setImage(defaultImg);
                    } catch (Exception e) {
                        createDefaultProfileImage(hrImageView, 45);
                    }
                }
            }
        }
    }

    private void createDefaultProfileImage(ImageView imageView, int size) {
        Canvas canvas = new Canvas(size, size);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.web("#9b59b6"));
        gc.fillRoundRect(0, 0, size, size, size, size);
        gc.setFill(Color.WHITE);
        gc.setFont(new Font("Arial", size / 2.2));
        String initial = (currentUser != null && currentUser.getDisplayName() != null)
                ? currentUser.getDisplayName().substring(0, 1).toUpperCase()
                : "HR";
        gc.fillText(initial, size / 2.7, size / 1.8);
        imageView.setImage(canvas.snapshot(null, null));
    }

    // ==================== HR PROFILE DETAILS WITH WORKING EDIT ====================

    private void showProfileDetails() {
        if (currentUser == null) return;

        try {
            Stage profileStage = new Stage();
            profileStage.initModality(Modality.APPLICATION_MODAL);
            profileStage.setTitle("HR Profile");
            profileStage.setResizable(true);
            profileStage.setWidth(650);
            profileStage.setHeight(750);

            ScrollPane scrollPane = new ScrollPane();
            scrollPane.setFitToWidth(true);
            scrollPane.setStyle("-fx-background-color: white; -fx-background: white; -fx-border-color: transparent;");

            VBox mainContainer = new VBox(25);
            mainContainer.setStyle("-fx-background-color: white; -fx-padding: 30; -fx-background-radius: 15;");
            mainContainer.setAlignment(Pos.TOP_CENTER);

            // Profile Image Section
            VBox imageBox = new VBox(15);
            imageBox.setAlignment(Pos.CENTER);
            imageBox.setPadding(new Insets(10, 0, 10, 0));

            // Image container
            StackPane imageContainer = new StackPane();
            ImageView profileImg = new ImageView();
            profileImg.setFitHeight(130);
            profileImg.setFitWidth(130);
            Circle clipCircle = new Circle(65, 65, 65);
            profileImg.setClip(clipCircle);
            profileImg.setStyle("-fx-border-color: #9b59b6; -fx-border-width: 4; -fx-border-radius: 65;");

            if (currentUser.getProfileImageBytes() != null && currentUser.getProfileImageBytes().length > 0) {
                profileImg.setImage(new Image(new ByteArrayInputStream(currentUser.getProfileImageBytes())));
            } else {
                createDefaultProfileImage(profileImg, 130);
            }

            imageContainer.getChildren().add(profileImg);

            // Change Photo button - BELOW THE IMAGE
            Button editImageBtn = new Button("📷 Change Photo");
            editImageBtn.setStyle("-fx-background-color: #9b59b6; -fx-text-fill: white; -fx-font-size: 12; " +
                    "-fx-background-radius: 25; -fx-padding: 6 15; -fx-cursor: hand;");
            editImageBtn.setOnAction(e -> uploadProfileImage(profileStage, profileImg));

            imageBox.getChildren().addAll(imageContainer, editImageBtn);
            VBox.setMargin(editImageBtn, new Insets(10, 0, 0, 0));

            Label nameLabel = new Label(currentUser.getDisplayName());
            nameLabel.setStyle("-fx-font-size: 24; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

            Label roleLabel = new Label(currentUser.getRole() != null ? currentUser.getRole() : "HR");
            roleLabel.setStyle("-fx-font-size: 14; -fx-text-fill: #9b59b6; -fx-font-weight: bold; " +
                    "-fx-background-color: #f0e6f5; -fx-padding: 6 20; -fx-background-radius: 25;");

            imageBox.getChildren().addAll(nameLabel, roleLabel);

            Separator separator = new Separator();
            separator.setPadding(new Insets(15, 0, 15, 0));
            separator.setStyle("-fx-background-color: #e0e0e0; -fx-pref-height: 2;");

            // Info Grid
            GridPane infoGrid = new GridPane();
            infoGrid.setHgap(20);
            infoGrid.setVgap(15);
            infoGrid.setPadding(new Insets(10, 0, 20, 0));

            ColumnConstraints col1 = new ColumnConstraints();
            col1.setPrefWidth(140);
            col1.setHalignment(HPos.RIGHT);
            ColumnConstraints col2 = new ColumnConstraints();
            col2.setPrefWidth(380);
            col2.setHgrow(Priority.ALWAYS);
            infoGrid.getColumnConstraints().addAll(col1, col2);

            // Store value labels for edit mode
            Label[] infoLabels = new Label[8];

            addInfoRow(infoGrid, "🆔 ID:", String.valueOf(currentUser.getId()), 0);
            infoLabels[1] = addInfoRowWithEdit(infoGrid, "👤 Username:", currentUser.getUsername(), 1);
            infoLabels[2] = addInfoRowWithEdit(infoGrid, "📛 Full Name:", currentUser.getFullName(), 2);
            infoLabels[3] = addInfoRowWithEdit(infoGrid, "📧 Email:", currentUser.getEmail() != null ? currentUser.getEmail() : "-", 3);
            infoLabels[4] = addInfoRowWithEdit(infoGrid, "📱 Phone:", currentUser.getPhone() != null ? currentUser.getPhone() : "-", 4);
            infoLabels[5] = addInfoRowWithEdit(infoGrid, "👔 Role:", currentUser.getRole(), 5);
            infoLabels[6] = addInfoRowWithEdit(infoGrid, "💼 Position:", currentUser.getPosition() != null ? currentUser.getPosition() : "-", 6);

            Label statusLabel = new Label(currentUser.isActive() ? "🟢 Active" : "🔴 Inactive");
            statusLabel.setStyle("-fx-text-fill: " + (currentUser.isActive() ? "#27ae60" : "#e74c3c") +
                    "; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 5 0;");
            Label statusTitle = new Label("📊 Status:");
            statusTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: #555; -fx-font-size: 14;");
            infoGrid.add(statusTitle, 0, 7);
            infoGrid.add(statusLabel, 1, 7);

            // Edit Mode Fields
            TextField usernameField = new TextField(currentUser.getUsername());
            TextField fullNameField = new TextField(currentUser.getFullName());
            TextField emailField = new TextField(currentUser.getEmail());
            TextField phoneField = new TextField(currentUser.getPhone());
            ComboBox<String> roleCombo = new ComboBox<>();
            roleCombo.getItems().addAll("Admin", "HR", "Employee");
            roleCombo.setValue(currentUser.getRole());
            TextField positionField = new TextField(currentUser.getPosition());
            CheckBox statusCheck = new CheckBox("Active");
            statusCheck.setSelected(currentUser.isActive());

            String fieldStyle = "-fx-background-color: #f8f9fa; -fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-font-size: 14;";
            usernameField.setStyle(fieldStyle);
            fullNameField.setStyle(fieldStyle);
            emailField.setStyle(fieldStyle);
            phoneField.setStyle(fieldStyle);
            positionField.setStyle(fieldStyle);
            roleCombo.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 6; -fx-font-size: 14;");
            statusCheck.setStyle("-fx-font-size: 14; -fx-padding: 5;");

            // Buttons
            HBox buttonBox = new HBox(20);
            buttonBox.setAlignment(Pos.CENTER);
            buttonBox.setPadding(new Insets(25, 0, 15, 0));

            Button editBtn = new Button("✏️ Edit Profile");
            editBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-size: 15; " +
                    "-fx-font-weight: bold; -fx-padding: 12 35; -fx-background-radius: 30; -fx-cursor: hand; -fx-min-width: 160;");

            Button saveBtn = new Button("💾 Save Changes");
            saveBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 15; " +
                    "-fx-font-weight: bold; -fx-padding: 12 35; -fx-background-radius: 30; -fx-cursor: hand; -fx-min-width: 160;");
            saveBtn.setVisible(false);

            Button cancelBtn = new Button("✖ Cancel");
            cancelBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 15; " +
                    "-fx-font-weight: bold; -fx-padding: 12 35; -fx-background-radius: 30; -fx-cursor: hand; -fx-min-width: 160;");
            cancelBtn.setVisible(false);

            Button closeBtn = new Button("Close");
            closeBtn.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-font-size: 15; " +
                    "-fx-font-weight: bold; -fx-padding: 12 35; -fx-background-radius: 30; -fx-cursor: hand; -fx-min-width: 160;");

            buttonBox.getChildren().addAll(editBtn, closeBtn);

            // Edit button action
            editBtn.setOnAction(e -> {
                usernameField.setText(currentUser.getUsername());
                fullNameField.setText(currentUser.getFullName());
                emailField.setText(currentUser.getEmail());
                phoneField.setText(currentUser.getPhone());
                roleCombo.setValue(currentUser.getRole());
                positionField.setText(currentUser.getPosition());
                statusCheck.setSelected(currentUser.isActive());

                infoGrid.getChildren().removeAll(
                        infoLabels[1], infoLabels[2], infoLabels[3],
                        infoLabels[4], infoLabels[5], infoLabels[6], statusLabel
                );
                infoGrid.add(usernameField, 1, 1);
                infoGrid.add(fullNameField, 1, 2);
                infoGrid.add(emailField, 1, 3);
                infoGrid.add(phoneField, 1, 4);
                infoGrid.add(roleCombo, 1, 5);
                infoGrid.add(positionField, 1, 6);
                infoGrid.add(statusCheck, 1, 7);

                editBtn.setVisible(false);
                saveBtn.setVisible(true);
                cancelBtn.setVisible(true);
                buttonBox.getChildren().setAll(saveBtn, cancelBtn, closeBtn);
            });

            // Save button action
            saveBtn.setOnAction(e -> {
                // Update currentUser object
                currentUser.setUsername(usernameField.getText());
                currentUser.setFullName(fullNameField.getText());
                currentUser.setEmail(emailField.getText());
                currentUser.setPhone(phoneField.getText());
                currentUser.setRole(roleCombo.getValue());
                currentUser.setPosition(positionField.getText());
                currentUser.setActive(statusCheck.isSelected());

                // Update database
                updateUserProfileInDatabase();

                // Update labels
                infoLabels[1].setText(usernameField.getText());
                infoLabels[2].setText(fullNameField.getText());
                infoLabels[3].setText(emailField.getText());
                infoLabels[4].setText(phoneField.getText());
                infoLabels[5].setText(roleCombo.getValue());
                infoLabels[6].setText(positionField.getText());
                statusLabel.setText(statusCheck.isSelected() ? "🟢 Active" : "🔴 Inactive");
                statusLabel.setStyle("-fx-text-fill: " + (statusCheck.isSelected() ? "#27ae60" : "#e74c3c") +
                        "; -fx-font-size: 14; -fx-font-weight: bold;");

                nameLabel.setText(fullNameField.getText());
                roleLabel.setText(roleCombo.getValue());

                // Update main UI
                updateUI();

                // Show success message
                Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
                successAlert.setTitle("Success");
                successAlert.setHeaderText(null);
                successAlert.setContentText("Profile updated successfully!");
                successAlert.showAndWait();

                // Switch back to view mode
                infoGrid.getChildren().removeAll(usernameField, fullNameField, emailField, phoneField, roleCombo, positionField, statusCheck);
                infoGrid.add(infoLabels[1], 1, 1);
                infoGrid.add(infoLabels[2], 1, 2);
                infoGrid.add(infoLabels[3], 1, 3);
                infoGrid.add(infoLabels[4], 1, 4);
                infoGrid.add(infoLabels[5], 1, 5);
                infoGrid.add(infoLabels[6], 1, 6);
                infoGrid.add(statusLabel, 1, 7);

                editBtn.setVisible(true);
                saveBtn.setVisible(false);
                cancelBtn.setVisible(false);
                buttonBox.getChildren().setAll(editBtn, closeBtn);
            });

            // Cancel button action
            cancelBtn.setOnAction(e -> {
                infoGrid.getChildren().removeAll(usernameField, fullNameField, emailField, phoneField, roleCombo, positionField, statusCheck);
                infoGrid.add(infoLabels[1], 1, 1);
                infoGrid.add(infoLabels[2], 1, 2);
                infoGrid.add(infoLabels[3], 1, 3);
                infoGrid.add(infoLabels[4], 1, 4);
                infoGrid.add(infoLabels[5], 1, 5);
                infoGrid.add(infoLabels[6], 1, 6);
                infoGrid.add(statusLabel, 1, 7);

                editBtn.setVisible(true);
                saveBtn.setVisible(false);
                cancelBtn.setVisible(false);
                buttonBox.getChildren().setAll(editBtn, closeBtn);
            });

            closeBtn.setOnAction(e -> profileStage.close());

            mainContainer.getChildren().addAll(imageBox, separator, infoGrid, buttonBox);
            scrollPane.setContent(mainContainer);

            Scene scene = new Scene(scrollPane, 650, 750);
            profileStage.setScene(scene);
            profileStage.showAndWait();

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Error showing profile: " + e.getMessage());
        }
    }

    // Helper methods for profile
    private void addInfoRow(GridPane grid, String label, String value, int row) {
        Label labelLbl = new Label(label);
        labelLbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #555; -fx-font-size: 14;");

        Label valueLbl = new Label(value != null && !value.isEmpty() ? value : "-");
        valueLbl.setStyle("-fx-text-fill: #333; -fx-font-size: 14; -fx-padding: 5 0; -fx-wrap-text: true;");

        grid.add(labelLbl, 0, row);
        grid.add(valueLbl, 1, row);
    }

    private Label addInfoRowWithEdit(GridPane grid, String label, String value, int row) {
        Label labelLbl = new Label(label);
        labelLbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #555; -fx-font-size: 14;");

        Label valueLbl = new Label(value != null && !value.isEmpty() ? value : "-");
        valueLbl.setStyle("-fx-text-fill: #333; -fx-font-size: 14; -fx-padding: 5 0; -fx-wrap-text: true;");

        grid.add(labelLbl, 0, row);
        grid.add(valueLbl, 1, row);

        return valueLbl;
    }

    private void updateUserProfileInDatabase() {
        String sql = "UPDATE users SET username = ?, full_name = ?, email = ?, phone = ?, role = ?, position = ?, status = ? WHERE id = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, currentUser.getUsername());
            ps.setString(2, currentUser.getFullName());
            ps.setString(3, currentUser.getEmail());
            ps.setString(4, currentUser.getPhone());
            ps.setString(5, currentUser.getRole());
            ps.setString(6, currentUser.getPosition());
            ps.setString(7, currentUser.isActive() ? "Active" : "Inactive");
            ps.setInt(8, currentUser.getId());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("HR profile updated in database");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void uploadProfileImage(Stage parentStage, ImageView imageView) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Profile Image");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg")
        );

        File file = fileChooser.showOpenDialog(parentStage);
        if (file != null) {
            try {
                byte[] imageBytes = java.nio.file.Files.readAllBytes(file.toPath());
                updateProfileImageInDatabase(imageBytes);
                currentUser.setProfileImageBytes(imageBytes);
                Image img = new Image(new ByteArrayInputStream(imageBytes));
                imageView.setImage(img);
                if (hrImageView != null) {
                    hrImageView.setImage(img);
                }
                showAlert("Success", "Profile picture updated!");
            } catch (Exception ex) {
                ex.printStackTrace();
                showAlert("Error", "Failed to upload image: " + ex.getMessage());
            }
        }
    }





    private void updateProfileImageInDatabase(byte[] imageBytes) {
        String sql = "UPDATE users SET profile_image = ? WHERE id = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBytes(1, imageBytes);
            ps.setInt(2, currentUser.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadCardBoxData() {
        try (Connection con = dbconnection.getConnection()) {
            String deptSql = "SELECT COUNT(*) FROM departments";
            PreparedStatement deptPs = con.prepareStatement(deptSql);
            ResultSet deptRs = deptPs.executeQuery();
            if (deptRs.next() && deptCount != null) {
                deptCount.setText(deptRs.getInt(1) + " Depts");
            }

            String roleSql = "SELECT COUNT(*) FROM roles";
            PreparedStatement rolePs = con.prepareStatement(roleSql);
            ResultSet roleRs = rolePs.executeQuery();
            if (roleRs.next() && roleCount != null) {
                roleCount.setText(roleRs.getInt(1) + " Roles");
            }

            String leaveSql = "SELECT COUNT(*) FROM leavereport WHERE status = 'PENDING'";
            PreparedStatement leavePs = con.prepareStatement(leaveSql);
            ResultSet leaveRs = leavePs.executeQuery();
            if (leaveRs.next() && reportCount != null) {
                reportCount.setText(leaveRs.getInt(1) + " Pending");
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadPendingLeaveRequests() {
        if (pendingLeaveTable == null) return;

        ObservableList<LeaveRequest> requests = FXCollections.observableArrayList();

        String sql = "SELECT lr.id, lr.employee_id, r.fullname, lr.leave_type, " +
                "lr.start_date, lr.end_date, lr.totalToday, lr.reason " +
                "FROM leavereport lr " +
                "JOIN employees e ON lr.employee_id = e.emp_code " +
                "JOIN register r ON e.reg_id = r.id " +
                "WHERE lr.status = 'PENDING' " +
                "ORDER BY lr.start_date ASC";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                LeaveRequest request = new LeaveRequest(
                        rs.getInt("id"),
                        rs.getString("employee_id"),
                        rs.getString("fullname"),
                        rs.getString("leave_type"),
                        rs.getDate("start_date").toLocalDate().toString(),
                        rs.getDate("end_date").toLocalDate().toString(),
                        rs.getInt("totalToday"),
                        rs.getString("reason")
                );
                requests.add(request);
            }

            pendingLeaveTable.setItems(requests);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void updateLeaveStatus(LeaveRequest request, String status) {
        String sql = "UPDATE leavereport SET status = ? WHERE id = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, request.getId());
            ps.executeUpdate();

            showAlert("Success", "Leave request " + status.toLowerCase() + " for " + request.getEmployeeName());
            loadPendingLeaveRequests();
            loadCardBoxData();

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to update leave request");
        }
    }

    // ==================== MENU HANDLER ====================

    @FXML
    private void handleMenuClick(ActionEvent event) {
        Button clickedBtn = (Button) event.getSource();
        String id = clickedBtn.getId();
        String menuText = clickedBtn.getText();

        Button textBtn = null;

        if (id != null) {
            switch (id) {
                case "iconEmployee":
                    textBtn = btnEmployee;
                    loadView("empallist.fxml");
                    break;
                case "iconAttendance":
                    textBtn = btnAttendance;
                    loadView("attList.fxml");
                    break;
                case "iconReports":
                    textBtn = btnReports;
                    showReportsView();
                    break;
                case "iconPayroll":
                    textBtn = btnPayroll;
                    loadView("payroll.fxml");
                    break;
                case "iconTerminated":
                    textBtn = btnTerminated;
                    loadView("terminatedEmp.fxml");
                    break;
                case "btnEmployee":
                    textBtn = btnEmployee;
                    loadView("empallist.fxml");
                    break;
                case "btnAttendance":
                    textBtn = btnAttendance;
                    loadView("attList.fxml");
                    break;
                case "btnReports":
                    textBtn = btnReports;
                    showReportsView();
                    break;
                case "btnPayroll":
                    textBtn = btnPayroll;
                    loadView("payroll.fxml");
                    break;
                case "btnTerminated":
                    textBtn = btnTerminated;
                    loadView("terminatedEmp.fxml");
                    break;
                default:
                    return;
            }
        } else if (menuText != null) {
            switch (menuText) {
                case "Employee":
                    textBtn = btnEmployee;
                    loadView("empallist.fxml");
                    break;
                case "Attendance History":
                    textBtn = btnAttendance;
                    loadView("attList.fxml");
                    break;
                case "Reports":
                    textBtn = btnReports;
                    showReportsView();
                    break;
                case "Payroll Process":
                    textBtn = btnPayroll;
                    loadView("payroll.fxml");
                    break;
                case "Terminated Employee":
                    textBtn = btnTerminated;
                    loadView("terminatedEmp.fxml");
                    break;
                default:
                    return;
            }
        }

        setActiveMenu(textBtn);
    }

    private void showReportsView() {
        try {
            dash.getChildren().clear();

            reportsContainer = new VBox(10);
            reportsContainer.setStyle("-fx-background-color: #f1bff2;");
            reportsContainer.setPadding(new Insets(10));
            reportsContainer.getChildren().add(reportButtonBar);

            URL fxmlUrl = getClass().getResource("workReport.fxml");
            if (fxmlUrl == null) fxmlUrl = getClass().getResource("/com/example/model/workReport.fxml");

            if (fxmlUrl != null) {
                reportsContainer.getChildren().add(FXMLLoader.load(fxmlUrl));
                updateReportButtonStyles(workReportBtn);
            }
            dash.getChildren().add(reportsContainer);
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Error loading reports");
        }
    }

    private void loadView(String fxml) {
        try {
            String[] pathsToTry = {fxml, "/com/example/model/" + fxml, "/" + fxml};
            URL fxmlUrl = null;
            for (String path : pathsToTry) {
                fxmlUrl = getClass().getResource(path);
                if (fxmlUrl != null) break;
            }
            if (fxmlUrl == null) {
                showAlert("Error", "Cannot find: " + fxml);
                return;
            }
            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent view = loader.load();
            dash.getChildren().clear();
            dash.getChildren().add(view);
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Cannot load: " + fxml);
        }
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

                String[] pathsToTry = {"loginandreg.fxml", "/com/example/model/loginandregi.fxml", "/loginandregi.fxml"};
                URL fxmlUrl = null;
                for (String path : pathsToTry) {
                    fxmlUrl = getClass().getResource(path);
                    if (fxmlUrl != null) break;
                }
                if (fxmlUrl == null) {
                    showAlert("Error", "Cannot find login FXML");
                    return;
                }
                FXMLLoader loader = new FXMLLoader(fxmlUrl);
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

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // ==================== INNER CLASSES ====================

    public static class LeaveRequest {
        private final int id;
        private final String empId;
        private final String employeeName;
        private final String leaveType;
        private final String startDate;
        private final String endDate;
        private final int totalDays;
        private final String reason;

        public LeaveRequest(int id, String empId, String employeeName, String leaveType,
                            String startDate, String endDate, int totalDays, String reason) {
            this.id = id;
            this.empId = empId;
            this.employeeName = employeeName;
            this.leaveType = leaveType;
            this.startDate = startDate;
            this.endDate = endDate;
            this.totalDays = totalDays;
            this.reason = reason;
        }

        public int getId() { return id; }
        public String getEmpId() { return empId; }
        public String getEmployeeName() { return employeeName; }
        public String getLeaveType() { return leaveType; }
        public String getStartDate() { return startDate; }
        public String getEndDate() { return endDate; }
        public int getTotalDays() { return totalDays; }
        public String getReason() { return reason; }
    }

    public static class EmployeeInfo {
        private final String empCode;
        private final String fullName;
        private final String email;
        private final String role;
        private final String joinDate;

        public EmployeeInfo(String empCode, String fullName, String email, String role, String joinDate) {
            this.empCode = empCode;
            this.fullName = fullName;
            this.email = email;
            this.role = role;
            this.joinDate = joinDate;
        }

        public String getEmpCode() { return empCode; }
        public String getFullName() { return fullName; }
        public String getEmail() { return email; }
        public String getRole() { return role; }
        public String getJoinDate() { return joinDate; }
    }
}