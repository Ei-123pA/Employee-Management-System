package com.example.model;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.scene.control.Alert.AlertType;
import javafx.application.Platform;

import java.io.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class profileview {

    @FXML private Label basicsalary;
    @FXML private Label dept;
    @FXML private Label dobLabel;
    @FXML private Label emailLabel;
    @FXML private Label empId;
    @FXML private Label jndate;
    @FXML private Label pfname;
    @FXML private Label phoneLabel;
    @FXML private Label role;
    @FXML private Label displayNameLabel;

    // Editable fields
    @FXML private TextField emailField;
    @FXML private DatePicker dobPicker;
    @FXML private TextField phoneField;
    @FXML private TextField displayNameField;

    // Buttons
    @FXML private Button editEmailBtn;
    @FXML private Button editDobBtn;
    @FXML private Button editPhoneBtn;
    @FXML private Button editNameBtn;
    @FXML private Button saveEditBtn;
    @FXML private Button cancelEditBtn;
    @FXML private Button uploadProfileBtn;
    @FXML private Button uploadCoverBtn;

    @FXML private ImageView imgPf;
    @FXML private ImageView coverImage;

    private User currentUser;
    private String originalEmail;
    private String originalPhone;
    private String originalDisplayName;
    private String originalEmpCode;
    private LocalDate originalDob;
    private DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy");
    private int currentUserId;

    public void setUser(User user) {
        this.currentUser = user;
        if (user != null) {
            this.currentUserId = user.getId();
        }
        Platform.runLater(() -> {
            updateUI();
            loadData();
        });
    }

    private void updateUI() {
        if (currentUser != null) {
            pfname.setText(currentUser.getFullName());
            displayNameLabel.setText(currentUser.getFullName());
            role.setText(currentUser.getRole());
        }
    }

    private void loadData() {
        String sql = """
            SELECT 
                e.emp_code,
                r.fullname,
                r.email,
                d.department_name,
                ro.rolename,
                e.start_date,
                e.salary,
                e.profile_image,
                r.dateofbirth,
                r.phone,
                e.emp_id
            FROM employees e
            JOIN register r ON e.reg_id = r.id
            JOIN roles ro ON e.role_id = ro.role_id
            JOIN departments d ON e.department_id = d.department_id 
            WHERE r.id = ?
        """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, currentUserId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    // Employee ID (emp_code)
                    originalEmpCode = rs.getString("emp_code");
                    empId.setText(originalEmpCode);

                    // Profile image
                    byte[] imgBytes = rs.getBytes("profile_image");
                    if (imgBytes != null && imgBytes.length > 0) {
                        Image profileImage = new Image(new ByteArrayInputStream(imgBytes));
                        imgPf.setImage(profileImage);
                        System.out.println("Profile image loaded, size: " + imgBytes.length);
                    } else {
                        try {
                            Image defaultImg = new Image(getClass().getResourceAsStream("/com/example/model/hrimg.jpg"));
                            if (defaultImg == null) {
                                defaultImg = new Image(getClass().getResourceAsStream("hrimg.jpg"));
                            }
                            imgPf.setImage(defaultImg);
                        } catch (Exception e) {
                            System.err.println("Default image not found: " + e.getMessage());
                        }
                    }

                    // Salary
                    int salary = rs.getInt("salary");
                    basicsalary.setText(String.format("%,d MMK", salary));

                    // Department
                    dept.setText(rs.getString("department_name"));

                    // Date of Birth
                    String dob = rs.getString("dateofbirth");
                    if (dob != null && !dob.isEmpty()) {
                        try {
                            LocalDate dobDate = LocalDate.parse(dob);
                            dobLabel.setText(dobDate.format(dateFormatter));
                            originalDob = dobDate;
                        } catch (Exception e) {
                            dobLabel.setText(dob);
                        }
                    }

                    // Email
                    String email = rs.getString("email");
                    emailLabel.setText(email != null ? email : "Not provided");
                    originalEmail = email;

                    // Join Date
                    Date startDate = rs.getDate("start_date");
                    if (startDate != null) {
                        jndate.setText(startDate.toLocalDate().format(dateFormatter));
                    }

                    // Phone
                    String phone = rs.getString("phone");
                    phoneLabel.setText(phone != null ? phone : "Not provided");
                    originalPhone = phone;

                    // Role
                    role.setText(rs.getString("rolename"));

                    // Display Name
                    originalDisplayName = rs.getString("fullname");
                    displayNameLabel.setText(originalDisplayName);
                    pfname.setText(originalDisplayName);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to load profile data: " + e.getMessage(), AlertType.ERROR);
        }
    }

    @FXML
    private void editEmail() {
        emailField.setText(emailLabel.getText());
        toggleFieldVisibility(emailLabel, emailField, true);
        showSaveCancelButtons();
    }

    @FXML
    private void editDob() {
        if (originalDob != null) {
            dobPicker.setValue(originalDob);
        }
        toggleFieldVisibility(dobLabel, dobPicker, true);
        showSaveCancelButtons();
    }

    @FXML
    private void editPhone() {
        phoneField.setText(phoneLabel.getText());
        toggleFieldVisibility(phoneLabel, phoneField, true);
        showSaveCancelButtons();
    }

    @FXML
    private void editDisplayName() {
        TextInputDialog dialog = new TextInputDialog(pfname.getText());
        dialog.setTitle("Edit Name");
        dialog.setHeaderText("Change Display Name");
        dialog.setContentText("Enter new name:");

        dialog.showAndWait().ifPresent(newName -> {
            if (!newName.trim().isEmpty() && updateDisplayName(newName)) {
                pfname.setText(newName);
                displayNameLabel.setText(newName);
                originalDisplayName = newName;
                showAlert("Success", "Name updated successfully!", AlertType.INFORMATION);
                hideSaveCancelButtons();
            }
        });
    }

    private void toggleFieldVisibility(Label label, Control field, boolean editMode) {
        label.setVisible(!editMode);
        label.setManaged(!editMode);
        field.setVisible(editMode);
        field.setManaged(editMode);
    }

    private void showSaveCancelButtons() {
        saveEditBtn.setVisible(true);
        saveEditBtn.setManaged(true);
        cancelEditBtn.setVisible(true);
        cancelEditBtn.setManaged(true);
    }

    private void hideSaveCancelButtons() {
        saveEditBtn.setVisible(false);
        saveEditBtn.setManaged(false);
        cancelEditBtn.setVisible(false);
        cancelEditBtn.setManaged(false);
    }

    @FXML
    private void saveProfileChanges() {
        boolean hasChanges = false;
        StringBuilder changesSummary = new StringBuilder();

        if (emailField.isVisible() && !emailField.getText().equals(originalEmail)) {
            if (updateEmail(emailField.getText())) {
                emailLabel.setText(emailField.getText());
                originalEmail = emailField.getText();
                hasChanges = true;
                changesSummary.append("• Email updated\n");
            }
            toggleFieldVisibility(emailLabel, emailField, false);
        }

        if (phoneField.isVisible() && !phoneField.getText().equals(originalPhone)) {
            if (updatePhone(phoneField.getText())) {
                phoneLabel.setText(phoneField.getText());
                originalPhone = phoneField.getText();
                hasChanges = true;
                changesSummary.append("• Phone updated\n");
            }
            toggleFieldVisibility(phoneLabel, phoneField, false);
        }

        if (dobPicker.isVisible() && dobPicker.getValue() != null && !dobPicker.getValue().equals(originalDob)) {
            if (updateDob(dobPicker.getValue())) {
                dobLabel.setText(dobPicker.getValue().format(dateFormatter));
                originalDob = dobPicker.getValue();
                hasChanges = true;
                changesSummary.append("• Date of Birth updated\n");
            }
            toggleFieldVisibility(dobLabel, dobPicker, false);
        }

        hideSaveCancelButtons();

        if (hasChanges) {
            showAlert("Success", "Profile updated successfully!\n\n" + changesSummary.toString(), AlertType.INFORMATION);
        } else {
            showAlert("Info", "No changes were made", AlertType.INFORMATION);
        }
    }

    @FXML
    private void cancelEdit() {
        if (emailField.isVisible()) {
            toggleFieldVisibility(emailLabel, emailField, false);
        }
        if (phoneField.isVisible()) {
            toggleFieldVisibility(phoneLabel, phoneField, false);
        }
        if (dobPicker.isVisible()) {
            toggleFieldVisibility(dobLabel, dobPicker, false);
        }
        hideSaveCancelButtons();
        showAlert("Info", "Edit cancelled", AlertType.INFORMATION);
    }

    private boolean updateEmail(String newEmail) {
        String sql = "UPDATE register SET email = ? WHERE id = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newEmail);
            ps.setInt(2, currentUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to update email: " + e.getMessage(), AlertType.ERROR);
            return false;
        }
    }

    private boolean updatePhone(String newPhone) {
        String sql = "UPDATE register SET phone = ? WHERE id = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newPhone);
            ps.setInt(2, currentUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to update phone: " + e.getMessage(), AlertType.ERROR);
            return false;
        }
    }

    private boolean updateDob(LocalDate newDob) {
        String sql = "UPDATE register SET dateofbirth = ? WHERE id = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(newDob));
            ps.setInt(2, currentUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to update date of birth: " + e.getMessage(), AlertType.ERROR);
            return false;
        }
    }

    private boolean updateDisplayName(String newName) {
        String sql = "UPDATE register SET fullname = ? WHERE id = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newName);
            ps.setInt(2, currentUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to update name: " + e.getMessage(), AlertType.ERROR);
            return false;
        }
    }

    @FXML
    private void uploadProfileImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Profile Image");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );

        File selectedFile = fileChooser.showOpenDialog(null);
        if (selectedFile != null) {
            try (FileInputStream fis = new FileInputStream(selectedFile)) {
                byte[] imageBytes = fis.readAllBytes();
                if (updateProfileImage(imageBytes)) {
                    Image newImage = new Image(new ByteArrayInputStream(imageBytes));
                    imgPf.setImage(newImage);
                    showAlert("Success", "Profile picture updated!", AlertType.INFORMATION);
                }
            } catch (IOException e) {
                showAlert("Error", "Failed to load image: " + e.getMessage(), AlertType.ERROR);
            }
        }
    }

    @FXML
    private void uploadCoverImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Cover Image");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg")
        );

        File selectedFile = fileChooser.showOpenDialog(null);
        if (selectedFile != null) {
            try (FileInputStream fis = new FileInputStream(selectedFile)) {
                byte[] imageBytes = fis.readAllBytes();
                if (updateCoverImage(imageBytes)) {
                    Image newImage = new Image(new ByteArrayInputStream(imageBytes));
                    coverImage.setImage(newImage);
                    showAlert("Success", "Cover image updated!", AlertType.INFORMATION);
                }
            } catch (IOException e) {
                showAlert("Error", "Failed to load cover image: " + e.getMessage(), AlertType.ERROR);
            }
        }
    }

    private boolean updateProfileImage(byte[] imageBytes) {
        String sql = "UPDATE employees SET profile_image = ? WHERE reg_id = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBytes(1, imageBytes);
            ps.setInt(2, currentUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to update profile image: " + e.getMessage(), AlertType.ERROR);
            return false;
        }
    }

    private boolean updateCoverImage(byte[] imageBytes) {
        String sql = "UPDATE employees SET cover_image = ? WHERE reg_id = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBytes(1, imageBytes);
            ps.setInt(2, currentUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to update cover image: " + e.getMessage(), AlertType.ERROR);
            return false;
        }
    }

    private void showAlert(String title, String message, AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}