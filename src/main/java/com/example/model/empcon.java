package com.example.model;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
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
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;

public class empcon implements Initializable {

    @FXML private TableView<empojo> emplists;
    @FXML private TableColumn<empojo, String> empid;
    @FXML private TableColumn<empojo, String> name;
    @FXML private TableColumn<empojo, String> email;
    @FXML private TableColumn<empojo, String> dept;
    @FXML private TableColumn<empojo, String> role;
    @FXML private TableColumn<empojo, String> joindate;
    // action column removed
    @FXML private TextField txtFilter;
    @FXML private HBox deptFilterContainer;
    @FXML private Label lblTotalEmployees;
    @FXML private Button btnAddEmployee;

    private final ObservableList<empojo> employeeList = FXCollections.observableArrayList();
    private ObservableList<empojo> filteredList = FXCollections.observableArrayList();
    private String currentDeptFilter = "All";
    private String currentSearchText = "";
    private Set<String> departments = new HashSet<>();
    private ToggleButton btnAllDepts;

    // Edit dialog components
    private Stage editDialog;
    private TextField editEmpCodeField;
    private TextField editNameField;
    private TextField editEmailField;
    private TextField editPhoneField;
    private ComboBox<String> editDeptCombo;
    private ComboBox<String> editRoleCombo;
    private TextField editSalaryField;
    private DatePicker editStartDatePicker;
    private ImageView editProfileImage;
    private File selectedImageFile;
    private empojo currentEditingEmployee;
    private ObservableList<String> roleList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        setupColumns();
        setupNameColumn();
        setupFilterButtons();
        setupSearch();
        loadEmployees();
        createEditDialog();
    }

    private void setupColumns() {
        empid.setCellValueFactory(new PropertyValueFactory<>("empCode"));
        name.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        email.setCellValueFactory(new PropertyValueFactory<>("email"));
        dept.setCellValueFactory(new PropertyValueFactory<>("department"));
        role.setCellValueFactory(new PropertyValueFactory<>("role"));
        joindate.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        // action column removed

        empid.setStyle("-fx-alignment: CENTER_LEFT;-fx-padding: 10 5 10 5;");
        name.setStyle("-fx-alignment: CENTER_LEFT;");
        email.setStyle("-fx-alignment: CENTER_LEFT;");
        dept.setStyle("-fx-alignment: CENTER_LEFT;");
        role.setStyle("-fx-alignment: CENTER_LEFT;");
        joindate.setStyle("-fx-alignment: CENTER;");
    }

    private void setupSearch() {
        txtFilter.textProperty().addListener((obs, old, newVal) -> {
            currentSearchText = newVal == null ? "" : newVal;
            updateFilter();
        });
    }

    private void setupFilterButtons() {
        btnAllDepts = new ToggleButton("All");
        btnAllDepts.setStyle("-fx-background-color: #3498DB; -fx-text-fill: white; -fx-background-radius: 15; -fx-padding: 4 12; -fx-font-size: 12px;");
        btnAllDepts.setSelected(true);
        btnAllDepts.setOnAction(e -> {
            currentDeptFilter = "All";
            updateFilter();
            updateDeptButtonStyles(btnAllDepts);
        });
        deptFilterContainer.getChildren().add(btnAllDepts);
    }

    private void updateDeptButtonStyles(ToggleButton selected) {
        String activeStyle = "-fx-background-color: #3498DB; -fx-text-fill: white; -fx-background-radius: 15; -fx-padding: 4 12; -fx-font-size: 12px;";
        String defaultStyle = "-fx-background-color: #E8F0FE; -fx-text-fill: #2C3E50; -fx-background-radius: 15; -fx-padding: 4 12; -fx-font-size: 12px;";

        for (javafx.scene.Node node : deptFilterContainer.getChildren()) {
            if (node instanceof ToggleButton) {
                ((ToggleButton) node).setStyle(defaultStyle);
            }
        }
        selected.setStyle(activeStyle);
    }

    private void loadDepartmentFilters() {
        for (String deptName : departments) {
            ToggleButton btn = new ToggleButton(deptName);
            btn.setStyle("-fx-background-color: #E8F0FE; -fx-text-fill: #2C3E50; -fx-background-radius: 15; -fx-padding: 4 12; -fx-font-size: 12px;");
            btn.setOnAction(e -> {
                currentDeptFilter = deptName;
                updateFilter();
                updateDeptButtonStyles(btn);
            });
            deptFilterContainer.getChildren().add(btn);
        }
    }

    private void updateFilter() {
        filteredList.clear();

        for (empojo item : employeeList) {
            if (!currentDeptFilter.equals("All") && !item.getDepartment().equals(currentDeptFilter)) {
                continue;
            }

            if (!currentSearchText.isEmpty()) {
                if (!item.getEmpCode().toLowerCase().contains(currentSearchText.toLowerCase()) &&
                        !item.getDepartment().toLowerCase().contains(currentSearchText.toLowerCase()) &&
                        !item.getRole().toLowerCase().contains(currentSearchText.toLowerCase()) &&
                        !item.getFullName().toLowerCase().contains(currentSearchText.toLowerCase())) {
                    continue;
                }
            }

            filteredList.add(item);
        }

        emplists.setItems(filteredList);
        lblTotalEmployees.setText(filteredList.size() + " employee" + (filteredList.size() != 1 ? "s" : ""));
    }

    private void loadEmployees() {
        employeeList.clear();
        departments.clear();

        String sql = """
                SELECT
                    e.emp_code,
                    r.fullname,
                    r.email,
                    r.phone,
                    d.department_name,
                    ro.rolename,
                    e.start_date,
                    COALESCE(e.salary, 0) as salary,
                    e.profile_image
                FROM employees e
                JOIN register r ON e.reg_id = r.id
                JOIN roles ro ON e.role_id = ro.role_id
                JOIN departments d ON e.department_id = d.department_id
                ORDER BY e.emp_code
            """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                byte[] imgBytes = rs.getBytes("profile_image");
                Image profileImage = null;
                if (imgBytes != null && imgBytes.length > 0) {
                    profileImage = new Image(new ByteArrayInputStream(imgBytes));
                }

                String deptName = rs.getString("department_name");
                departments.add(deptName);

                String phone = rs.getString("phone");
                double salary = rs.getDouble("salary");

                employeeList.add(new empojo(
                        rs.getString("emp_code"),
                        rs.getString("fullname"),
                        rs.getString("email"),
                        deptName,
                        rs.getString("rolename"),
                        rs.getDate("start_date").toLocalDate(),
                        null,  // action removed
                        profileImage,
                        phone,
                        salary
                ));
            }

            deptFilterContainer.getChildren().clear();
            setupFilterButtons();
            loadDepartmentFilters();
            updateFilter();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void setupNameColumn() {
        name.setCellFactory(col -> new TableCell<>() {
            private final HBox box = new HBox(10);
            private final ImageView avatar = new ImageView();
            private final Label label = new Label();

            {
                avatar.setFitWidth(32);
                avatar.setFitHeight(32);
                avatar.setClip(new Circle(16, 16, 16));
                box.setAlignment(Pos.CENTER_LEFT);
                box.getChildren().addAll(avatar, label);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow().getItem() == null) {
                    setGraphic(null);
                    return;
                }
                empojo emp = getTableRow().getItem();
                label.setText(emp.getFullName());
                if (emp.getProfileImage() != null) {
                    avatar.setImage(emp.getProfileImage());
                } else {
                    try {
                        avatar.setImage(new Image(getClass().getResourceAsStream("/images/default.png")));
                    } catch (Exception e) {
                        avatar.setImage(null);
                    }
                }
                setGraphic(box);
            }
        });
    }

    // ==================== CREATE EDIT DIALOG ====================

    private void createEditDialog() {
        editDialog = new Stage();
        editDialog.initModality(Modality.APPLICATION_MODAL);
        editDialog.setTitle("Edit Employee");
        editDialog.setResizable(false);

        if (emplists.getScene() != null) {
            editDialog.initOwner(emplists.getScene().getWindow());
        }

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: white; -fx-background: white;");

        VBox mainContainer = new VBox(20);
        mainContainer.setStyle("-fx-background-color: white; -fx-padding: 25; -fx-background-radius: 15;");
        mainContainer.setPrefWidth(550);

        // Header
        HBox headerBox = new HBox(10);
        headerBox.setAlignment(Pos.CENTER_LEFT);
        Label headerLabel = new Label("✏️ Edit Employee");
        headerLabel.setStyle("-fx-font-size: 22; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button closeBtn = new Button("✕");
        closeBtn.setStyle("-fx-background-color: transparent; -fx-font-size: 18; -fx-cursor: hand; -fx-text-fill: #7f8c8d;");
        closeBtn.setOnAction(e -> editDialog.close());
        headerBox.getChildren().addAll(headerLabel, spacer, closeBtn);

        // Profile Image Section
        VBox profileBox = new VBox(10);
        profileBox.setAlignment(Pos.CENTER);

        StackPane imageContainer = new StackPane();
        editProfileImage = new ImageView();
        editProfileImage.setFitHeight(100);
        editProfileImage.setFitWidth(100);
        Circle clip = new Circle(50, 50, 50);
        editProfileImage.setClip(clip);
        editProfileImage.setStyle("-fx-border-color: #9b59b6; -fx-border-width: 3; -fx-border-radius: 50;");

        Button uploadBtn = new Button("📷 Change Photo");
        uploadBtn.setStyle("-fx-background-color: #9b59b6; -fx-text-fill: white; -fx-font-size: 12; -fx-background-radius: 20; -fx-padding: 5 15; -fx-cursor: hand;");
        uploadBtn.setOnAction(e -> uploadEditImage());

        imageContainer.getChildren().add(editProfileImage);
        profileBox.getChildren().addAll(imageContainer, uploadBtn);

        Separator separator = new Separator();
        separator.setPadding(new Insets(10, 0, 15, 0));

        // Form Grid
        GridPane formGrid = new GridPane();
        formGrid.setHgap(15);
        formGrid.setVgap(12);
        formGrid.setPadding(new Insets(10, 0, 10, 0));

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPrefWidth(120);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPrefWidth(350);
        formGrid.getColumnConstraints().addAll(col1, col2);

        // Employee Code
        Label codeLabel = new Label("🆔 Employee Code:");
        codeLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555; -fx-font-size: 13;");
        editEmpCodeField = new TextField();
        editEmpCodeField.setEditable(false);
        editEmpCodeField.setStyle("-fx-background-color: #f5f5f5; -fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-font-size: 13;");
        formGrid.add(codeLabel, 0, 0);
        formGrid.add(editEmpCodeField, 1, 0);

        // Full Name
        Label nameLabel = new Label("👤 Full Name:");
        nameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555; -fx-font-size: 13;");
        editNameField = new TextField();
        editNameField.setPromptText("Enter full name");
        editNameField.setStyle("-fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-font-size: 13;");
        formGrid.add(nameLabel, 0, 1);
        formGrid.add(editNameField, 1, 1);

        // Email
        Label emailLabel = new Label("📧 Email:");
        emailLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555; -fx-font-size: 13;");
        editEmailField = new TextField();
        editEmailField.setPromptText("Enter email address");
        editEmailField.setStyle("-fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-font-size: 13;");
        formGrid.add(emailLabel, 0, 2);
        formGrid.add(editEmailField, 1, 2);

        // Phone
        Label phoneLabel = new Label("📱 Phone:");
        phoneLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555; -fx-font-size: 13;");
        editPhoneField = new TextField();
        editPhoneField.setPromptText("Enter phone number");
        editPhoneField.setStyle("-fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-font-size: 13;");
        formGrid.add(phoneLabel, 0, 3);
        formGrid.add(editPhoneField, 1, 3);

        // Department
        Label deptLabel = new Label("🏢 Department:");
        deptLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555; -fx-font-size: 13;");
        editDeptCombo = new ComboBox<>();
        editDeptCombo.setPromptText("Select department");
        editDeptCombo.setStyle("-fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-font-size: 13;");
        editDeptCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                loadRolesForEdit(newVal);
            }
        });
        formGrid.add(deptLabel, 0, 4);
        formGrid.add(editDeptCombo, 1, 4);

        // Role
        Label roleLabel = new Label("👔 Role:");
        roleLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555; -fx-font-size: 13;");
        editRoleCombo = new ComboBox<>();
        editRoleCombo.setPromptText("Select role");
        editRoleCombo.setStyle("-fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-font-size: 13;");
        formGrid.add(roleLabel, 0, 5);
        formGrid.add(editRoleCombo, 1, 5);

        // Salary
        Label salaryLabel = new Label("💰 Salary:");
        salaryLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555; -fx-font-size: 13;");
        editSalaryField = new TextField();
        editSalaryField.setPromptText("Enter salary amount");
        editSalaryField.setStyle("-fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-font-size: 13;");
        formGrid.add(salaryLabel, 0, 6);
        formGrid.add(editSalaryField, 1, 6);

        // Start Date
        Label startDateLabel = new Label("📅 Start Date:");
        startDateLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555; -fx-font-size: 13;");
        editStartDatePicker = new DatePicker();
        editStartDatePicker.setPromptText("Select start date");
        editStartDatePicker.setStyle("-fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-font-size: 13;");
        formGrid.add(startDateLabel, 0, 7);
        formGrid.add(editStartDatePicker, 1, 7);

        // Buttons
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(25, 0, 10, 0));

        Button saveBtn = new Button("💾 Save Changes");
        saveBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 10 30; -fx-background-radius: 25; -fx-cursor: hand;");
        saveBtn.setOnAction(e -> saveEditEmployee());

        Button cancelBtn = new Button("✖ Cancel");
        cancelBtn.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 10 30; -fx-background-radius: 25; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> editDialog.close());

        buttonBox.getChildren().addAll(saveBtn, cancelBtn);

        mainContainer.getChildren().addAll(headerBox, profileBox, separator, formGrid, buttonBox);
        scrollPane.setContent(mainContainer);

        Scene scene = new Scene(scrollPane, 580, 680);
        editDialog.setScene(scene);
    }

    private void loadRolesForEdit(String department) {
        if (department != null && !department.isEmpty()) {
            roleList.clear();
            String sql = "SELECT rolename FROM roles WHERE department = ?";
            try (Connection con = dbconnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, department);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    roleList.add(rs.getString("rolename"));
                }
                editRoleCombo.setItems(roleList);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void loadDepartmentsForEdit() {
        ObservableList<String> depts = FXCollections.observableArrayList();
        String sql = "SELECT department_name FROM departments ORDER BY department_name";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                depts.add(rs.getString("department_name"));
            }
            editDeptCombo.setItems(depts);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void uploadEditImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Profile Image");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg")
        );
        File file = fileChooser.showOpenDialog(editDialog);
        if (file != null) {
            selectedImageFile = file;
            Image img = new Image(file.toURI().toString());
            editProfileImage.setImage(img);
        }
    }

    private void openEditEmployee(empojo emp) {
        currentEditingEmployee = emp;

        editEmpCodeField.setText(emp.getEmpCode());
        editNameField.setText(emp.getFullName());
        editEmailField.setText(emp.getEmail());
        editPhoneField.setText(emp.getPhone() != null ? emp.getPhone() : "");

        loadDepartmentsForEdit();
        editDeptCombo.setValue(emp.getDepartment());
        loadRolesForEdit(emp.getDepartment());
        editRoleCombo.setValue(emp.getRole());

        editSalaryField.setText(String.format("%.0f", emp.getSalary()));
        if (emp.getStartDate() != null) {
            editStartDatePicker.setValue(emp.getStartDate());
        }

        if (emp.getProfileImage() != null) {
            editProfileImage.setImage(emp.getProfileImage());
        } else {
            editProfileImage.setImage(null);
        }

        selectedImageFile = null;
        editDialog.showAndWait();
        loadEmployees();
    }

    private void saveEditEmployee() {
        if (currentEditingEmployee == null) return;

        if (editNameField.getText().isEmpty()) {
            showAlert("Validation Error", "Please enter employee name");
            return;
        }
        if (editDeptCombo.getValue() == null) {
            showAlert("Validation Error", "Please select department");
            return;
        }
        if (editRoleCombo.getValue() == null) {
            showAlert("Validation Error", "Please select role");
            return;
        }
        if (editSalaryField.getText().isEmpty()) {
            showAlert("Validation Error", "Please enter salary");
            return;
        }
        if (editStartDatePicker.getValue() == null) {
            showAlert("Validation Error", "Please select start date");
            return;
        }

        String sql = """
            UPDATE employees e 
            JOIN register r ON e.reg_id = r.id
            SET 
                r.fullname = ?,
                r.email = ?,
                r.phone = ?,
                e.department_id = (SELECT department_id FROM departments WHERE department_name = ?),
                e.role_id = (SELECT role_id FROM roles WHERE rolename = ?),
                e.salary = ?,
                e.start_date = ?
            WHERE e.emp_code = ?
        """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, editNameField.getText().trim());
            ps.setString(2, editEmailField.getText().trim());
            ps.setString(3, editPhoneField.getText().trim());
            ps.setString(4, editDeptCombo.getValue());
            ps.setString(5, editRoleCombo.getValue());
            ps.setDouble(6, Double.parseDouble(editSalaryField.getText().replace(",", "")));
            ps.setDate(7, java.sql.Date.valueOf(editStartDatePicker.getValue()));
            ps.setString(8, currentEditingEmployee.getEmpCode());

            int rows = ps.executeUpdate();

            if (rows > 0 && selectedImageFile != null) {
                updateProfileImage(currentEditingEmployee.getEmpCode(), selectedImageFile);
            }

            showAlert("Success", "Employee updated successfully!");
            editDialog.close();
            loadEmployees();

        } catch (NumberFormatException e) {
            showAlert("Error", "Invalid salary amount");
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Update failed: " + e.getMessage());
        }
    }

    private void updateProfileImage(String empCode, File imageFile) throws Exception {
        byte[] imageBytes = java.nio.file.Files.readAllBytes(imageFile.toPath());
        String sql = "UPDATE employees SET profile_image = ? WHERE emp_code = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBytes(1, imageBytes);
            ps.setString(2, empCode);
            ps.executeUpdate();
        }
    }

    private void showAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}