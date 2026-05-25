package com.example.model;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class leaveTypesCon implements Initializable {

    @FXML private TableView<LeaveTypePojo> tableView;
    @FXML private TableColumn<LeaveTypePojo, Integer> colId;
    @FXML private TableColumn<LeaveTypePojo, String> colLeaveName;
    @FXML private TableColumn<LeaveTypePojo, Integer> colTotalDays;
    @FXML private TableColumn<LeaveTypePojo, String> colStatus;
    @FXML private TableColumn<LeaveTypePojo, Void> colAction;

    @FXML private TextField txtSearch;
    @FXML private ToggleButton btnAll, btnActive, btnInactive;
    @FXML private Button btnAddLeaveType;
    @FXML private Label lblTotalCount;

    private ObservableList<LeaveTypePojo> masterList = FXCollections.observableArrayList();
    private ObservableList<LeaveTypePojo> filteredList = FXCollections.observableArrayList();
    private String currentStatusFilter = "All";
    private String currentSearchText = "";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        System.out.println("leaveTypesCon initialized");
        setupTable();
        setupFilters();
        setupSearch();
        loadData();
    }

    private void setupTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colLeaveName.setCellValueFactory(new PropertyValueFactory<>("leaveName"));
        colTotalDays.setCellValueFactory(new PropertyValueFactory<>("totalDays"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        // Status cell with color
        colStatus.setCellFactory(col -> new TableCell<LeaveTypePojo, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status);
                    setAlignment(Pos.CENTER);
                    if (status.equals("Active")) {
                        setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold; -fx-background-color: #d5f5e3; -fx-background-radius: 15; -fx-padding: 3 10;");
                    } else {
                        setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold; -fx-background-color: #fadbd8; -fx-background-radius: 15; -fx-padding: 3 10;");
                    }
                }
            }
        });

        // Action buttons
        addActionButtons();

        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void addActionButtons() {
        colAction.setCellFactory(col -> new TableCell<LeaveTypePojo, Void>() {
            private final Button btnEdit = new Button("✏️ Edit");
            private final Button btnDelete = new Button("🗑️ Delete");
            private final HBox box = new HBox(10, btnEdit, btnDelete);

            {
                btnEdit.setStyle("-fx-background-color: #3498DB; -fx-text-fill: white; -fx-font-size: 12; -fx-cursor: hand; -fx-padding: 5 15; -fx-background-radius: 4;");
                btnDelete.setStyle("-fx-background-color: #E74C3C; -fx-text-fill: white; -fx-font-size: 12; -fx-cursor: hand; -fx-padding: 5 15; -fx-background-radius: 4;");
                box.setAlignment(Pos.CENTER);

                // ✅ FIXED: Use getTableRow().getItem() instead of getTableView().getItems()
                btnEdit.setOnAction(e -> {
                    LeaveTypePojo item = getTableRow().getItem();
                    if (item != null) {
                        System.out.println("Edit clicked: " + item.getLeaveName());
                        openEditPopup(item);
                    } else {
                        System.out.println("Item is null");
                    }
                });

                btnDelete.setOnAction(e -> {
                    LeaveTypePojo item = getTableRow().getItem();
                    if (item != null) {
                        deleteLeaveType(item);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(box);
                }
            }
        });
    }

    private void setupFilters() {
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

    private void setupSearch() {
        txtSearch.textProperty().addListener((obs, old, newVal) -> {
            currentSearchText = newVal == null ? "" : newVal;
            updateFilter();
        });
    }

    private void updateFilter() {
        filteredList.clear();

        for (LeaveTypePojo item : masterList) {
            if (!currentStatusFilter.equals("All") && !item.getStatus().equals(currentStatusFilter)) {
                continue;
            }

            if (!currentSearchText.isEmpty()) {
                if (!item.getLeaveName().toLowerCase().contains(currentSearchText.toLowerCase())) {
                    continue;
                }
            }

            filteredList.add(item);
        }

        tableView.setItems(filteredList);
        lblTotalCount.setText(filteredList.size() + " leave type(s)");
    }

    private void loadData() {
        masterList.clear();
        String sql = "SELECT leave_type_id, leave_name, total_days, status FROM leave_types ORDER BY leave_type_id";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String status = rs.getString("status");
                if (status == null) status = "Active";

                masterList.add(new LeaveTypePojo(
                        rs.getInt("leave_type_id"),
                        rs.getString("leave_name"),
                        rs.getInt("total_days"),
                        status
                ));
            }

            updateFilter();
            System.out.println("Loaded " + masterList.size() + " leave types");

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to load leave types: " + e.getMessage());
        }
    }

    @FXML
    private void openAddLeaveType(ActionEvent event) {
        openPopup(null);
    }

    private void openEditPopup(LeaveTypePojo item) {
        System.out.println("Opening edit popup for: " + item.getLeaveName());
        openPopup(item);
    }

    private void openPopup(LeaveTypePojo item) {
        try {
            URL fxmlUrl = getClass().getResource("leaveTypePopup.fxml");
            if (fxmlUrl == null) {
                fxmlUrl = getClass().getResource("/com/example/model/leaveTypePopup.fxml");
            }

            if (fxmlUrl == null) {
                showAlert("Error", "Cannot find leaveTypePopup.fxml!");
                return;
            }

            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();

            leaveTypePopup controller = loader.getController();
            controller.setParentController(this);

            if (item != null) {
                controller.setEditMode(item);
            }

            Stage stage = new Stage();
            stage.setTitle(item == null ? "Add Leave Type" : "Edit Leave Type");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setResizable(false);
            stage.showAndWait();

            loadData(); // Refresh after close

        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Cannot open form: " + e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Unexpected error: " + e.getMessage());
        }
    }

    private void deleteLeaveType(LeaveTypePojo item) {
        String checkSql = "SELECT COUNT(*) FROM leavereport WHERE leave_type_id = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(checkSql)) {

            ps.setInt(1, item.getId());
            ResultSet rs = ps.executeQuery();
            rs.next();
            int count = rs.getInt(1);

            if (count > 0) {
                showAlert("Cannot Delete", "This leave type is being used in " + count + " leave report(s)!");
                return;
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete Leave Type");
        confirm.setContentText("Are you sure you want to delete '" + item.getLeaveName() + "'?");

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            String sql = "DELETE FROM leave_types WHERE leave_type_id = ?";

            try (Connection con = dbconnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, item.getId());
                ps.executeUpdate();

                showAlert("Success", "Leave type deleted successfully!");
                loadData();

            } catch (SQLException e) {
                e.printStackTrace();
                showAlert("Error", "Failed to delete: " + e.getMessage());
            }
        }
    }

    public void addLeaveType(String leaveName, int totalDays, String status) {
        String sql = "INSERT INTO leave_types (leave_name, total_days, status) VALUES (?, ?, ?)";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, leaveName);
            ps.setInt(2, totalDays);
            ps.setString(3, status);
            ps.executeUpdate();

            showAlert("Success", "Leave type added successfully!");
            loadData();

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to add: " + e.getMessage());
        }
    }

    public void updateLeaveType(int id, String leaveName, int totalDays, String status) {
        String sql = "UPDATE leave_types SET leave_name = ?, total_days = ?, status = ? WHERE leave_type_id = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, leaveName);
            ps.setInt(2, totalDays);
            ps.setString(3, status);
            ps.setInt(4, id);
            ps.executeUpdate();

            showAlert("Success", "Leave type updated successfully!");
            loadData();

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to update: " + e.getMessage());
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