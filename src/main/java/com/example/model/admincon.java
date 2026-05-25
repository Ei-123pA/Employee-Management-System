package com.example.model;

import javafx.application.Platform;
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
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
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
import java.util.Optional;
import java.util.ResourceBundle;

public class admincon implements Initializable {

    @FXML private Button backbtn, btnEmployees, btnDepartments, btnLogout, btnReports, rgapprove, tmEmp, tmEmp1, tmEmp2;
    @FXML private ScrollPane contentarea;
    @FXML private VBox dash;
    @FXML private Label deptCount, roleCount, reportCount;

    @FXML private Button homeIconBtn;
    @FXML private Label dashboardLabel;

    private User currentUser;
    private boolean topBarCreated = false;
    private Stage mainStage;
    private Button activeMenu = null;

    private HBox fixedTopBar;
    private Label adminNameLabel;
    private Label adminRoleLabel;
    private ImageView adminImageView;
    private HBox profileBox;

    private HBox deptRoleButtonBar;
    private Button deptMenuBtn, roleMenuBtn;
    private VBox deptRoleContainer;

    private HBox reportButtonBar;
    private Button workReportBtn, leaveReportBtn, hourLeaveReportBtn;
    private VBox reportsContainer;

    private Label greetingLabel;

    public void setUser(User user) {
        this.currentUser = user;
        System.out.println("setUser called: " + (user != null ? user.getUsername() : "null"));

        if (!topBarCreated) {
            createFixedTopBar();
            topBarCreated = true;
        }

        updateUI();

        // Load dashboard immediately without delay
        Platform.runLater(() -> {
            if (dash != null && fixedTopBar != null && !dash.getChildren().contains(fixedTopBar)) {
                dash.getChildren().add(0, fixedTopBar);
            }
            // Show dashboard content immediately
            createAndShowDashboardContent();
            loadDashboardCounts();
        });
    }

    public void setMainStage(Stage stage) {
        this.mainStage = stage;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        System.out.println("initialize called");

        loadDashboardCounts();
        createDeptRoleButtons();
        createReportButtons();
        setupHomeAndDashboardButtons();
        setupSidebarMenuStyles();

        startGreetingUpdater();

        // Don't call showDashboard here - will be called from setUser
    }

    private String getGreetingByTime() {
        LocalTime now = LocalTime.now();
        if (now.isBefore(LocalTime.NOON)) {
            return "Good Morning";
        } else if (now.isBefore(LocalTime.of(17, 0))) {
            return "Good Afternoon";
        } else {
            return "Good Evening";
        }
    }

    private void updateGreeting() {
        if (greetingLabel != null && currentUser != null) {
            String greeting = getGreetingByTime();
            greetingLabel.setText(greeting + " " + currentUser.getDisplayName());
        }
    }

