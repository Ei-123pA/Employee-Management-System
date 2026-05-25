package com.example.model;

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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class deparmentscon {

    @FXML private TableColumn<deptandrole, Void> action;
    @FXML private TableColumn<deptandrole, String> colDepartment;
    @FXML private TableColumn<deptandrole, String> colId;
    @FXML private TableColumn<deptandrole, String> colRole;
    @FXML private TableColumn<deptandrole, String> colStatus;
    @FXML private TableView<deptandrole> tblDepartmentRole;
    @FXML private TextField txtSearch;
    @FXML private Button btnAddRole;
    @FXML private Label lblTotalRoles;
    @FXML private ToggleButton btnAll, btnActive, btnInactive;

    private final ObservableList<deptandrole> departmentandroleList = FXCollections.observableArrayList();
    private ObservableList<deptandrole> filteredList = FXCollections.observableArrayList();
    private String currentStatusFilter = "All";
    private String currentSearchText = "";

    @FXML
    public void initialize() {
        // Setup columns
        colId.setCellValueFactory(new PropertyValueFactory<>("deptId"));
        colDepartment.setCellValueFactory(new PropertyValueFactory<>("deptName"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        // Setup status cell (Text only - no background)
        setupStatusCellFactory();

        // Setup action buttons
        addActionButtons();

        // Setup status filter buttons
        setupStatusFilterButtons();

        // Bind data
        tblDepartmentRole.setItems(departmentandroleList);

        // Load data
        loadData();

        // Setup auto-search
        setupSearch();
    }

    private void setupStatusFilterButtons() {
        btnAll.setSelected(true);

        btnAll.setOnAction(e -> {
            currentStatusFilter = "All";
            updateFilter();
            updateButtonStyles(btnAll);
        });

        btnActive.setOnAction(e -> {
            currentStatusFilter = "Active";
            updateFilter();
            updateButtonStyles(btnActive);
        });

        btnInactive.setOnAction(e -> {
            currentStatusFilter = "Inactive";
            updateFilter();
            updateButtonStyles(btnInactive);
        });
    }

    private void updateButtonStyles(ToggleButton selected) {
        String activeStyle = "-fx-background-color: #3498DB; -fx-text-fill: white; -fx-background-radius: 15; -fx-padding: 4 12;";
        String defaultStyle = "-fx-background-color: #E8F0FE; -fx-text-fill: #2C3E50; -fx-background-radius: 15; -fx-padding: 4 12;";

        btnAll.setStyle(defaultStyle);
        btnActive.setStyle(defaultStyle);
        btnInactive.setStyle(defaultStyle);

        selected.setStyle(activeStyle);
    }

    private void setupStatusCellFactory() {
        colStatus.setCellFactory(col -> new TableCell<deptandrole, String>() {
            private final Label statusLabel = new Label();
            {
                statusLabel.setAlignment(Pos.CENTER);
                statusLabel.setMaxWidth(Double.MAX_VALUE);
                statusLabel.setStyle("-fx-padding: 4 12; -fx-font-weight: bold; -fx-font-size: 12px; -fx-background-color: transparent;");
                setGraphic(statusLabel);
            }

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                } else {
                    statusLabel.setText(status);
                    if ("Active".equalsIgnoreCase(status) || status.contains("Active")) {
                        statusLabel.setStyle("-fx-text-fill: #27AE60; -fx-padding: 4 12; -fx-font-weight: bold; -fx-font-size: 12px; -fx-background-color: transparent;");
                    } else {
                        statusLabel.setStyle("-fx-text-fill: #E74C3C; -fx-padding: 4 12; -fx-font-weight: bold; -fx-font-size: 12px; -fx-background-color: transparent;");
                    }
                    setGraphic(statusLabel);
                    setText(null);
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

    private void updateFilter() {
        filteredList.clear();

        for (deptandrole item : departmentandroleList) {
            // Apply status filter
            if (!currentStatusFilter.equals("All")) {
                String status = item.getStatus();
                if (currentStatusFilter.equals("Active") && !status.contains("Active")) {
                    continue;
                }
                if (currentStatusFilter.equals("Inactive") && !status.equals("Inactive")) {
                    continue;
                }
            }

            // Apply search filter
            if (!currentSearchText.isEmpty()) {
                if (!item.getDeptName().toLowerCase().contains(currentSearchText.toLowerCase()) &&
                        !item.getRole().toLowerCase().contains(currentSearchText.toLowerCase()) &&
                        !item.getDeptId().toLowerCase().contains(currentSearchText.toLowerCase())) {
                    continue;
                }
            }

            filteredList.add(item);
        }

        tblDepartmentRole.setItems(filteredList);
        updateTotalCount(filteredList.size());
    }

    private void updateTotalCount(int count) {
        lblTotalRoles.setText(count + " role" + (count != 1 ? "s" : ""));
    }

    @FXML
    void openAddRole(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("rolepopup.fxml"));
            Parent root = loader.load();

            rolepopup controller = loader.getController();
            controller.setMainController(this);

            Stage stage = new Stage();
            stage.setTitle("Add Role");
            stage.setScene(new Scene(root));
            stage.initModality(javafx.stage.Modality.WINDOW_MODAL);
            stage.showAndWait();

            loadData(); // Auto refresh

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Check if a role has employees assigned
     */
    private boolean hasEmployeesForRole(String departmentName, String roleName) {
        String sql = "SELECT COUNT(*) FROM employees e " +
                "INNER JOIN roles r ON r.role_id = e.role_id " +
                "WHERE r.department = ? AND r.rolename = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, departmentName);
            ps.setString(2, roleName);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Get role status based on employee count
     */
    private String getRoleStatus(String departmentName, String roleName, String dbStatus) {
        boolean hasEmployees = hasEmployeesForRole(departmentName, roleName);
        if (hasEmployees) {
            return "Active";
        } else {
            return "Inactive";
        }
    }

    public void loadData() {
        departmentandroleList.clear();

        String sql = "SELECT d.department_id, d.department_name, r.rolename, r.status as role_status " +
                "FROM departments d " +
                "INNER JOIN roles r ON r.department = d.department_name " +
                "ORDER BY d.department_name, r.rolename";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String departmentName = rs.getString("department_name");
                String roleName = rs.getString("rolename");
                String dbStatus = rs.getString("role_status");
                if (dbStatus == null) dbStatus = "Active";

                // Check if role has employees
                String displayStatus = getRoleStatus(departmentName, roleName, dbStatus);

                departmentandroleList.add(new deptandrole(
                        rs.getString("department_id"),
                        departmentName,
                        roleName,
                        "Action",
                        displayStatus
                ));
            }

            updateFilter(); // Apply current filters

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void addActionButtons() {
        action.setCellFactory(param -> new TableCell<>() {
            private final Button btnEdit = new Button("\u270F");
            private final Button btnDelete = new Button("\uD83D\uDDD1");
            private final HBox hbox = new HBox(8, btnEdit, btnDelete);

            {
                btnEdit.setStyle("-fx-background-color: #3498DB; -fx-text-fill: white; -fx-font-size: 12; -fx-cursor: hand; -fx-padding: 5 15; -fx-background-radius: 4;");
                btnDelete.setStyle("-fx-background-color: #E74C3C; -fx-text-fill: white; -fx-font-size: 12; -fx-cursor: hand; -fx-padding: 5 15; -fx-background-radius: 4;");
                hbox.setAlignment(Pos.CENTER);

                btnEdit.setOnAction(e -> {
                    deptandrole data = getTableView().getItems().get(getIndex());
                    showEditDialog(data);
                });

                btnDelete.setOnAction(e -> {
                    deptandrole data = getTableView().getItems().get(getIndex());
                    deleteRole(data);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : hbox);
            }
        });
    }

    private void deleteRole(deptandrole data) {
        // Check if role has employees
        if (hasEmployeesForRole(data.getDeptName(), data.getRole())) {
            showAlert("Cannot Delete", "This role has employees assigned!", Alert.AlertType.WARNING);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText(null);
        confirm.setContentText("Delete role '" + data.getRole() + "'?");

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            String sql = "DELETE FROM roles WHERE department = ? AND rolename = ?";
            try (Connection con = dbconnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, data.getDeptName());
                ps.setString(2, data.getRole());
                ps.executeUpdate();
                loadData(); // Auto refresh
                showAlert("Success", "Role deleted!", Alert.AlertType.INFORMATION);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void showEditDialog(deptandrole data) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Role");
        dialog.setHeaderText(null);

        ButtonType btnUpdate = new ButtonType("Update", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnCancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(btnUpdate, btnCancel);

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));
        content.setPrefWidth(350);

        Label deptLabel = new Label("Department:");
        deptLabel.setStyle("-fx-font-weight: bold;");
        TextField txtDept = new TextField(data.getDeptName());
        txtDept.setEditable(false);
        txtDept.setStyle("-fx-background-color: #F5F5F5;");

        Label roleLabel = new Label("Role Name:");
        roleLabel.setStyle("-fx-font-weight: bold;");
        TextField txtRole = new TextField(data.getRole());

        Label statusLabel = new Label("Status:");
        statusLabel.setStyle("-fx-font-weight: bold;");
        ComboBox<String> cmbStatus = new ComboBox<>();
        cmbStatus.getItems().addAll("Active", "Inactive");

        // Show current status (without checking employees for edit dialog)
        String currentStatus = data.getStatus().contains("Active") ? "Active" : "Inactive";
        cmbStatus.setValue(currentStatus);

        content.getChildren().addAll(deptLabel, txtDept, roleLabel, txtRole, statusLabel, cmbStatus);
        dialog.getDialogPane().setContent(content);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == btnUpdate && !txtRole.getText().trim().isEmpty()) {
            updateRole(data, txtRole.getText().trim(), cmbStatus.getValue());
        }
    }

    private void updateRole(deptandrole data, String newRole, String newStatus) {
        String sql = "UPDATE roles SET rolename = ?, status = ? WHERE department = ? AND rolename = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newRole);
            ps.setString(2, newStatus);
            ps.setString(3, data.getDeptName());
            ps.setString(4, data.getRole());
            ps.executeUpdate();
            loadData(); // Auto refresh
            showAlert("Success", "Role updated!", Alert.AlertType.INFORMATION);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}