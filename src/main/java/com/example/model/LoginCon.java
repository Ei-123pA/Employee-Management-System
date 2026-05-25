package com.example.model;

import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.sql.*;
import java.time.LocalDateTime;

public class LoginCon {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label errorLabel;

    @FXML
    private ComboBox<String> roleComboBox;

    @FXML
    private StackPane root;

    @FXML
    private Button loginButton;

    @FXML
    private Button clearButton;

    @FXML
    private Hyperlink forgotPasswordLink;

    @FXML
    public void initialize() {
        // Setup role combo box
        roleComboBox.getItems().addAll("Admin", "HR", "Employee");
        roleComboBox.setValue("Employee");

        // Add real-time validation listeners
        usernameField.textProperty().addListener((obs, oldVal, newVal) -> clearError());
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> clearError());
        roleComboBox.valueProperty().addListener((obs, oldVal, newVal) -> clearError());

        // Focus listeners for better UX
        usernameField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal && usernameField.getText().trim().isEmpty()) {
                showWarning("Username is required.");
            }
        });

        passwordField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal && passwordField.getText().trim().isEmpty()) {
                showWarning("Password is required.");
            }
        });

        // Window setup
        root.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.windowProperty().addListener((o, oldWindow, newWindow) -> {
                    if (newWindow != null) {
                        Stage stage = (Stage) newWindow;
                        stage.setWidth(1000);
                        stage.setHeight(600);
                        stage.setResizable(false);
                        stage.centerOnScreen();
                    }
                });
            }
        });

        // Set Enter key to trigger login
        if (loginButton != null) {
            loginButton.setDefaultButton(true);
        }

        // Forgot password link
        if (forgotPasswordLink != null) {
            forgotPasswordLink.setOnAction(e -> showForgotPasswordDialog());
        }
    }

    private void clearError() {
        if (errorLabel != null && !errorLabel.getText().isEmpty()) {
            errorLabel.setText("");
            errorLabel.setStyle("");
        }
        // Clear field red borders
        usernameField.setStyle("");
        passwordField.setStyle("");
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();
        String selectedRole = roleComboBox.getValue();

        // ==================== VALIDATION ====================

        // Check if username is empty
        if (username.isEmpty()) {
            showError("❌ Username is required.");
            usernameField.requestFocus();
            usernameField.setStyle("-fx-border-color: red; -fx-border-width: 2; -fx-border-radius: 5;");
            return;
        } else {
            usernameField.setStyle("");
        }

        // Check if password is empty
        if (password.isEmpty()) {
            showError("❌ Password is required.");
            passwordField.requestFocus();
            passwordField.setStyle("-fx-border-color: red; -fx-border-width: 2; -fx-border-radius: 5;");
            return;
        } else {
            passwordField.setStyle("");
        }

        // Check username length
        if (username.length() < 2) {
            showError("❌ Username must be at least 2 characters.");
            usernameField.requestFocus();
            usernameField.setStyle("-fx-border-color: red; -fx-border-width: 2; -fx-border-radius: 5;");
            return;
        }

        // Check password length
        if (password.length() < 3) {
            showError("❌ Password must be at least 3 characters.");
            passwordField.requestFocus();
            passwordField.setStyle("-fx-border-color: red; -fx-border-width: 2; -fx-border-radius: 5;");
            return;
        }

        // Disable login button during authentication
        if (loginButton != null) {
            loginButton.setDisable(true);
            loginButton.setText("⏳ Logging in...");
        }

        try {
            User user = authenticate(username, password, selectedRole);
            if (user != null) {
                showSuccess("✅ Login successful! Welcome, " + user.getDisplayName() + "!");

                // Save to session
                UserSession.getInstance().setCurrentUser(user);

                // Show success message briefly before opening dashboard
                PauseTransition delay = new PauseTransition(Duration.seconds(1));
                delay.setOnFinished(event -> openDashboard(user));
                delay.play();
            } else {
                // Error already shown in authenticate method
                if (loginButton != null) {
                    loginButton.setDisable(false);
                    loginButton.setText("Log In");
                }
            }
        } catch (SQLException e) {
            showError("❌ Database connection error. Please try again.");
            e.printStackTrace();

            if (loginButton != null) {
                loginButton.setDisable(false);
                loginButton.setText("Log In");
            }
        }
    }

    private User authenticate(String username, String password, String role) throws SQLException {

        // ========== ADMIN / HR LOGIN ==========
        if ("Admin".equals(role) || "HR".equals(role)) {
            String sql = "SELECT * FROM users WHERE username = ? AND password = ? AND role = ? AND status = 'Active'";
            try (Connection conn = dbconnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setString(1, username);
                stmt.setString(2, password);
                stmt.setString(3, role);

                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    User user = new User(
                            rs.getInt("id"),
                            rs.getString("username"),
                            rs.getString("full_name"),
                            rs.getString("role")
                    );
                    user.setEmail(rs.getString("email") != null ? rs.getString("email") : "");
                    user.setPhone(rs.getString("phone") != null ? rs.getString("phone") : "");
                    user.setPosition(rs.getString("position") != null ? rs.getString("position") : "");
                    user.setStatus(rs.getString("status") != null ? rs.getString("status") : "Active");
                    user.setFullName(rs.getString("full_name") != null ? rs.getString("full_name") : username);

                    Blob profileBlob = rs.getBlob("profile_image");
                    if (profileBlob != null) {
                        byte[] imageData = profileBlob.getBytes(1, (int) profileBlob.length());
                        user.setProfileImageBytes(imageData);
                    }
                    System.out.println("✅ Admin/HR Login successful: " + username);
                    return user;
                } else {
                    showError("❌ Invalid username or password for " + role + " role.");
                    return null;
                }
            }
        }

        // ========== EMPLOYEE LOGIN ==========
        // Username = Employee Name (fullname)
        // Password = Register password
        if ("Employee".equals(role)) {
            String sqlEmp = """
                SELECT 
                    e.emp_id, 
                    e.emp_code, 
                    r.fullname, 
                    r.email, 
                    r.phone,
                    r.password as register_password,
                    d.department_name as department,
                    COALESCE(ro.rolename, 'Employee') as role,
                    e.profile_image,
                    e.start_date,
                    r.status
                FROM employees e
                JOIN register r ON e.reg_id = r.id
                LEFT JOIN departments d ON e.department_id = d.department_id
                LEFT JOIN roles ro ON e.role_id = ro.role_id
                WHERE r.fullname = ?
            """;

            try (Connection conn = dbconnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sqlEmp)) {

                stmt.setString(1, username);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    String dbStatus = rs.getString("status");

                    // ========== CHECK IF REGISTRATION IS APPROVED ==========
                    // If not approved, show detailed alert box
                    if (!"approved".equalsIgnoreCase(dbStatus)) {
                        showRegistrationNotApprovedAlert(username);
                        return null;
                    }

                    // Check if employee exists in employees table
                    String empCode = rs.getString("emp_code");
                    if (empCode == null || empCode.isEmpty()) {
                        showNotYetEmployeeAlert(username);
                        return null;
                    }

                    // Check with register password
                    String passwordFromDb = rs.getString("register_password");

                    if (passwordFromDb == null || passwordFromDb.isEmpty()) {
                        showError("❌ No password set. Please contact HR department.");
                        return null;
                    }

                    if (!password.equals(passwordFromDb)) {
                        System.out.println("Password mismatch for user: " + username);
                        showError("❌ Incorrect password. Please try again.");
                        return null;
                    }

                    // Create User object (Login successful)
                    User user = new User(
                            rs.getInt("emp_id"),
                            rs.getString("emp_code"),
                            rs.getString("fullname"),
                            "Employee"
                    );
                    user.setEmail(rs.getString("email") != null ? rs.getString("email") : "");
                    user.setPhone(rs.getString("phone") != null ? rs.getString("phone") : "");
                    user.setPosition(rs.getString("department") != null ? rs.getString("department") : "");
                    user.setStatus("Active");
                    user.setFullName(rs.getString("fullname"));
                    user.setRole("Employee");
                    user.setPassword(passwordFromDb);

                    // Profile image
                    Blob profileBlob = rs.getBlob("profile_image");
                    if (profileBlob != null) {
                        byte[] imageData = profileBlob.getBytes(1, (int) profileBlob.length());
                        user.setProfileImageBytes(imageData);
                    }

                    System.out.println("✅ Employee Login successful: " + username);
                    return user;

                } else {
                    System.out.println("Employee not found with name: " + username);
                    showError("❌ Employee not found. Please check your username or contact HR.");
                    return null;
                }
            }
        }
        return null;
    }

    // ========== REGISTRATION NOT APPROVED ALERT BOX ==========
    private void showRegistrationNotApprovedAlert(String username) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Registration Not Approved");
        alert.setHeaderText("⚠️ Account Not Activated - Pending Approval");

        String content = """
            ┌─────────────────────────────────────────────────────────────────┐
            │                                                                 │
            │   Dear %s,                                                      │
            │                                                                 │
            │   Your registration has been submitted to the system but       │
            │   has NOT been approved by the administrator yet.               │
            │                                                                 │
            │   ┌─────────────────────────────────────────────────────────┐   │
            │   │                    CURRENT STATUS                        │   │
            │   ├─────────────────────────────────────────────────────────┤   │
            │   │   📋 Status      : PENDING APPROVAL                      │   │
            │   │   👤 Name        : %s                                    │   │
            │   │   👔 Role        : Employee                              │   │
            │   │   🔐 Login Access: BLOCKED                               │   │
            │   └─────────────────────────────────────────────────────────┘   │
            │                                                                 │
            │   ❌ You CANNOT log in to the Employee Management System       │
            │      until your registration is approved.                       │
            │                                                                 │
            │   ┌─────────────────────────────────────────────────────────┐   │
            │   │                    NEXT STEPS                            │   │
            │   ├─────────────────────────────────────────────────────────┤   │
            │   │                                                          │   │
            │   │   1️⃣ Please wait for HR or Admin to review your         │   │
            │   │      registration application.                           │   │
            │   │                                                          │   │
            │   │   2️⃣ Once approved, you will receive an email           │   │
            │   │      notification.                                       │   │
            │   │                                                          │   │
            │   │   3️⃣ After approval, HR will add you as an employee     │   │
            │   │      in the system.                                      │   │
            │   │                                                          │   │
            │   │   4️⃣ Then you can log in using your:                     │   │
            │   │      • Username: Your Full Name                          │   │
            │   │      • Password: Your registration password              │   │
            │   │                                                          │   │
            │   └─────────────────────────────────────────────────────────┘   │
            │                                                                 │
            │   📧 If you have any questions or need assistance, please      │
            │      contact the HR department.                                 │
            │                                                                 │
            │   Thank you for your patience and understanding!                │
            │                                                                 │
            └─────────────────────────────────────────────────────────────────┘
            """.formatted(username, username);

        alert.setContentText(content);
        alert.getDialogPane().setPrefWidth(650);
        alert.getDialogPane().setPrefHeight(550);

        // Customize the OK button
        ButtonType okButton = new ButtonType("   OK, I Understand   ", ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(okButton);

        // Style the button
        Button okBtn = (Button) alert.getDialogPane().lookupButton(okButton);
        okBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5;");

        alert.showAndWait();
    }

    // ========== REGISTERED BUT NOT YET EMPLOYEE ALERT ==========
    private void showNotYetEmployeeAlert(String username) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Employee Not Created");
        alert.setHeaderText("⚠️ Employee Profile Not Created Yet");

        String content = """
            ┌─────────────────────────────────────────────────────────────────┐
            │                                                                 │
            │   Dear %s,                                                      │
            │                                                                 │
            │   Your registration has been approved, but your employee       │
            │   profile has NOT been created in the system yet.               │
            │                                                                 │
            │   ┌─────────────────────────────────────────────────────────┐   │
            │   │                    CURRENT STATUS                        │   │
            │   ├─────────────────────────────────────────────────────────┤   │
            │   │   📋 Registration : APPROVED ✅                          │   │
            │   │   👤 Name         : %s                                   │   │
            │   │   👔 Role         : Employee                             │   │
            │   │   📝 Employee Profile: NOT CREATED YET                   │   │
            │   │   🔐 Login Access : BLOCKED                              │   │
            │   └─────────────────────────────────────────────────────────┘   │
            │                                                                 │
            │   ❌ You CANNOT log in because your employee profile           │
            │      has not been created by HR yet.                            │
            │                                                                 │
            │   ┌─────────────────────────────────────────────────────────┐   │
            │   │                    NEXT STEPS                            │   │
            │   ├─────────────────────────────────────────────────────────┤   │
            │   │                                                          │   │
            │   │   1️⃣ HR department needs to add you as an employee      │   │
            │   │      in the "Add Employee" section.                      │   │
            │   │                                                          │   │
            │   │   2️⃣ Once HR adds you, you will receive a welcome       │   │
            │   │      email with your employee code.                      │   │
            │   │                                                          │   │
            │   │   3️⃣ Then you can log in using your:                     │   │
            │   │      • Username: Your Full Name                          │   │
            │   │      • Password: Your registration password              │   │
            │   │                                                          │   │
            │   └─────────────────────────────────────────────────────────┘   │
            │                                                                 │
            │   📧 Please contact HR department to complete your employee    │
            │      profile creation.                                          │
            │                                                                 │
            └─────────────────────────────────────────────────────────────────┘
            """.formatted(username, username);

        alert.setContentText(content);
        alert.getDialogPane().setPrefWidth(650);
        alert.getDialogPane().setPrefHeight(500);

        ButtonType okButton = new ButtonType("   OK, I Understand   ", ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(okButton);

        Button okBtn = (Button) alert.getDialogPane().lookupButton(okButton);
        okBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5;");

        alert.showAndWait();
    }

    private void openDashboard(User user) {
        try {
            Stage currentStage = (Stage) usernameField.getScene().getWindow();

            String fxmlFile;
            String title;

            switch (user.getRole()) {
                case "Admin" -> {
                    fxmlFile = "adminboard.fxml";
                    title = "Admin Dashboard - EMS";
                }
                case "HR" -> {
                    fxmlFile = "hrdhboard.fxml";
                    title = "HR Dashboard - EMS";
                }
                case "Employee" -> {
                    fxmlFile = "empdashboard.fxml";
                    title = "Employee Dashboard - EMS";
                }
                default -> {
                    showError("❌ Your account does not have permission. Please contact system administrator.");
                    return;
                }
            }

            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
            Parent root = loader.load();

            switch (user.getRole()) {
                case "Admin" -> loader.<admincon>getController().setUser(user);
                case "HR" -> loader.<hrdboard>getController().setUser(user);
                case "Employee" -> loader.<empdbcon>getController().setUser(user);
            }

            Scene scene = new Scene(root, 1300, 800);
            try {
                scene.getStylesheets().add(getClass().getResource("/styles/style.css").toExternalForm());
            } catch (Exception e) {
                System.out.println("Stylesheet not found, continuing without it");
            }

            currentStage.close();

            Stage dashboardStage = new Stage();
            dashboardStage.setScene(scene);
            dashboardStage.setTitle(title);
            dashboardStage.setMaximized(true);
            dashboardStage.show();

        } catch (IOException e) {
            e.printStackTrace();
            showError("❌ Failed to open dashboard: " + e.getMessage());

            if (loginButton != null) {
                loginButton.setDisable(false);
                loginButton.setText("Log In");
            }
        }
    }

    @FXML
    private void handleClear() {
        usernameField.clear();
        passwordField.clear();
        usernameField.setStyle("");
        passwordField.setStyle("");
        errorLabel.setText("");
        showSuccess("Form cleared successfully.");

        PauseTransition delay = new PauseTransition(Duration.seconds(2));
        delay.setOnFinished(event -> clearError());
        delay.play();
    }

    @FXML
    private void handleForgotPassword() {
        showForgotPasswordDialog();
    }

    private void showForgotPasswordDialog() {
        String role = roleComboBox.getValue();

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Forgot Password");
        alert.setHeaderText("🔐 Password Recovery");

        String message;
        if ("Employee".equals(role)) {
            message = """
                
                📝 For Employees:
                
                • Username: Your Full Name (as registered)
                • Password: The password you set during registration
                
                ℹ️ If you forgot your password, please contact HR department.
                """;
        } else {
            message = """
                
                📝 For Admin/HR:
                
                • Username: Your assigned username
                • Password: Your account password
                
                ℹ️ If you forgot your password, please contact system administrator.
                """;
        }

        alert.setContentText(message);
        alert.getDialogPane().setPrefWidth(450);
        alert.showAndWait();
    }

    private void showError(String message) {
        if (errorLabel != null) {
            errorLabel.setText(message);
            errorLabel.setStyle("-fx-text-fill: #cc46cf; -fx-font-weight: bold; -fx-font-size: 13px;");

            PauseTransition delay = new PauseTransition(Duration.seconds(5));
            delay.setOnFinished(event -> {
                if (errorLabel.getText().equals(message)) {
                    clearError();
                }
            });
            delay.play();
        }
    }

    private void showSuccess(String message) {
        if (errorLabel != null) {
            errorLabel.setText("✅ " + message);
            errorLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold; -fx-font-size: 13px;");

            PauseTransition delay = new PauseTransition(Duration.seconds(3));
            delay.setOnFinished(event -> {
                if (errorLabel.getText().contains(message)) {
                    clearError();
                }
            });
            delay.play();
        }
    }

    private void showWarning(String message) {
        if (errorLabel != null) {
            errorLabel.setText("⚠️ " + message);
            errorLabel.setStyle("-fx-text-fill: #f39c12; -fx-font-weight: bold; -fx-font-size: 13px;");

            PauseTransition delay = new PauseTransition(Duration.seconds(3));
            delay.setOnFinished(event -> {
                if (errorLabel.getText().contains(message)) {
                    clearError();
                }
            });
            delay.play();
        }
    }
}