    private void startGreetingUpdater() {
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

    private void setupSidebarMenuStyles() {
        Button[] textMenuButtons = {rgapprove, btnEmployees, btnDepartments, btnReports,
                tmEmp, tmEmp1, tmEmp2};

        for (Button btn : textMenuButtons) {
            if (btn != null) {
                btn.getStyleClass().add("sidebar-menu-btn");

                btn.setOnMouseEntered(e -> {
                    if (btn != activeMenu) {
                        btn.setStyle("-fx-background-color: rgba(255, 255, 255, 0.25); " +
                                "-fx-scale-x: 1.02; " +
                                "-fx-scale-y: 1.02; " +
                                "-fx-background-radius: 10px;");
                    }
                });

                btn.setOnMouseExited(e -> {
                    if (btn != activeMenu) {
                        btn.setStyle("-fx-background-color: transparent; " +
                                "-fx-scale-x: 1; " +
                                "-fx-scale-y: 1;");
                    }
                });
            }
        }
    }

    private void setActiveMenu(Button menuButton) {
        if (activeMenu != null) {
            activeMenu.getStyleClass().remove("active");
            activeMenu.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-border-color: transparent;");
        }

        activeMenu = menuButton;
        activeMenu.getStyleClass().add("active");

        if (menuButton.getStyleClass().contains("icon-menu-btn")) {
            menuButton.setStyle("-fx-background-color: #8e24aa; -fx-text-fill: #fffd89; -fx-background-radius: 10px;");
        } else {
            menuButton.setStyle("-fx-background-color: #8e24aa; -fx-text-fill: #fffd89; " +
                    "-fx-border-color: white; -fx-border-width: 0 4px 0 0; " +
                    "-fx-border-radius: 10px; -fx-background-radius: 10px;");
        }
    }

    private void setupHomeAndDashboardButtons() {
        if (homeIconBtn != null) {
            homeIconBtn.setOnAction(event -> showDashboard());
        }
        if (dashboardLabel != null) {
            dashboardLabel.setOnMouseClicked(event -> showDashboard());
            dashboardLabel.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        }
    }

    @FXML
    private void showDashboard() {
        try {
            dash.getChildren().clear();
            if (fixedTopBar != null) dash.getChildren().add(fixedTopBar);
            createAndShowDashboardContent();
            loadDashboardCounts();
        } catch (Exception e) {
            e.printStackTrace();
            showErrorDialog("Error loading dashboard: " + e.getMessage());
        }
    }

    private HBox createWelcomeCard() {
        HBox welcomeCard = new HBox(20);
        welcomeCard.setStyle("-fx-background-color: white; -fx-background-radius: 15; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 10, 0, 0, 2);");
        welcomeCard.setPadding(new Insets(20, 25, 20, 25));
        welcomeCard.setPrefHeight(186.0);
        welcomeCard.setMinHeight(100);

        VBox textBox = new VBox(10);
        String userName = (currentUser != null && currentUser.getDisplayName() != null)
                ? currentUser.getDisplayName() : "Admin";

        greetingLabel = new Label(getGreetingByTime() + " " + userName);
        greetingLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Label messageLabel = new Label("You've got 7 new applications. It's a lot of work for today.");
        messageLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #7f8c8d;");

        Label dateText = new Label(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")));
        dateText.setStyle("-fx-font-size: 14px; -fx-text-fill: #7f8c8d;");

        VBox.setMargin(dateText, new Insets(30, 0, 0, 0));
        textBox.getChildren().addAll(greetingLabel, messageLabel, dateText);

        ImageView adminImage = new ImageView();
        try {
            adminImage.setImage(new Image(getClass().getResourceAsStream("admin.png")));
            adminImage.setFitHeight(371);
            adminImage.setFitWidth(480);
            adminImage.setTranslateY(-160);
        } catch (Exception e) { }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        welcomeCard.getChildren().addAll(textBox, spacer, adminImage);
        return welcomeCard;
    }

    private VBox createHireSection() {
        VBox hireSection = new VBox(10);

        HBox cardContainer = new HBox(20);
        cardContainer.setAlignment(Pos.CENTER);
        cardContainer.setPadding(new Insets(10, 0, 10, 0));
        cardContainer.setMaxWidth(Double.MAX_VALUE);
        cardContainer.setMinHeight(80);

        if (deptCount == null) deptCount = new Label("0 Depts");
        if (roleCount == null) roleCount = new Label("0 Roles");
        if (reportCount == null) reportCount = new Label("0 Pending");

        cardContainer.getChildren().addAll(
                createStatCard("dept.png", "Departments", deptCount),
                createStatCard("adminpf.png", "Roles", roleCount),
                createStatCard("leave.png", "Leave Report", reportCount),
                createStatCard("report.png", "Work Report", new Label("2 Candidates"))
        );

        hireSection.getChildren().addAll(cardContainer);
        return hireSection;
    }

    private VBox createStatCard(String imageName, String title, Label countLabel) {
        VBox card = new VBox(10);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 12; " +
                "-fx-padding: 15; -fx-alignment: CENTER; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 8, 0, 0, 1);");
        card.setPrefSize(281, 134);

        ImageView icon = new ImageView();
        try {
            icon.setImage(new Image(getClass().getResourceAsStream(imageName)));
            icon.setFitHeight(40);
            icon.setFitWidth(40);
        } catch (Exception e) { }

        Label titleLbl = new Label(title);
        titleLbl.setFont(new Font(14.0));

        Label countLbl = countLabel != null ? countLabel : new Label("0");
        countLbl.setStyle("-fx-text-fill: #7f8c8d;");

        card.getChildren().addAll(icon, titleLbl, countLbl);
        return card;
    }

    private void createAndShowDashboardContent() {
        dash.getChildren().addAll(
                createWelcomeCard(),
                createHireSection(),
                createRecruitmentChart()
        );
    }

    private VBox createRecruitmentChart() {
        VBox chartSection = new VBox(15);
        chartSection.setPadding(new Insets(15, 0, 10, 0));
        chartSection.setStyle("-fx-background-color: white; -fx-background-radius: 15; " +
                "-fx-padding: 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 10, 0, 0, 2);");

        HBox headerBox = new HBox(10);
        headerBox.setAlignment(Pos.CENTER_LEFT);

        Label iconLabel = new Label("👥");
        iconLabel.setStyle("-fx-font-size: 24px;");

        Label titleLabel = new Label("Employee Distribution by Role");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        headerBox.getChildren().addAll(iconLabel, titleLabel);

        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Role");
        xAxis.setTickLabelRotation(45);
        xAxis.setStyle("-fx-font-size: 12px;");

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Number of Employees");
        yAxis.setTickUnit(5);
        yAxis.setAutoRanging(true);
        yAxis.setStyle("-fx-font-size: 12px;");

        BarChart<String, Number> barChart = new BarChart<>(xAxis, yAxis);
        barChart.setLegendVisible(false);
        barChart.setPrefHeight(400);
        barChart.setStyle("-fx-background-color: transparent; -fx-background-radius: 12;");
        barChart.setAnimated(true);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Employees");

        String sql = """
            SELECT 
                r.rolename as role_name,
                COUNT(e.emp_id) as emp_count
            FROM roles r
            LEFT JOIN employees e ON r.role_id = e.role_id
            WHERE e.emp_code NOT IN (SELECT emp_code FROM resign)
            GROUP BY r.role_id
            ORDER BY emp_count DESC
        """;

        boolean hasData = false;
        int totalEmployees = 0;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String roleName = rs.getString("role_name");
                int empCount = rs.getInt("emp_count");
                totalEmployees += empCount;

                String displayName = roleName;
                if (roleName != null && roleName.length() > 15) {
                    displayName = roleName.substring(0, 13) + "..";
                } else if (roleName == null) {
                    displayName = "No Role";
                }
                series.getData().add(new XYChart.Data<>(displayName, empCount));
                hasData = true;
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        if (!hasData) {
            series.getData().add(new XYChart.Data<>("Software Engineer", 15));
            series.getData().add(new XYChart.Data<>("HR Manager", 3));
            series.getData().add(new XYChart.Data<>("Accountant", 5));
            series.getData().add(new XYChart.Data<>("Marketing Specialist", 4));
            series.getData().add(new XYChart.Data<>("Operations Manager", 2));
            series.getData().add(new XYChart.Data<>("Project Manager", 6));
            totalEmployees = 35;
        }

        barChart.getData().add(series);

        Platform.runLater(() -> {
            for (Node node : barChart.lookupAll(".default-color0.chart-bar")) {
                node.setStyle("-fx-bar-fill: #9b59b6; -fx-background-radius: 5;");
            }
            xAxis.setStyle("-fx-font-size: 12px; -fx-tick-label-fill: #555;");
            yAxis.setStyle("-fx-font-size: 12px; -fx-tick-label-fill: #555;");
        });

        HBox footerBox = new HBox();
        footerBox.setAlignment(Pos.CENTER_RIGHT);
        Label totalLabel = new Label("Total Employees: " + totalEmployees);
        totalLabel.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 12px; -fx-font-weight: bold; " +
                "-fx-background-color: #f0e6f5; -fx-padding: 5 15; -fx-background-radius: 20;");
        footerBox.getChildren().add(totalLabel);

        chartSection.getChildren().addAll(headerBox, barChart, footerBox);
        return chartSection;
    }

