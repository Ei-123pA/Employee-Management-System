package com.example.model;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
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
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class allemplist {

    @FXML private TableColumn<Employee, String> empId;
    @FXML private TableColumn<Employee, String> name;
    @FXML private TableColumn<Employee, String> email;
    @FXML private TableColumn<Employee, String> dpt;
    @FXML private TableColumn<Employee, String> role;
    @FXML private TableColumn<Employee, Double> salary;
    @FXML private TableColumn<Employee, java.sql.Date> jnt;
    @FXML private TableColumn<Employee, Void> act;
    @FXML private TableView<Employee> tableView;
    @FXML private TextField txtSearch;
    @FXML private HBox deptFilterContainer;
    @FXML private Label lblTotalEmployees;
    @FXML private Button btnAddEmployee;
    @FXML private HBox titleBox;

    private ObservableList<Employee> masterList = FXCollections.observableArrayList();
    private ObservableList<Employee> filteredList = FXCollections.observableArrayList();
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
    private ComboBox<String> editStatusCombo;
    private ImageView editProfileImage;
    private File selectedImageFile;
    private Employee currentEditingEmployee;

    @FXML
    public void initialize() {
        setupTable();
        setupColumns();
        setupNameColumn();
        setupActionColumn();
        setupFilterButtons();
        setupSearch();
        loadData();
        createEditDialog();
        setupTitleBar();
    }

    private void setupTitleBar() {
        if (titleBox != null) {
            Button refreshBtn = new Button("🔄 Refresh");
            refreshBtn.setStyle("-fx-background-color: #2ECC71; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 20; -fx-cursor: hand;");
            refreshBtn.setOnMouseEntered(e -> refreshBtn.setStyle("-fx-background-color: #27AE60; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 20; -fx-cursor: hand;"));
            refreshBtn.setOnMouseExited(e -> refreshBtn.setStyle("-fx-background-color: #2ECC71; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 20; -fx-cursor: hand;"));
            refreshBtn.setOnAction(e -> refreshTable());

            titleBox.getChildren().add(refreshBtn);
            titleBox.setSpacing(15);
            titleBox.setAlignment(Pos.CENTER_RIGHT);
        }
    }

    private void setupTable() {
        empId.setCellValueFactory(new PropertyValueFactory<>("empCode"));
        name.setCellValueFactory(new PropertyValueFactory<>("fullname"));
        email.setCellValueFactory(new PropertyValueFactory<>("email"));
        dpt.setCellValueFactory(new PropertyValueFactory<>("departmentName"));
        role.setCellValueFactory(new PropertyValueFactory<>("roleName"));
        salary.setCellValueFactory(new PropertyValueFactory<>("salary"));
        jnt.setCellValueFactory(new PropertyValueFactory<>("startDate"));

        empId.setStyle("-fx-alignment: CENTER_LEFT;-fx-padding: 10 5 10 5;");
        name.setStyle("-fx-alignment: CENTER_LEFT;");
        email.setStyle("-fx-alignment: CENTER_LEFT;");
        dpt.setStyle("-fx-alignment: CENTER_LEFT;");
        role.setStyle("-fx-alignment: CENTER_LEFT;");
        salary.setStyle("-fx-alignment: CENTER_RIGHT;");
        jnt.setStyle("-fx-alignment: CENTER;");
        act.setStyle("-fx-alignment: CENTER;");
    }

    private void setupColumns() {
        salary.setCellFactory(col -> new TableCell<Employee, Double>() {
            @Override
            protected void updateItem(Double price, boolean empty) {
                super.updateItem(price, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(String.format("%,.0f MMK", price));
                }
            }
        });
    }

    private void setupSearch() {
        txtSearch.textProperty().addListener((obs, old, newVal) -> {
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

        for (Employee item : masterList) {
            if (!currentDeptFilter.equals("All") && !item.getDepartmentName().equals(currentDeptFilter)) {
                continue;
            }

            if (!currentSearchText.isEmpty()) {
                if (!item.getEmpCode().toLowerCase().contains(currentSearchText.toLowerCase()) &&
                        !item.getFullname().toLowerCase().contains(currentSearchText.toLowerCase()) &&
                        !item.getDepartmentName().toLowerCase().contains(currentSearchText.toLowerCase()) &&
                        !item.getRoleName().toLowerCase().contains(currentSearchText.toLowerCase())) {
                    continue;
                }
            }

            filteredList.add(item);
        }

        tableView.setItems(filteredList);
        lblTotalEmployees.setText(filteredList.size() + " employee" + (filteredList.size() != 1 ? "s" : ""));
    }

    private void setupNameColumn() {
        name.setCellFactory(col -> new TableCell<Employee, String>() {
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
                Employee emp = getTableRow().getItem();
                label.setText(emp.getFullname());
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

        if (tableView.getScene() != null) {
            editDialog.initOwner(tableView.getScene().getWindow());
        }

        VBox mainContainer = new VBox(20);
        mainContainer.setStyle("-fx-background-color: white; -fx-padding: 25; -fx-background-radius: 15;");
        mainContainer.setPrefWidth(550);

        HBox headerBox = new HBox(10);
        headerBox.setAlignment(Pos.CENTER_LEFT);
        Label headerLabel = new Label("✏️ Edit Employee");
        headerLabel.setStyle("-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button closeBtn = new Button("✕");
        closeBtn.setStyle("-fx-background-color: transparent; -fx-font-size: 16; -fx-cursor: hand; -fx-text-fill: #7f8c8d;");
        closeBtn.setOnAction(e -> editDialog.close());
        headerBox.getChildren().addAll(headerLabel, spacer, closeBtn);

        VBox profileBox = new VBox(10);
        profileBox.setAlignment(Pos.CENTER);

        editProfileImage = new ImageView();
        editProfileImage.setFitHeight(100);
        editProfileImage.setFitWidth(100);
        Circle clip = new Circle(50, 50, 50);
        editProfileImage.setClip(clip);
        editProfileImage.setStyle("-fx-border-color: #9b59b6; -fx-border-width: 3; -fx-border-radius: 50;");

        Button uploadBtn = new Button("📷 Change Photo");
        uploadBtn.setStyle("-fx-background-color: #9b59b6; -fx-text-fill: white; -fx-font-size: 12; -fx-background-radius: 20; -fx-padding: 5 15; -fx-cursor: hand;");
        uploadBtn.setOnAction(e -> uploadEditImage());

        profileBox.getChildren().addAll(editProfileImage, uploadBtn);

        Label infoLabel = new Label("ℹ️ Only Department, Role and Salary can be edited. Other fields are read-only.");
        infoLabel.setStyle("-fx-text-fill: #F39C12; -fx-font-size: 11; -fx-font-style: italic;");
        infoLabel.setAlignment(Pos.CENTER);
        infoLabel.setMaxWidth(Double.MAX_VALUE);

        Separator separator = new Separator();

        GridPane formGrid = new GridPane();
        formGrid.setHgap(15);
        formGrid.setVgap(12);
        formGrid.setPadding(new Insets(10, 0, 10, 0));

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPrefWidth(120);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPrefWidth(350);
        formGrid.getColumnConstraints().addAll(col1, col2);

        // Employee Code (read-only - disabled)
        Label codeLabel = new Label("🆔 Employee Code:");
        codeLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
        editEmpCodeField = new TextField();
        editEmpCodeField.setEditable(false);
        editEmpCodeField.setDisable(true);
        editEmpCodeField.setStyle("-fx-background-color: #f5f5f5; -fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-opacity: 0.7;");
        formGrid.add(codeLabel, 0, 0);
        formGrid.add(editEmpCodeField, 1, 0);

        // Full Name (read-only - disabled)
        Label nameLabel = new Label("👤 Full Name:");
        nameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
        editNameField = new TextField();
        editNameField.setEditable(false);
        editNameField.setDisable(true);
        editNameField.setStyle("-fx-background-color: #f5f5f5; -fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-opacity: 0.7;");
        formGrid.add(nameLabel, 0, 1);
        formGrid.add(editNameField, 1, 1);

        // Email (read-only - disabled)
        Label emailLabel = new Label("📧 Email:");
        emailLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
        editEmailField = new TextField();
        editEmailField.setEditable(false);
        editEmailField.setDisable(true);
        editEmailField.setStyle("-fx-background-color: #f5f5f5; -fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-opacity: 0.7;");
        formGrid.add(emailLabel, 0, 2);
        formGrid.add(editEmailField, 1, 2);

        // Phone (read-only - disabled)
        Label phoneLabel = new Label("📱 Phone:");
        phoneLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
        editPhoneField = new TextField();
        editPhoneField.setEditable(false);
        editPhoneField.setDisable(true);
        editPhoneField.setStyle("-fx-background-color: #f5f5f5; -fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-opacity: 0.7;");
        formGrid.add(phoneLabel, 0, 3);
        formGrid.add(editPhoneField, 1, 3);

        // Department (editable)
        Label deptLabel = new Label("🏢 Department:");
        deptLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
        editDeptCombo = new ComboBox<>();
        editDeptCombo.setStyle("-fx-border-color: #3498DB; -fx-border-radius: 6; -fx-padding: 8; -fx-font-size: 13; -fx-background-color: white;");
        editDeptCombo.setOnAction(e -> loadRolesForEdit());
        formGrid.add(deptLabel, 0, 4);
        formGrid.add(editDeptCombo, 1, 4);

        // Role (editable)
        Label roleLabel = new Label("👔 Role:");
        roleLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
        editRoleCombo = new ComboBox<>();
        editRoleCombo.setStyle("-fx-border-color: #3498DB; -fx-border-radius: 6; -fx-padding: 8; -fx-font-size: 13; -fx-background-color: white;");
        formGrid.add(roleLabel, 0, 5);
        formGrid.add(editRoleCombo, 1, 5);

        // Salary (editable)
        Label salaryLabel = new Label("💰 Salary:");
        salaryLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
        editSalaryField = new TextField();
        editSalaryField.setStyle("-fx-border-color: #3498DB; -fx-border-radius: 6; -fx-padding: 8; -fx-font-size: 13;");
        formGrid.add(salaryLabel, 0, 6);
        formGrid.add(editSalaryField, 1, 6);

        // Start Date (read-only - disabled)
        Label startDateLabel = new Label("📅 Start Date:");
        startDateLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
        editStartDatePicker = new DatePicker();
        editStartDatePicker.setEditable(false);
        editStartDatePicker.setDisable(true);
        editStartDatePicker.setStyle("-fx-background-color: #f5f5f5; -fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-opacity: 0.7;");
        formGrid.add(startDateLabel, 0, 7);
        formGrid.add(editStartDatePicker, 1, 7);

        // Status (read-only - disabled)
        Label statusLabel = new Label("📊 Status:");
        statusLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #555;");
        editStatusCombo = new ComboBox<>();
        editStatusCombo.getItems().addAll("Active", "Inactive");
        editStatusCombo.setEditable(false);
        editStatusCombo.setDisable(true);
        editStatusCombo.setStyle("-fx-background-color: #f5f5f5; -fx-border-color: #ddd; -fx-border-radius: 6; -fx-padding: 8; -fx-opacity: 0.7;");
        formGrid.add(statusLabel, 0, 8);
        formGrid.add(editStatusCombo, 1, 8);

        // Buttons
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 10, 0));

        Button saveBtn = new Button("💾 Save Changes");
        saveBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 25; -fx-cursor: hand;");
        saveBtn.setOnAction(e -> saveEditEmployee());

        Button cancelBtn = new Button("✖ Cancel");
        cancelBtn.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 25; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> editDialog.close());

        buttonBox.getChildren().addAll(saveBtn, cancelBtn);

        mainContainer.getChildren().addAll(headerBox, profileBox, infoLabel, separator, formGrid, buttonBox);

        ScrollPane scrollPane = new ScrollPane(mainContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");

        Scene scene = new Scene(scrollPane, 580, 680);
        editDialog.setScene(scene);
    }

    private void loadRolesForEdit() {
        String department = editDeptCombo.getValue();
        if (department != null && !department.isEmpty()) {
            ObservableList<String> roles = FXCollections.observableArrayList();
            String sql = "SELECT rolename FROM roles WHERE department = ?";
            try (Connection con = dbconnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, department);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    roles.add(rs.getString("rolename"));
                }
                editRoleCombo.setItems(roles);
            } catch (SQLException e) {
                e.printStackTrace();
            }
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

    // ==================== OPEN EDIT DIALOG ====================

    private void openEditEmployee(Employee emp) {
        currentEditingEmployee = emp;

        editEmpCodeField.setText(emp.getEmpCode());
        editNameField.setText(emp.getFullname());
        editEmailField.setText(emp.getEmail());

        loadPhoneFromDatabase(emp.getEmpCode());

        loadDepartmentsForEdit();
        editDeptCombo.setValue(emp.getDepartmentName());
        loadRolesForEdit();
        editRoleCombo.setValue(emp.getRoleName());

        editSalaryField.setText(String.format("%.0f", emp.getSalary()));
        if (emp.getStartDate() != null) {
            editStartDatePicker.setValue(emp.getStartDate().toLocalDate());
        }
        editStatusCombo.setValue("Active");

        if (emp.getProfileImage() != null) {
            editProfileImage.setImage(emp.getProfileImage());
        } else {
            editProfileImage.setImage(null);
        }

        selectedImageFile = null;
        editDialog.showAndWait();
    }

    private void loadPhoneFromDatabase(String empCode) {
        String sql = "SELECT r.phone FROM employees e JOIN register r ON e.reg_id = r.id WHERE e.emp_code = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empCode);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                editPhoneField.setText(rs.getString("phone") != null ? rs.getString("phone") : "");
            }
        } catch (SQLException e) {
            e.printStackTrace();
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

    private void saveEditEmployee() {
        if (currentEditingEmployee == null) return;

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

        double salary;
        try {
            salary = Double.parseDouble(editSalaryField.getText().replace(",", ""));
        } catch (NumberFormatException e) {
            showAlert("Error", "Invalid salary amount");
            return;
        }

        String sql = """
            UPDATE employees e 
            SET 
                e.department_id = (SELECT department_id FROM departments WHERE department_name = ?),
                e.role_id = (SELECT role_id FROM roles WHERE rolename = ?),
                e.salary = ?
            WHERE e.emp_code = ?
        """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, editDeptCombo.getValue());
            ps.setString(2, editRoleCombo.getValue());
            ps.setDouble(3, salary);
            ps.setString(4, currentEditingEmployee.getEmpCode());

            int rows = ps.executeUpdate();

            if (rows > 0 && selectedImageFile != null) {
                updateProfileImage(currentEditingEmployee.getEmpCode(), selectedImageFile);
            }

            showAlert("Success", "Employee updated successfully!");
            editDialog.close();
            loadData();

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

    // ==================== ACTION COLUMN ====================

    private void setupActionColumn() {
        act.setCellFactory(col -> new TableCell<Employee, Void>() {
            private final HBox box = new HBox(8);
            private final Button btnEdit = new Button("✏️ Edit");
            private final Button btnDelete = new Button("🗑️ Resign");

            {
                btnEdit.setStyle("-fx-background-color: #3498DB; -fx-text-fill: white; -fx-font-size: 12; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 6 15; -fx-background-radius: 5;");
                btnEdit.setTooltip(new Tooltip("Edit Employee"));

                btnDelete.setStyle("-fx-background-color: #E74C3C; -fx-text-fill: white; -fx-font-size: 12; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 6 15; -fx-background-radius: 5;");
                btnDelete.setTooltip(new Tooltip("Resign Employee"));

                box.setAlignment(Pos.CENTER);
                box.setSpacing(10);
                box.getChildren().addAll(btnEdit, btnDelete);

                btnEdit.setOnAction(e -> {
                    Employee emp = getTableRow().getItem();
                    if (emp != null) {
                        openEditEmployee(emp);
                    }
                });

                btnDelete.setOnAction(e -> {
                    Employee emp = getTableRow().getItem();
                    if (emp != null) {
                        resignEmployee(emp);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || getTableRow().getItem() == null ? null : box);
            }
        });
    }

    // ==================== RESIGN EMPLOYEE WITH REGISTER TABLE UPDATE ====================

    private void resignEmployee(Employee emp) {
        // Check if already resigned
        if (isAlreadyResigned(emp.getEmpCode())) {
            showAlert("Warning", "Employee " + emp.getFullname() + " has already been resigned!");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Resignation");
        confirm.setHeaderText("Resign Employee: " + emp.getFullname());
        confirm.setContentText("Are you sure you want to resign this employee?\n\n" +
                "┌─────────────────────────────────────┐\n" +
                "│ Employee Code : " + emp.getEmpCode() + "\n" +
                "│ Name          : " + emp.getFullname() + "\n" +
                "│ Department    : " + emp.getDepartmentName() + "\n" +
                "│ Role          : " + emp.getRoleName() + "\n" +
                "└─────────────────────────────────────┘\n\n" +
                "⚠️ This will move the employee to RESIGN table.\n" +
                "⚠️ This action cannot be undone!");

        confirm.initModality(Modality.APPLICATION_MODAL);
        if (tableView.getScene() != null) {
            confirm.initOwner(tableView.getScene().getWindow());
        }

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        // Select resignation date
        DatePicker resignDatePicker = new DatePicker(LocalDate.now());
        Dialog<LocalDate> dateDialog = new Dialog<>();
        dateDialog.setTitle("Resignation Date");
        dateDialog.setHeaderText("Select Effective Resignation Date");
        dateDialog.initModality(Modality.APPLICATION_MODAL);

        if (tableView.getScene() != null) {
            dateDialog.initOwner(tableView.getScene().getWindow());
        }

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));
        content.setAlignment(Pos.CENTER);
        content.getChildren().add(new Label("Choose the date when employee resigned:"));
        content.getChildren().add(resignDatePicker);

        dateDialog.getDialogPane().setContent(content);
        dateDialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dateDialog.setResultConverter(button -> button == ButtonType.OK ? resignDatePicker.getValue() : null);

        Optional<LocalDate> dateResult = dateDialog.showAndWait();
        if (dateResult.isEmpty() || dateResult.get() == null) {
            return;
        }

        LocalDate resignDate = dateResult.get();

        // Get join date from employee table (start_date)
        LocalDate joinDate = emp.getStartDate() != null ? emp.getStartDate().toLocalDate() : null;

        // If join date is null, try to get from database
        if (joinDate == null) {
            String getJoinDateSql = "SELECT start_date FROM employees WHERE emp_code = ?";
            try (Connection con = dbconnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(getJoinDateSql)) {
                ps.setString(1, emp.getEmpCode());
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    joinDate = rs.getDate("start_date") != null ? rs.getDate("start_date").toLocalDate() : null;
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        try (Connection con = dbconnection.getConnection()) {
            con.setAutoCommit(false);

            // Step 1: Get register id from employee
            int regId = 0;
            String getRegIdSql = "SELECT reg_id FROM employees WHERE emp_code = ?";
            try (PreparedStatement ps = con.prepareStatement(getRegIdSql)) {
                ps.setString(1, emp.getEmpCode());
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    regId = rs.getInt("reg_id");
                }
            }

            // Step 2: Update register table status to 'resigned'
            if (regId > 0) {
                String updateRegisterSql = "UPDATE register SET status = 'resign', updated_at = NOW() WHERE id = ?";
                try (PreparedStatement ps = con.prepareStatement(updateRegisterSql)) {
                    ps.setInt(1, regId);
                    ps.executeUpdate();
                    System.out.println("Register table updated to resigned for reg_id: " + regId);
                }
            }

            // Step 3: Insert into resign table
            String insertResignSql = """
                INSERT INTO resign (emp_code, fullname, email, department, role, resign_date, join_date, profileimage)
                SELECT e.emp_code, r.fullname, r.email, d.department_name, ro.rolename, ?, ?, e.profile_image
                FROM employees e
                JOIN register r ON e.reg_id = r.id
                JOIN roles ro ON e.role_id = ro.role_id
                JOIN departments d ON e.department_id = d.department_id
                WHERE e.emp_code = ?
            """;

            try (PreparedStatement psInsert = con.prepareStatement(insertResignSql)) {
                psInsert.setDate(1, java.sql.Date.valueOf(resignDate));
                psInsert.setDate(2, joinDate != null ? java.sql.Date.valueOf(joinDate) : null);
                psInsert.setString(3, emp.getEmpCode());
                int insertCount = psInsert.executeUpdate();

                if (insertCount == 0) {
                    con.rollback();
                    showAlert("Error", "Failed to move employee to resign table.");
                    return;
                }
            }

            // Step 4: Delete from employees table
            String deleteEmployeeSql = "DELETE FROM employees WHERE emp_code = ?";
            try (PreparedStatement psDelete = con.prepareStatement(deleteEmployeeSql)) {
                psDelete.setString(1, emp.getEmpCode());
                int deleteCount = psDelete.executeUpdate();

                if (deleteCount == 0) {
                    con.rollback();
                    showAlert("Error", "Employee not found in employees table.");
                    return;
                }
            }

            con.commit();

            // Calculate working duration for success message
            String durationMsg = "";
            if (joinDate != null) {
                long days = java.time.temporal.ChronoUnit.DAYS.between(joinDate, resignDate);
                long months = days / 30;
                long years = months / 12;
                long remainingMonths = months % 12;

                if (years > 0) {
                    durationMsg = years + " year" + (years > 1 ? "s" : "") + " " + remainingMonths + " month" + (remainingMonths > 1 ? "s" : "");
                } else if (months > 0) {
                    durationMsg = months + " month" + (months > 1 ? "s" : "");
                } else {
                    durationMsg = days + " day" + (days > 1 ? "s" : "");
                }
            }

            showAlert("Success", "Employee resigned successfully!");

            loadData();

        } catch (SQLException ex) {
            ex.printStackTrace();
            showAlert("Error", "Failed to resign employee: " + ex.getMessage());
        }
    }

    private boolean isAlreadyResigned(String empCode) {
        String sql = "SELECT COUNT(*) FROM resign WHERE emp_code = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empCode);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.out.println("Check resigned error: " + e.getMessage());
        }
        return false;
    }

    // ==================== LOAD DATA ====================

    private void loadData() {
        masterList.clear();
        departments.clear();

        String query = """
            SELECT 
                e.emp_code AS empCode,
                r.fullname AS fullname,
                r.email AS email,
                d.department_name AS departmentName,
                ro.rolename AS roleName,
                e.start_date AS startDate,
                e.salary AS salary,
                e.profile_image AS profileImage
            FROM employees e
            JOIN register r ON e.reg_id = r.id
            JOIN roles ro ON e.role_id = ro.role_id
            JOIN departments d ON e.department_id = d.department_id
            ORDER BY e.emp_code
        """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement pst = con.prepareStatement(query);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                byte[] imgBytes = rs.getBytes("profileImage");
                Image profileImg = null;
                if (imgBytes != null && imgBytes.length > 0) {
                    profileImg = new Image(new ByteArrayInputStream(imgBytes));
                }
                String deptName = rs.getString("departmentName");
                departments.add(deptName);
                masterList.add(new Employee(
                        rs.getString("empCode"),
                        rs.getString("fullname"),
                        rs.getString("email"),
                        deptName,
                        rs.getString("roleName"),
                        rs.getDate("startDate"),
                        rs.getDouble("salary"),
                        profileImg
                ));
            }

            deptFilterContainer.getChildren().clear();
            setupFilterButtons();
            loadDepartmentFilters();
            updateFilter();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void refreshTable() {
        loadData();
        showAlert("Refreshed", "Employee list has been refreshed successfully!");
    }

    @FXML
    void addFun(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("notifi.fxml"));
            Parent root = loader.load();
            Stage stage = new Stage();
            stage.setTitle("Approved Employee");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (Exception e) {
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
}