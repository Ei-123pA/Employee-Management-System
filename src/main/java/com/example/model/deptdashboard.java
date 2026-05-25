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

public class deptdashboard {

    @FXML private TableColumn<deptandrole, String> action;
    @FXML private TableColumn<deptandrole, String> deptId;
    @FXML private TableColumn<deptandrole, String> deptName;
    @FXML private TableColumn<deptandrole, String> deptStatus;
    @FXML private TableView<deptandrole> tblDepartmentRole;
    @FXML private TextField txtSearch;
    @FXML private Button btnAddDepartment;
    @FXML private ToggleButton btnAll, btnActive, btnInactive;

    private final ObservableList<deptandrole> departmentList = FXCollections.observableArrayList();
    private ObservableList<deptandrole> filteredList = FXCollections.observableArrayList();
    private String currentStatusFilter = "All";
    private String currentSearchText = "";

    @FXML
    public void initialize() {
        deptId.setCellValueFactory(new PropertyValueFactory<>("deptId"));
        deptName.setCellValueFactory(new PropertyValueFactory<>("deptName"));
        deptStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        setupStatusCellFactory();
        setupActionButtons();
        setupStatusFilterButtons();
        setupSearch();

        tblDepartmentRole.setItems(departmentList);
        loadDepartments();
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
        String activeStyle = "-fx-background-color: #3498DB; -fx-text-fill: white; -fx-background-radius: 15; -fx-padding: 4 12; -fx-font-size: 12px;";
        String defaultStyle = "-fx-background-color: #E8F0FE; -fx-text-fill: #2C3E50; -fx-background-radius: 15; -fx-padding: 4 12; -fx-font-size: 12px;";

        btnAll.setStyle(defaultStyle);
        btnActive.setStyle(defaultStyle);
        btnInactive.setStyle(defaultStyle);

        selected.setStyle(activeStyle);
    }

    private void setupStatusCellFactory() {
        deptStatus.setCellFactory(col -> new TableCell<deptandrole, String>() {
            private final Label statusLabel = new Label();
            {
                statusLabel.setAlignment(Pos.CENTER);
                statusLabel.setMaxWidth(Double.MAX_VALUE);
                statusLabel.setStyle("-fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold; -fx-font-size: 12px;");
                setGraphic(statusLabel);
            }

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                } else {
                    statusLabel.setText(status);
                    if (status.contains("Active") || status.equalsIgnoreCase("Active")) {
                        statusLabel.setStyle("-fx-background-color: #D4EDDA; -fx-text-fill: #155724; -fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold;");
                    } else {
                        statusLabel.setStyle("-fx-background-color: #F8D7DA; -fx-text-fill: #721C24; -fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold;");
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

        for (deptandrole item : departmentList) {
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
                        !item.getDeptId().toLowerCase().contains(currentSearchText.toLowerCase())) {
                    continue;
                }
            }

            filteredList.add(item);
        }

        tblDepartmentRole.setItems(filteredList);
    }

    @FXML
    void openAddDepartment(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("departmentpopup.fxml"));
            Parent root = loader.load();

            deptpopup controller = loader.getController();
            controller.setDeptController(this);

            Stage stage = new Stage();
            stage.setTitle("Add Department");
            stage.setScene(new Scene(root));
            stage.initModality(javafx.stage.Modality.WINDOW_MODAL);
            stage.showAndWait();

            loadDepartments(); // Auto refresh

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void loadDepartments() {
        departmentList.clear();

        String sql = "SELECT department_id, department_name FROM departments ORDER BY department_name";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String deptId = rs.getString("department_id");
                String deptName = rs.getString("department_name");

                // ✅ Get dynamic status based on employee count
                String displayStatus = getDepartmentStatus(deptId);

                departmentList.add(new deptandrole(deptId, deptName, "Action", displayStatus));
            }

            updateFilter();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * ✅ Get department status based on employee count
     * - If department has employees → "Active (Has Employees)"
     * - If department has no employees → "Inactive"
     */
    private String getDepartmentStatus(String deptId) {
        String checkSql = "SELECT COUNT(*) FROM employees WHERE department_id = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(checkSql)) {
            ps.setString(1, deptId);
            ResultSet rs = ps.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                return "Active";
            } else {
                return "Inactive";
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "Inactive";
    }

    private void setupActionButtons() {
        action.setCellFactory(col -> new TableCell<deptandrole, String>() {
            private final Button btnEdit = new Button("✏️");
            private final Button btnDelete = new Button("🗑️");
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
                    deleteDepartment(data);
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : hbox);
            }
        });
    }

    private void showEditDialog(deptandrole data) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Department");
        dialog.setHeaderText(null);

        ButtonType btnUpdate = new ButtonType("Update", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnCancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(btnUpdate, btnCancel);

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));
        content.setPrefWidth(350);

        Label idLabel = new Label("Department ID:");
        idLabel.setStyle("-fx-font-weight: bold;");
        TextField txtId = new TextField(data.getDeptId());
        txtId.setEditable(false);
        txtId.setStyle("-fx-background-color: #F5F5F5;");

        Label nameLabel = new Label("Department Name:");
        nameLabel.setStyle("-fx-font-weight: bold;");
        TextField txtName = new TextField(data.getDeptName());

        content.getChildren().addAll(idLabel, txtId, nameLabel, txtName);
        dialog.getDialogPane().setContent(content);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == btnUpdate && !txtName.getText().trim().isEmpty()) {
            updateDepartment(data, txtName.getText().trim());
        }
    }

    private void updateDepartment(deptandrole data, String newName) {
        String sql = "UPDATE departments SET department_name = ? WHERE department_id = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newName);
            ps.setString(2, data.getDeptId());
            ps.executeUpdate();
            loadDepartments();
            showAlert("Success", "Department updated successfully!", Alert.AlertType.INFORMATION);
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to update department: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void deleteDepartment(deptandrole data) {
        // ✅ Check if department has employees before deleting
        String checkSql = "SELECT COUNT(*) FROM employees WHERE department_id = ?";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(checkSql)) {
            ps.setString(1, data.getDeptId());
            ResultSet rs = ps.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                showAlert("Cannot Delete", "This department has employees! Please reassign or resign employees first.", Alert.AlertType.WARNING);
                return;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText(null);
        confirm.setContentText("Are you sure you want to delete department '" + data.getDeptName() + "'?");

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            String sql = "DELETE FROM departments WHERE department_id = ?";
            try (Connection con = dbconnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, data.getDeptId());
                ps.executeUpdate();
                loadDepartments();
                showAlert("Success", "Department deleted successfully!", Alert.AlertType.INFORMATION);
            } catch (SQLException e) {
                e.printStackTrace();
                showAlert("Error", "Failed to delete department: " + e.getMessage(), Alert.AlertType.ERROR);
            }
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