    private void updateUI() {
        if (currentUser != null) {
            if (adminNameLabel != null) {
                adminNameLabel.setText(currentUser.getDisplayName());
            }
            if (adminRoleLabel != null) {
                adminRoleLabel.setText(currentUser.getRole() != null ? currentUser.getRole() : "Administrator");
            }
            if (adminImageView != null) {
                updateProfileImage();
            }
            if (greetingLabel != null) {
                updateGreeting();
            }
        }
    }

    private void updateProfileImage() {
        if (adminImageView == null) return;

        try {
            if (currentUser != null) {
                byte[] imageBytes = currentUser.getProfileImageBytes();
                if (imageBytes != null && imageBytes.length > 0) {
                    Image img = new Image(new ByteArrayInputStream(imageBytes));
                    if (img != null && !img.isError()) {
                        adminImageView.setImage(img);
                        return;
                    }
                }
            }

            if (currentUser != null) {
                byte[] dbBytes = loadProfileImageFromDatabase(currentUser.getId());
                if (dbBytes != null && dbBytes.length > 0) {
                    currentUser.setProfileImageBytes(dbBytes);
                    Image img = new Image(new ByteArrayInputStream(dbBytes));
                    adminImageView.setImage(img);
                    return;
                }
            }

            try {
                Image defaultImg = new Image(getClass().getResourceAsStream("hrimg.jpg"));
                if (defaultImg != null && !defaultImg.isError()) {
                    adminImageView.setImage(defaultImg);
                    return;
                }
            } catch (Exception ex) { }

            createDefaultProfileImage();

        } catch (Exception e) {
            createDefaultProfileImage();
        }
    }

