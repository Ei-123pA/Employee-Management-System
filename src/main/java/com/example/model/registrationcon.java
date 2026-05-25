package com.example.model;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.sql.*;
import java.time.LocalDate;
import java.time.Period;
import java.util.regex.Pattern;

public class registrationcon {

    // FXML Fields
    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private ComboBox<String> departmentCombo;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private DatePicker dobPicker;
    @FXML private Label errorLabel;

    // Gender Radio Buttons
    @FXML private RadioButton maleRadio;
    @FXML private RadioButton femaleRadio;
    @FXML private ToggleGroup genderGroup;

    private String gender;
    private ObservableList<String> deptLists = FXCollections.observableArrayList();
    private Stage currentStage;

    // Reference to parent controller to navigate back
    private loginandregcon parentController;

    @FXML
    private void loadDepartments() {
        String query = "SELECT department_name FROM departments";
        deptLists.clear();

        try (Connection con = dbconnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                deptLists.add(rs.getString("department_name"));
            }

        } catch (SQLException e) {
            e.printStackTrace();
            showError("Failed to load departments: " + e.getMessage());
        }
    }

    @FXML
    public void initialize() {
        loadDepartments();
        departmentCombo.setItems(deptLists);

        // Setup ToggleGroup for gender
        genderGroup = new ToggleGroup();
        maleRadio.setToggleGroup(genderGroup);
        femaleRadio.setToggleGroup(genderGroup);

        // Set default selection to male
        maleRadio.setSelected(true);
        gender = "Male";

        // Add listeners for real-time validation
        setupValidationListeners();

        // Store stage reference
        Platform.runLater(() -> {
            currentStage = (Stage) fullNameField.getScene().getWindow();
        });
    }

    public void setParentController(loginandregcon controller) {
        this.parentController = controller;
    }

    private void setupValidationListeners() {
        fullNameField.textProperty().addListener((obs, old, newVal) -> {
            clearFieldError(fullNameField);
            clearError();
        });

        emailField.textProperty().addListener((obs, old, newVal) -> {
            clearFieldError(emailField);
            clearError();
        });

        phoneField.textProperty().addListener((obs, old, newVal) -> {
            clearFieldError(phoneField);
            clearError();
        });

        passwordField.textProperty().addListener((obs, old, newVal) -> {
            clearFieldError(passwordField);
            clearError();
        });

        confirmPasswordField.textProperty().addListener((obs, old, newVal) -> {
            clearFieldError(confirmPasswordField);
            clearError();
        });

        departmentCombo.valueProperty().addListener((obs, old, newVal) -> {
            clearFieldError(departmentCombo);
            clearError();
        });

        dobPicker.valueProperty().addListener((obs, old, newVal) -> {
            clearFieldError(dobPicker);
            clearError();
        });

        genderGroup.selectedToggleProperty().addListener((obs, old, newVal) -> {
            clearError();
        });
    }

    private void clearFieldError(Control field) {
        field.setStyle("");
    }

    private void clearFieldError(DatePicker field) {
        field.setStyle("");
    }

    private void clearFieldError(ComboBox<?> field) {
        field.setStyle("");
    }

    private void clearError() {
        if (errorLabel != null && !errorLabel.getText().isEmpty()) {
            errorLabel.setText("");
            errorLabel.setStyle("");
        }
    }

    private void showFieldError(Control field, String message) {
        field.setStyle("-fx-border-color: red; -fx-border-width: 2; -fx-border-radius: 5;");
        showError(message);
        field.requestFocus();
    }

    private void showFieldError(DatePicker field, String message) {
        field.setStyle("-fx-border-color: red; -fx-border-width: 2; -fx-border-radius: 5;");
        showError(message);
        field.requestFocus();
    }

    private void showFieldError(ComboBox<?> field, String message) {
        field.setStyle("-fx-border-color: red; -fx-border-width: 2; -fx-border-radius: 5;");
        showError(message);
        field.requestFocus();
    }

    @FXML
    private void handleRegister() {
        // Clear previous errors and styles
        clearError();
        clearAllFieldStyles();

        // Get gender from selected radio button
        RadioButton selectedGender = (RadioButton) genderGroup.getSelectedToggle();
        if (selectedGender != null) {
            gender = selectedGender.getText();
        } else {
            gender = "";
        }

        // Get all field values
        String fullName = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        String phone = phoneField.getText().trim();
        String department = departmentCombo.getValue();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        LocalDate dob = dobPicker.getValue();

        // ==================== VALIDATION ====================

        if (fullName.isEmpty()) {
            showFieldError(fullNameField, "❌ Full name cannot be empty!");
            return;
        }
        if (fullName.length() < 3) {
            showFieldError(fullNameField, "❌ Full name must be at least 3 characters!");
            return;
        }
        if (!fullName.matches("^[a-zA-Z\\s\\u1000-\\u109F]+$")) {
            showFieldError(fullNameField, "❌ Full name must contain only letters and spaces!");
            return;
        }

        if (gender.isEmpty()) {
            showError("❌ Please select a gender!");
            return;
        }

        if (dob == null) {
            showFieldError(dobPicker, "❌ Please select your date of birth!");
            return;
        }

        LocalDate today = LocalDate.now();
        if (dob.isAfter(today)) {
            showFieldError(dobPicker, "❌ Date of birth cannot be in the future!");
            return;
        }

        int age = Period.between(dob, today).getYears();
        if (age < 18) {
            showFieldError(dobPicker, "❌ You must be at least 18 years old to register!");
            return;
        }
        if (age > 70) {
            showFieldError(dobPicker, "❌ Age cannot exceed 70 years!");
            return;
        }

        if (email.isEmpty()) {
            showFieldError(emailField, "❌ Email address cannot be empty!");
            return;
        }

        String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        if (!Pattern.matches(emailRegex, email)) {
            showFieldError(emailField, "❌ Please enter a valid email address!");
            return;
        }

        if (phone.isEmpty()) {
            showFieldError(phoneField, "❌ Phone number cannot be empty!");
            return;
        }

        if (!phone.matches("\\d+")) {
            showFieldError(phoneField, "❌ Phone number must contain only digits!");
            return;
        }

        if (phone.length() < 9 || phone.length() > 11) {
            showFieldError(phoneField, "❌ Phone number must be 9-11 digits!");
            return;
        }

        if (department == null || department.isEmpty()) {
            showFieldError(departmentCombo, "❌ Please select a department!");
            return;
        }

        if (password.isEmpty()) {
            showFieldError(passwordField, "❌ Password cannot be empty!");
            return;
        }

        if (password.length() < 6) {
            showFieldError(passwordField, "❌ Password must be at least 6 characters long!");
            return;
        }

        boolean hasUpper = password.matches(".*[A-Z].*");
        boolean hasLower = password.matches(".*[a-z].*");
        boolean hasDigit = password.matches(".*\\d.*");

        if (!hasUpper || !hasLower || !hasDigit) {
            showFieldError(passwordField, "❌ Password must contain uppercase, lowercase and number!");
            return;
        }

        if (confirmPassword.isEmpty()) {
            showFieldError(confirmPasswordField, "❌ Please confirm your password!");
            return;
        }

        if (!password.equals(confirmPassword)) {
            showFieldError(confirmPasswordField, "❌ Passwords do not match!");
            return;
        }

        if (isEmailExists(email)) {
            showFieldError(emailField, "❌ Email already registered! Please use another email.");
            return;
        }

        if (isPhoneExists(phone)) {
            showFieldError(phoneField, "❌ Phone number already registered! Please use another number.");
            return;
        }

        // ==================== PROCEED WITH REGISTRATION ====================
        try (Connection con = dbconnection.getConnection()) {
            String sql = "INSERT INTO register (fullname, gender, dateofbirth, email, phone, departments, password, status) VALUES (?, ?, ?, ?, ?, ?, ?, 'pending')";
            PreparedStatement ps = con.prepareStatement(sql);

            ps.setString(1, fullName);
            ps.setString(2, gender);
            ps.setDate(3, Date.valueOf(dob));
            ps.setString(4, email);
            ps.setString(5, phone);
            ps.setString(6, department);
            ps.setString(7, password);

            int rowsAffected = ps.executeUpdate();

            if (rowsAffected > 0) {
                // ✅ Registration successful - Clear form but stay on registration page
                showSuccessAndClearForm(fullName);
            } else {
                showError("❌ Registration failed. Please try again.");
            }

        } catch (SQLException e) {
            e.printStackTrace();

            if (e.getMessage().contains("Duplicate entry") || e.getMessage().contains("UNIQUE")) {
                if (e.getMessage().contains("email")) {
                    showFieldError(emailField, "❌ Email already registered!");
                } else if (e.getMessage().contains("phone")) {
                    showFieldError(phoneField, "❌ Phone number already registered!");
                } else {
                    showError("❌ Information already exists!");
                }
            } else {
                showError("❌ Database error: " + e.getMessage());
            }
        } catch (Exception e) {
            e.printStackTrace();
            showError("❌ Registration failed: " + e.getMessage());
        }
    }

    // ✅ NEW METHOD - Show success alert and clear form (stay on same page)
    // ✅ NEW METHOD - Show success alert and clear form (stay on same page)
    private void showSuccessAndClearForm(String fullName) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Registration Submitted");
        alert.setHeaderText("✅ Registration Submitted Successfully!");

        String content = """
        Dear %s,
        
        Your registration has been submitted successfully!
        
        REGISTRATION STATUS
        -------------------
        Status      : PENDING APPROVAL
        Name        : %s
        Email       : Will be notified
        
        Next Steps:
        -----------
        1. Please wait for HR/Admin to review your registration
        2. Once approved, you will receive an email notification
        3. HR will add you as an employee in the system
        4. Then you can log in to the Employee Dashboard
        
        You can continue to register another employee.
        
        Thank you for registering!
        """.formatted(fullName, fullName);

        alert.setContentText(content);
        alert.getDialogPane().setPrefWidth(500);
        alert.getDialogPane().setPrefHeight(400);

        // Custom button
        ButtonType okButton = new ButtonType("   OK  ", ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(okButton);

        Button okBtn = (Button) alert.getDialogPane().lookupButton(okButton);
        okBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5;");

        // When OK is clicked, clear the form but stay on registration page
        alert.setOnHidden(event -> {
            clearFormAfterSuccess();
        });

        alert.showAndWait();
    }

    // ✅ NEW METHOD - Clear form after successful registration (stay on same page)
    private void clearFormAfterSuccess() {
        // Clear all text fields
        fullNameField.clear();
        emailField.clear();
        phoneField.clear();
        passwordField.clear();
        confirmPasswordField.clear();

        // Reset gender to Male
        if (genderGroup != null) {
            maleRadio.setSelected(true);
            gender = "Male";
        }

        // Clear date picker
        dobPicker.setValue(null);

        // Clear department combo
        departmentCombo.setValue(null);

        // Clear any error messages
        errorLabel.setText("");
        errorLabel.setStyle("");

        // Clear all field styles
        clearAllFieldStyles();

        // Show a brief success message on the form
        showInfo("Registration successful! You can now register another employee.");

        // Set focus to full name field for next registration
        fullNameField.requestFocus();
    }

    private boolean isEmailExists(String email) {
        String sql = "SELECT COUNT(*) FROM register WHERE email = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private boolean isPhoneExists(String phone) {
        String sql = "SELECT COUNT(*) FROM register WHERE phone = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, phone);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private void clearAllFieldStyles() {
        fullNameField.setStyle("");
        emailField.setStyle("");
        phoneField.setStyle("");
        passwordField.setStyle("");
        confirmPasswordField.setStyle("");
        departmentCombo.setStyle("");
        dobPicker.setStyle("");
    }

    @FXML
    private void handleClear() {
        clearForm();
        showInfo("Form cleared! Ready for new registration.");

        PauseTransition delay = new PauseTransition(Duration.seconds(2));
        delay.setOnFinished(event -> clearError());
        delay.play();
    }

    @FXML
    private void handleGoToLogin() {
        closeWindowAndGoBack();
    }

    private void clearForm() {
        fullNameField.clear();
        if (genderGroup != null) {
            maleRadio.setSelected(true);
            gender = "Male";
        }
        dobPicker.setValue(null);
        emailField.clear();
        phoneField.clear();
        departmentCombo.setValue(null);
        passwordField.clear();
        confirmPasswordField.clear();
        errorLabel.setText("");
        clearAllFieldStyles();
    }

    private void closeWindowAndGoBack() {
        try {
            Stage currentStage = (Stage) fullNameField.getScene().getWindow();
            if (parentController != null) {
                parentController.navigateToHome();
            }
            currentStage.close();
        } catch (Exception e) {
            e.printStackTrace();
            Stage stage = (Stage) fullNameField.getScene().getWindow();
            stage.close();
        }
    }

    private void showError(String message) {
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

    private void showInfo(String message) {
        errorLabel.setText("✅ " + message);
        errorLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold; -fx-font-size: 13px;");

        PauseTransition delay = new PauseTransition(Duration.seconds(4));
        delay.setOnFinished(event -> clearError());
        delay.play();
    }

    // Callback for registration success
    private Runnable onRegistrationSuccess;

    public void setOnRegistrationSuccess(Runnable callback) {
        this.onRegistrationSuccess = callback;
    }
}