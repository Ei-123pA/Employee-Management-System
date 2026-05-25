package com.example.model;

import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class addempcon {

    @FXML
    private Circle circleBorder;

    @FXML
    private Circle circleClip;

    @FXML
    private ComboBox<String> cmbDepartment;

    @FXML
    private ComboBox<String> cmbRole;

    @FXML
    private DatePicker dpJoinDate;

    @FXML
    private ImageView imgProfile;

    @FXML
    private TextField txtEmail;

    @FXML
    private TextField txtEmpId;

    @FXML
    private TextField txtName;

    @FXML
    private TextField txtPhone;

    @FXML
    private TextField txtSalary;

    private File selectedImage;

    private Button addBtnReference;

    private boolean isEditMode = false;
    private String editingEmpCode;

    private EmployeeAddListener listener;

    @FXML
    private Button save;

    @FXML
    void saveOrUpdate(MouseEvent event) {
        if (isEditMode) {
            updateEmployee();
        } else {
            save(event);
        }
    }

    private void updateEmployee() {
        String sqlRegister = """
            UPDATE register r
            JOIN employees e ON r.id = e.reg_id
            SET r.fullname = ?
            WHERE e.emp_code = ?
        """;

        String sqlEmployee = """
            UPDATE employees
            SET department_id = ?,
                role_id = ?,
                salary = ?,
                profile_image = ?
            WHERE emp_code = ?
        """;

        try (Connection con = dbconnection.getConnection()) {
            con.setAutoCommit(false);

            try (PreparedStatement ps = con.prepareStatement(sqlRegister)) {
                ps.setString(1, txtName.getText());
                ps.setString(2, editingEmpCode);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = con.prepareStatement(sqlEmployee)) {
                ps.setString(1, getDepartmentId(cmbDepartment.getValue()));
                ps.setInt(2, getRoleId(cmbRole.getValue()));
                ps.setBigDecimal(3, new java.math.BigDecimal(txtSalary.getText()));

                if (selectedImage != null) {
                    ps.setBytes(4, imageToBytes(selectedImage));
                } else {
                    ps.setNull(4, java.sql.Types.BLOB);
                }

                ps.setString(5, editingEmpCode);
                ps.executeUpdate();
            }

            con.commit();
            showAlert("Success", "Employee updated successfully");
            ((Stage) txtName.getScene().getWindow()).close();

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Update failed");
        }
    }

    public void enableEditMode(empojo emp) {
        isEditMode = true;
        editingEmpCode = emp.getEmpCode();

        txtEmpId.setText(emp.getEmpCode());
        txtName.setText(emp.getFullName());
        txtEmail.setText(emp.getEmail());
        txtSalary.setText(String.valueOf(emp.getSalary()));

        cmbDepartment.setValue(emp.getDepartment());
        loadRole(emp.getDepartment());
        cmbRole.setValue(emp.getRole());

        if (emp.getProfileImage() != null) {
            imgProfile.setImage(emp.getProfileImage());
        }

        txtEmail.setDisable(true);
        dpJoinDate.setDisable(true);

        save.setText("Update");
    }

    @FXML
    void cancel(MouseEvent event) {
        ((Stage) txtName.getScene().getWindow()).close();
    }

    private void loadRegisterData() {
        String sql = "SELECT * FROM register WHERE id = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, registerId);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                txtName.setText(rs.getString("fullname"));
                txtEmail.setText(rs.getString("email"));
                txtPhone.setText(rs.getString("phone"));
                cmbDepartment.setValue(rs.getString("departments"));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private ObservableList<String> deptlists = FXCollections.observableArrayList();
    private ObservableList<String> rolelists = FXCollections.observableArrayList();

    private void loadData() {
        String query = "SELECT department_name FROM departments";
        deptlists.clear();

        try (Connection con = dbconnection.getConnection();
             PreparedStatement deptStmt = con.prepareStatement(query)) {

            ResultSet deptRs = deptStmt.executeQuery();
            while (deptRs.next()) {
                deptlists.add(deptRs.getString("department_name"));
            }

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void loadRole(String department) {
        String sql = "SELECT rolename FROM roles WHERE department = ?";
        rolelists.clear();

        try (Connection con = dbconnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, department);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                rolelists.add(rs.getString("rolename"));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void initialize() {
        loadData();
        cmbDepartment.setItems(deptlists);

        String selectedDept = cmbDepartment.getValue();
        if (selectedDept != null) {
            loadRole(selectedDept);
            cmbRole.setItems(rolelists);
        }

        cmbDepartment.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                loadRole(newVal);
                cmbRole.setItems(rolelists);
            }
        });
    }

    private int registerId;

    public void setRegisterId(int registerId) {
        this.registerId = registerId;
        loadRegisterData();
    }

    @FXML
    void clear(MouseEvent event) {
        txtSalary.clear();
        cmbRole.getSelectionModel().clearSelection();
        dpJoinDate.setValue(null);
        imgProfile.setImage(null);
        selectedImage = null;
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showEmailNotificationAlert(String employeeName, String employeeEmail) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("📧 Email Notification");
        alert.setHeaderText("✉️ Welcome Email Will Be Sent");
        alert.setContentText(String.format(
                   "     ╔════════════════════════════════════════════════════════════╗\n" +
                        "║                    📧 EMAIL NOTIFICATION                   ║\n" +
                        "╠════════════════════════════════════════════════════════════╣\n" +
                        "║                                                            ║\n" +
                        "║  A welcome email will be sent to:                          ║\n" +
                        "║                                                            ║\n" +
                        "║  👤 To: %s                                                 ║\n" +
                        "║  📧 Email: %s                                              ║\n" +
                        "║                                                            ║\n" +
                        "║  📝 Email Content:                                         ║\n" +
                        "║     • Employee profile created successfully                ║\n" +
                        "║     • Employee Code and login information                  ║\n" +
                        "║                                                            ║\n" +
                        "║  ⚡ Email will be sent in the background.                   ║\n" +
                        "║                                                            ║\n" +
                        "╚════════════════════════════════════════════════════════════╝",
                employeeName, employeeEmail
        ));
        alert.getDialogPane().setPrefWidth(550);
        alert.showAndWait();
    }

    private void showSuccessAlert(String employeeName, String employeeCode, String employeeEmail) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("✅ Success");
        alert.setHeaderText("Employee Added Successfully!");
        alert.setContentText(String.format(
                "╔════════════════════════════════════════════════════════════╗\n" +
                        "║                  ✅ EMPLOYEE ADDED SUCCESS                 ║\n" +
                        "╠════════════════════════════════════════════════════════════╣\n" +
                        "║                                                            ║\n" +
                        "║  👤 Name         : %s                                      ║\n" +
                        "║  🆔 Employee Code: %s                                      ║\n" +
                        "║  📧 Email        : %s                                      ║\n" +
                        "║  🏢 Department   : %s                                      ║\n" +
                        "║  👔 Role         : %s                                      ║\n" +
                        "║  📅 Start Date   : %s                                      ║\n" +
                        "║  💰 Salary       : %,.0f MMK                               ║\n" +
                        "║                                                            ║\n" +
                        "╠════════════════════════════════════════════════════════════╣\n" +
                        "║                                                            ║\n" +
                        "║  📧 A welcome email has been sent to the employee.         ║\n" +
                        "║                                                            ║\n" +
                        "╚════════════════════════════════════════════════════════════╝",
                employeeName, employeeCode, employeeEmail,
                cmbDepartment.getValue(), cmbRole.getValue(),
                dpJoinDate.getValue(), Double.parseDouble(txtSalary.getText())
        ));
        alert.getDialogPane().setPrefWidth(600);
        alert.showAndWait();
    }

    void save(MouseEvent event) {
        if (cmbDepartment.getValue() == null ||
                cmbRole.getValue() == null ||
                dpJoinDate.getValue() == null ||
                txtSalary.getText().isEmpty()) {

            showAlert("Validation Error", "Please fill all required fields.");
            return;
        }

        String insertSQL = """
            INSERT INTO employees
            (emp_id, emp_code, reg_id, role_id, department_id, start_date, salary, profile_image)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(insertSQL)) {

            String departmentId = getDepartmentId(cmbDepartment.getValue());
            int roleId = getRoleId(cmbRole.getValue());
            int registerId = getRegisterId(txtEmail.getText());

            ps.setInt(1, registerId);
            ps.setString(2, txtEmpId.getText());
            ps.setInt(3, registerId);
            ps.setInt(4, roleId);
            ps.setString(5, departmentId);
            ps.setDate(6, java.sql.Date.valueOf(dpJoinDate.getValue()));
            ps.setBigDecimal(7, new java.math.BigDecimal(txtSalary.getText()));

            if (selectedImage != null) {
                ps.setBytes(8, imageToBytes(selectedImage));
            } else {
                ps.setNull(8, java.sql.Types.BLOB);
            }

            ps.executeUpdate();

            // Update notification status in DB
            new activitydao().markActivityCompleted(registerId);

            // Get employee details for success alert
            String employeeName = txtName.getText();
            String employeeCode = txtEmpId.getText();
            String employeeEmail = txtEmail.getText();

            // Show email notification alert first
            showEmailNotificationAlert(employeeName, employeeEmail);

            // Send welcome email in background
            sendWelcomeEmail(employeeEmail, employeeName, employeeCode);

            // Short delay to ensure email sending starts
            PauseTransition pause = new PauseTransition(Duration.millis(500));
            pause.setOnFinished(e -> {
                // Show success alert with all details
                showSuccessAlert(employeeName, employeeCode, employeeEmail);
            });
            pause.play();

            if (listener != null) {
                listener.onEmployeeAdded();
            }

            // Close window after a short delay
            PauseTransition closeDelay = new PauseTransition(Duration.seconds(2));
            closeDelay.setOnFinished(e -> {
                ((Stage) txtName.getScene().getWindow()).close();
            });
            closeDelay.play();

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Database Error", e.getMessage());
        }
    }

    private void sendWelcomeEmail(String toEmail, String name, String code) {
        String subject = "Welcome to the Company - Your Employee Profile Created";

        String emailBody = """
        Dear %s,
        
        We are pleased to inform you that your employee profile has been successfully created in our system.
        
        ┌─────────────────────────────────────────────────────────────┐
        │                    EMPLOYEE DETAILS                         │
        ├─────────────────────────────────────────────────────────────┤
        │                                                             │
        │   Employee Code : %s                                        │
        │   Name          : %s                                        │
        │   Department    : %s                                        │
        │   Role          : %s                                        │
        │   Start Date    : %s                                        │
        │                                                             │
        └─────────────────────────────────────────────────────────────┘
        
        You can now log in to the system using:
        • Username: %s
        • Password: %s (Your Registration Password)
        
        Please keep this information for your records.
        
        If you have any questions, please contact HR department.
        
        Best regards,
        HR Department
        """.formatted(
                name, code, name,
                cmbDepartment.getValue(),
                cmbRole.getValue(),
                dpJoinDate.getValue(),
                name, code
        );

        new Thread(() -> {
            try {
                EmailService.sendEmail(toEmail, subject, emailBody);
                System.out.println("Welcome email sent to: " + toEmail);
            } catch (Exception e) {
                e.printStackTrace();
                System.err.println("Failed to send email to: " + toEmail);
            }
        }).start();
    }

    public interface EmployeeAddListener {
        void onEmployeeAdded();
    }

    public void setEmployeeAddListener(EmployeeAddListener listener) {
        this.listener = listener;
    }

    private byte[] imageToBytes(File file) throws Exception {
        return java.nio.file.Files.readAllBytes(file.toPath());
    }

    private String getDepartmentId(String departmentName) throws SQLException {
        String sql = "SELECT department_id FROM departments WHERE department_name = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, departmentName);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString("department_id");
            }
        }
        throw new SQLException("Department not found");
    }

    private int getRoleId(String roleName) throws SQLException {
        String sql = "SELECT role_id FROM roles WHERE rolename = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, roleName);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt("role_id");
            }
        }
        throw new SQLException("Role not found");
    }

    private int getRegisterId(String email) throws SQLException {
        String sql = "SELECT id FROM register WHERE email = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt("id");
            }
        }
        throw new SQLException("Register ID not found");
    }

    @FXML
    void uploadPhoto(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Profile Photo");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg")
        );

        File file = chooser.showOpenDialog(imgProfile.getScene().getWindow());

        if (file != null) {
            selectedImage = file;
            Image image = new Image(file.toURI().toString());
            imgProfile.setImage(image);

            circleClip.setCenterX(imgProfile.getFitWidth() / 2);
            circleClip.setCenterY(imgProfile.getFitHeight() / 2);
            circleClip.setRadius(imgProfile.getFitWidth() / 2);
        }
    }

    // Getter methods
    public String getTxtEmpId() {
        return txtEmpId.getText();
    }

    public String getTxtName() {
        return txtName.getText();
    }

    public String getTxtEmail() {
        return txtEmail.getText();
    }

    public String getCmbDepartment() {
        return cmbDepartment.getValue();
    }

    public String getCmbRole() {
        return cmbRole.getValue();
    }

    public java.time.LocalDate getDpJoinDate() {
        return dpJoinDate.getValue();
    }

    public double getTxtSalaryDouble() {
        return Double.parseDouble(txtSalary.getText());
    }

    public javafx.scene.image.Image getProfileImage() {
        return imgProfile.getImage();
    }
}