    private byte[] loadProfileImageFromDatabase(int userId) {
        String sql = "SELECT profile_image FROM users WHERE id = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getBytes("profile_image");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private void createDefaultProfileImage() {
        Canvas canvas = new Canvas(45, 45);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.web("#9b59b6"));
        gc.fillRoundRect(0, 0, 45, 45, 45, 45);
        gc.setFill(Color.WHITE);
        gc.setFont(new Font("Arial", 20));
        String initial = (currentUser != null && currentUser.getDisplayName() != null)
                ? currentUser.getDisplayName().substring(0, 1).toUpperCase()
                : "A";
        gc.fillText(initial, 15, 28);
        adminImageView.setImage(canvas.snapshot(null, null));
    }

    private void createFixedTopBar() {
        fixedTopBar = new HBox(20);
        fixedTopBar.setAlignment(Pos.CENTER_LEFT);
        fixedTopBar.setStyle("-fx-background-color: transparent; -fx-padding: 10 0 10 0;");
        fixedTopBar.setPadding(new Insets(10, 20, 10, 20));

        // Search bar removed - spacer to push profile to right
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        profileBox = new HBox(10);
        profileBox.setAlignment(Pos.CENTER);
        profileBox.setStyle("-fx-cursor: hand; -fx-background-color: transparent; -fx-padding: 5 10; -fx-background-radius: 25;");
        profileBox.setOnMouseClicked(event -> showProfileDetails());
        profileBox.setOnMouseEntered(e -> profileBox.setStyle("-fx-cursor: hand; -fx-background-color: #f0f0f0; " +
                "-fx-padding: 5 10; -fx-background-radius: 25;"));
        profileBox.setOnMouseExited(e -> profileBox.setStyle("-fx-cursor: hand; -fx-background-color: transparent; " +
                "-fx-padding: 5 10; -fx-background-radius: 25;"));

        adminImageView = new ImageView();
        adminImageView.setFitHeight(45);
        adminImageView.setFitWidth(45);
        adminImageView.setPreserveRatio(true);
        adminImageView.setPickOnBounds(true);

        Circle clip = new Circle(22.5, 22.5, 22.5);
        adminImageView.setClip(clip);

        updateProfileImage();

        VBox nameBox = new VBox(2);
        adminNameLabel = new Label(currentUser != null ? currentUser.getDisplayName() : "Admin User");
        adminNameLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 16; -fx-text-fill: #333;");
        adminNameLabel.setPickOnBounds(true);

        adminRoleLabel = new Label(currentUser != null ? currentUser.getRole() : "Administrator");
        adminRoleLabel.setStyle("-fx-font-size: 11; -fx-opacity: 0.7; -fx-text-fill: #666;");
        adminRoleLabel.setPickOnBounds(true);

        nameBox.getChildren().addAll(adminNameLabel, adminRoleLabel);

        Button dropdownBtn = new Button("▼");
        dropdownBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #9b59b6; -fx-font-size: 12; " +
                "-fx-cursor: hand; -fx-font-weight: bold;");
        dropdownBtn.setOnAction(e -> showProfileDetails());

        profileBox.getChildren().addAll(adminImageView, nameBox, dropdownBtn);
        fixedTopBar.getChildren().addAll(spacer, profileBox);
    }

    // ==================== PROFILE DETAILS WITH WORKING EDIT ====================

    // ==================== PROFILE DETAILS WITH FIXED BUTTON POSITION ====================

    private void showProfileDetails() {
        if (currentUser == null) return;

        try {
            Stage profileStage = new Stage();
            profileStage.initModality(Modality.APPLICATION_MODAL);
            profileStage.setTitle("My Profile");
            profileStage.setResizable(true);
            profileStage.setWidth(650);
            profileStage.setHeight(750);

            ScrollPane scrollPane = new ScrollPane();
            scrollPane.setFitToWidth(true);
            scrollPane.setStyle("-fx-background-color: white; -fx-background: white; -fx-border-color: transparent;");

            VBox mainContainer = new VBox(25);
            mainContainer.setStyle("-fx-background-color: white; -fx-padding: 30; -fx-background-radius: 15;");
            mainContainer.setAlignment(Pos.TOP_CENTER);

            // Profile Image Section - FIXED BUTTON POSITION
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

            // Change Photo button - MOVED BELOW THE IMAGE
            Button editImageBtn = new Button("📷 Change Photo");
            editImageBtn.setStyle("-fx-background-color: #9b59b6; -fx-text-fill: white; -fx-font-size: 12; " +
                    "-fx-background-radius: 25; -fx-padding: 6 15; -fx-cursor: hand;");
            editImageBtn.setOnAction(e -> uploadProfileImage(profileStage, profileImg));

            // Add image and button to imageBox (image first, then button below)
            imageBox.getChildren().addAll(imageContainer, editImageBtn);
            VBox.setMargin(editImageBtn, new Insets(10, 0, 0, 0));  // Add margin above button

            Label nameLabel = new Label(currentUser.getDisplayName());
            nameLabel.setStyle("-fx-font-size: 24; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

            Label roleLabel = new Label(currentUser.getRole() != null ? currentUser.getRole() : "Administrator");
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
                currentUser.setUsername(usernameField.getText());
                currentUser.setFullName(fullNameField.getText());
                currentUser.setEmail(emailField.getText());
                currentUser.setPhone(phoneField.getText());
                currentUser.setRole(roleCombo.getValue());
                currentUser.setPosition(positionField.getText());
                currentUser.setActive(statusCheck.isSelected());

                updateUserProfileInDatabase();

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

                updateUI();

                Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
                successAlert.setTitle("Success");
                successAlert.setHeaderText(null);
                successAlert.setContentText("Profile updated successfully!");
                successAlert.showAndWait();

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
            showErrorDialog("Error showing profile: " + e.getMessage());
        }
    }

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
                System.out.println("User profile updated in database");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    private void createDefaultProfileImage(ImageView imageView, int size) {
        Canvas canvas = new Canvas(size, size);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.web("#9b59b6"));
        gc.fillRoundRect(0, 0, size, size, size, size);
        gc.setFill(Color.WHITE);
        gc.setFont(new Font("Arial", size / 2.5));
        String initial = (currentUser != null && currentUser.getDisplayName() != null)
                ? currentUser.getDisplayName().substring(0, 1).toUpperCase()
                : "A";
        gc.fillText(initial, size / 2.5, size / 1.8);
        imageView.setImage(canvas.snapshot(null, null));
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

                if (adminImageView != null) {
                    adminImageView.setImage(img);
                }

                showAlert("Success", "Profile picture updated!");

            } catch (Exception ex) {
                ex.printStackTrace();
                showErrorDialog("Failed to upload image: " + ex.getMessage());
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

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void loadDashboardCounts() {
        try {
            int deptTotal = getDepartmentCount();
            int roleTotal = getRoleCount();
            int pendingLeaveTotal = getPendingLeaveCount();      // Leave Report Pending
            int pendingWorkReportTotal = getPendingWorkReportCount();  // Work Report Pending

            if (deptCount != null) deptCount.setText(deptTotal + " Depts");
            if (roleCount != null) roleCount.setText(roleTotal + " Roles");
            if (reportCount != null) reportCount.setText(pendingLeaveTotal + " Pending");

            // Work Report အတွက် သီးသန့် label ရှိလျှင်
            // workReportCount.setText(pendingWorkReportTotal + " Candidates");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Department အရေအတွက်
    private int getDepartmentCount() {
        String sql = "SELECT COUNT(*) FROM departments";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) {
            System.out.println("Department count error: " + e.getMessage());
        }
        return 0;
    }

    // Role အရေအတွက်
    private int getRoleCount() {
        String sql = "SELECT COUNT(*) FROM roles";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) {
            System.out.println("Role count error: " + e.getMessage());
        }
        return 0;
    }

    // Leave Report Pending အရေအတွက်
    private int getPendingLeaveCount() {
        String sql = "SELECT COUNT(*) FROM leavereport WHERE status = 'PENDING'";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) {
            System.out.println("Pending leave count error: " + e.getMessage());
        }
        return 0;
    }

    // Work Report Pending အရေအတွက်
    private int getPendingWorkReportCount() {
        String sql = "SELECT COUNT(*) FROM report WHERE status = 'PENDING'";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) {
            System.out.println("Pending work report count error: " + e.getMessage());
        }
        return 0;
    }







    @FXML
    void handleBack(ActionEvent event) {
        showDashboard();
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Logout");
        confirm.setHeaderText("Are you sure you want to logout?");
        confirm.setContentText("You will be returned to the home page.");

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                UserSession.getInstance().clearSession();
                Stage currentStage = (Stage) btnLogout.getScene().getWindow();
                currentStage.close();

                FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/model/loginandregi.fxml"));
                Parent root = loader.load();
                Stage newStage = new Stage();
                newStage.setScene(new Scene(root));
                newStage.setTitle("HR Management System");
                newStage.setMaximized(true);
                newStage.show();

            } catch (IOException e) {
                e.printStackTrace();
                showErrorDialog("Error during logout: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleMenuClick(ActionEvent event) {
        Button clickedBtn = (Button) event.getSource();
        setActiveMenu(clickedBtn);

        String menuText = clickedBtn.getText();

        if (menuText == null || menuText.isEmpty()) {
            if (clickedBtn.getText().equals("🏠")) {
                showDashboard();
            } else if (clickedBtn.getText().equals("✔")) {
                showContentWithTopBar("mgapprove.fxml");
            } else if (clickedBtn.getText().equals("👥")) {
                showContentWithTopBar("empui.fxml");
            } else if (clickedBtn.getText().equals("🏢")) {
                showDeptRoleView();
            } else if (clickedBtn.getText().equals("📋")) {
                showReportsView();
            } else if (clickedBtn.getText().equals("⚠")) {
                showContentWithTopBar("terminatedEmp.fxml");
            } else if (clickedBtn.getText().equals("⏰")) {
                showContentWithTopBar("attList.fxml");
            } else if (clickedBtn.getText().equals("💰")) {
                showContentWithTopBar("salaryHistory.fxml");
            }
            return;
        }

        switch (menuText) {
            case "Registration Approve":
                showContentWithTopBar("mgapprove.fxml");
                break;
            case "Employees History":
                showContentWithTopBar("empui.fxml");
                break;
            case "Departments":
                showDeptRoleView();
                break;
            case "Reports":
                showReportsView();
                break;
            case "Terminated Employees":
                showContentWithTopBar("terminatedEmp.fxml");
                break;
            case "Attendance History":
                showContentWithTopBar("attList.fxml");
                break;
            case "Salary History":
                showContentWithTopBar("salaryHistory.fxml");
                break;
            case "Leave Types":
                showContentWithTopBar("leaveTypes.fxml");
                break;
            case "Dashboard":
                showDashboard();
                break;
            default:
                System.out.println("Unknown menu: " + menuText);
        }
    }

    private void showContentWithTopBar(String fxmlfile) {
        try {
            dash.getChildren().clear();
            if (fixedTopBar != null) dash.getChildren().add(fixedTopBar);

            URL fxmlUrl = getClass().getResource(fxmlfile);
            if (fxmlUrl == null) fxmlUrl = getClass().getResource("/com/example/model/" + fxmlfile);

            if (fxmlUrl != null) {
                dash.getChildren().add(FXMLLoader.load(fxmlUrl));
            } else {
                showErrorInDashboard("Cannot load: " + fxmlfile);
            }
        } catch (IOException e) {
            e.printStackTrace();
            showErrorDialog("Error loading " + fxmlfile);
        }
    }

    private void showDeptRoleView() {
        try {
            dash.getChildren().clear();
            if (fixedTopBar != null) dash.getChildren().add(fixedTopBar);

            deptRoleContainer = new VBox(10);
            deptRoleContainer.setStyle("-fx-background-color: #f1bff2;");
            deptRoleContainer.setPadding(new Insets(10));
            deptRoleContainer.getChildren().add(deptRoleButtonBar);

            URL fxmlUrl = getClass().getResource("deptdashboard.fxml");
            if (fxmlUrl == null) fxmlUrl = getClass().getResource("/com/example/model/departmentdashboard.fxml");

            if (fxmlUrl != null) {
                deptRoleContainer.getChildren().add(FXMLLoader.load(fxmlUrl));
                updateDeptRoleButtonStyles(deptMenuBtn);
            }
            dash.getChildren().add(deptRoleContainer);
        } catch (IOException e) {
            e.printStackTrace();
            showErrorDialog("Error loading departments");
        }
    }

    private void showReportsView() {
        try {
            dash.getChildren().clear();
            if (fixedTopBar != null) dash.getChildren().add(fixedTopBar);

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
            showErrorDialog("Error loading reports");
        }
    }

    private void createDeptRoleButtons() {
        deptRoleButtonBar = new HBox(15);
        deptRoleButtonBar.setAlignment(Pos.CENTER_LEFT);
        deptRoleButtonBar.setPadding(new Insets(10, 0, 15, 0));
        deptRoleButtonBar.setStyle("-fx-background-color: #f1bff2;");

        deptMenuBtn = createDeptRoleButton("🏛️ Departments", "departments.fxml");
        roleMenuBtn = createDeptRoleButton("👥 Roles", "departmentdashboard.fxml");

        deptRoleButtonBar.getChildren().addAll(deptMenuBtn, roleMenuBtn);
    }

    private Button createDeptRoleButton(String text, String fxmlFile) {
        Button btn = new Button(text);
        btn.setStyle("-fx-background-color: #9b59b6; -fx-text-fill: white; -fx-font-size: 14; " +
                "-fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;");
        btn.setOnAction(e -> loadDeptRoleContent(fxmlFile, btn));
        return btn;
    }

    private void updateDeptRoleButtonStyles(Button activeButton) {
        String defaultStyle = "-fx-background-color: #9b59b6; -fx-text-fill: white; -fx-font-size: 14; " +
                "-fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;";
        String activeStyle = "-fx-background-color: #6f1778; -fx-text-fill: white; -fx-font-size: 14; " +
                "-fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;";

        deptMenuBtn.setStyle(defaultStyle);
        roleMenuBtn.setStyle(defaultStyle);
        if (activeButton != null) activeButton.setStyle(activeStyle);
    }

    private void loadDeptRoleContent(String fxmlFile, Button clickedButton) {
        try {
            updateDeptRoleButtonStyles(clickedButton);
            dash.getChildren().clear();
            if (fixedTopBar != null) dash.getChildren().add(fixedTopBar);

            deptRoleContainer = new VBox(10);
            deptRoleContainer.setStyle("-fx-background-color: #f1bff2;");
            deptRoleContainer.setPadding(new Insets(10));
            deptRoleContainer.getChildren().add(deptRoleButtonBar);

            URL fxmlUrl = getClass().getResource(fxmlFile);
            if (fxmlUrl == null) fxmlUrl = getClass().getResource("/com/example/model/" + fxmlFile);

            if (fxmlUrl != null) {
                deptRoleContainer.getChildren().add(FXMLLoader.load(fxmlUrl));
            }
            dash.getChildren().add(deptRoleContainer);
        } catch (IOException e) {
            e.printStackTrace();
            showErrorDialog("Error loading " + fxmlFile);
        }
    }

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
        btn.setStyle("-fx-background-color: #9b59b6; -fx-text-fill: white; -fx-font-size: 14; " +
                "-fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;");
        btn.setOnAction(e -> loadSpecificReport(fxmlFile, btn));
        return btn;
    }

    private void updateReportButtonStyles(Button activeButton) {
        String defaultStyle = "-fx-background-color: #9b59b6; -fx-text-fill: white; -fx-font-size: 14; " +
                "-fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;";
        String activeStyle = "-fx-background-color: #6f1778; -fx-text-fill: white; -fx-font-size: 14; " +
                "-fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;";

        workReportBtn.setStyle(defaultStyle);
        leaveReportBtn.setStyle(defaultStyle);
        hourLeaveReportBtn.setStyle(defaultStyle);
        if (activeButton != null) activeButton.setStyle(activeStyle);
    }

    private void loadSpecificReport(String fxmlFile, Button clickedButton) {
        try {
            updateReportButtonStyles(clickedButton);
            dash.getChildren().clear();
            if (fixedTopBar != null) dash.getChildren().add(fixedTopBar);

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
            showErrorDialog("Error loading " + fxmlFile);
        }
    }

    private void showErrorInDashboard(String message) {
        VBox errorBox = new VBox(10);
        errorBox.setAlignment(Pos.CENTER);
        errorBox.setPadding(new Insets(20));
        Label errorLabel = new Label(message);
        errorLabel.setStyle("-fx-text-fill: red; -fx-font-size: 16;");
        errorBox.getChildren().add(errorLabel);
        dash.getChildren().setAll(errorBox);
    }

    private void showErrorDialog(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.showAndWait();
    }
}