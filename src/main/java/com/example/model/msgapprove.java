package com.example.model;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.sql.*;
import java.time.LocalDate;
import java.util.Optional;
import java.util.ResourceBundle;

public class msgapprove implements Initializable {

    @FXML private TableView<approvepojo> tableView;
    @FXML private TableColumn<approvepojo, String> fullname;
    @FXML private TableColumn<approvepojo, String> gender;
    @FXML private TableColumn<approvepojo, LocalDate> dob;
    @FXML private TableColumn<approvepojo, String> dept;
    @FXML private TableColumn<approvepojo, String> email;
    @FXML private TableColumn<approvepojo, String> status;
    @FXML private TableColumn<approvepojo, Void> action;
    @FXML private TextField txtSearch;
    @FXML private Button btnAll, btnPending, btnApproved, btnRejected, btnResigned;
    @FXML private Label lblTotalRequests;

    private final ObservableList<approvepojo> data = FXCollections.observableArrayList();
    private ObservableList<approvepojo> filteredList = FXCollections.observableArrayList();
    private String currentStatusFilter = "All";
    private String currentSearchText = "";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupColumns();
        setStatusColor();
        addActionButtons();
        setupFilterButtons();
        setupSearch();
        loadData();
        autoResizeColumns();
        setupRowBackgroundColor();
    }

    private void setupColumns() {
        fullname.setCellValueFactory(new PropertyValueFactory<>("fullname"));
        gender.setCellValueFactory(new PropertyValueFactory<>("gender"));
        dob.setCellValueFactory(new PropertyValueFactory<>("dateOfBirth"));
        dept.setCellValueFactory(new PropertyValueFactory<>("departments"));
        email.setCellValueFactory(new PropertyValueFactory<>("email"));
        status.setCellValueFactory(new PropertyValueFactory<>("status"));

        fullname.setStyle("-fx-alignment: CENTER_LEFT;");
        gender.setStyle("-fx-alignment: CENTER;");
        dob.setStyle("-fx-alignment: CENTER;");
        dept.setStyle("-fx-alignment: CENTER_LEFT;");
        email.setStyle("-fx-alignment: CENTER_LEFT;");
        status.setStyle("-fx-alignment: CENTER;");
    }

    private void setupRowBackgroundColor() {
        tableView.setRowFactory(tv -> new TableRow<approvepojo>() {
            @Override
            protected void updateItem(approvepojo item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                } else {
                    String statusValue = item.getStatus().toLowerCase();
                    switch (statusValue) {
                        case "pending":
                            setStyle("-fx-background-color: #FFF9C4;");
                            break;
                        case "approved":
                            setStyle("-fx-background-color: #E8F5E9;");
                            break;
                        case "rejected":
                            setStyle("-fx-background-color: #FFEBEE;");
                            break;
                        case "resigned":
                            setStyle("-fx-background-color: #EDE7F6;");
                            break;
                        default:
                            setStyle("");
                    }
                }
            }
        });
    }

    private void setupFilterButtons() {
        btnAll.setStyle("-fx-background-color: #3498DB; -fx-text-fill: white; -fx-background-radius: 15; -fx-padding: 4 12; -fx-font-size: 12px;");

        btnAll.setOnAction(e -> {
            currentStatusFilter = "All";
            updateFilter();
            updateFilterButtonStyles(btnAll);
        });

        btnPending.setOnAction(e -> {
            currentStatusFilter = "pending";
            updateFilter();
            updateFilterButtonStyles(btnPending);
        });

        btnApproved.setOnAction(e -> {
            currentStatusFilter = "approved";
            updateFilter();
            updateFilterButtonStyles(btnApproved);
        });

        btnRejected.setOnAction(e -> {
            currentStatusFilter = "rejected";
            updateFilter();
            updateFilterButtonStyles(btnRejected);
        });

        btnResigned.setOnAction(e -> {
            currentStatusFilter = "resigned";
            updateFilter();
            updateFilterButtonStyles(btnResigned);
        });
    }

    private void updateFilterButtonStyles(Button selected) {
        String activeStyle = "-fx-background-color: #3498DB; -fx-text-fill: white; -fx-background-radius: 15; -fx-padding: 4 12; -fx-font-size: 12px;";
        String defaultStyle = "-fx-background-color: #E8F0FE; -fx-text-fill: #2C3E50; -fx-background-radius: 15; -fx-padding: 4 12; -fx-font-size: 12px;";

        btnAll.setStyle(defaultStyle);
        btnPending.setStyle(defaultStyle);
        btnApproved.setStyle(defaultStyle);
        btnRejected.setStyle(defaultStyle);
        btnResigned.setStyle(defaultStyle);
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
        for (approvepojo item : data) {
            String itemStatus = item.getStatus().toLowerCase();
            if (!currentStatusFilter.equals("All")) {
                if (!itemStatus.equals(currentStatusFilter.toLowerCase())) {
                    continue;
                }
            }
            if (!currentSearchText.isEmpty()) {
                String searchLower = currentSearchText.toLowerCase();
                if (!item.getFullname().toLowerCase().contains(searchLower) &&
                        !item.getEmail().toLowerCase().contains(searchLower) &&
                        !item.getDepartments().toLowerCase().contains(searchLower)) {
                    continue;
                }
            }
            filteredList.add(item);
        }
        tableView.setItems(filteredList);
        int count = filteredList.size();
        lblTotalRequests.setText(count + " request" + (count != 1 ? "s" : ""));
    }

    private void autoResizeColumns() {
        int count = tableView.getColumns().size();
        for (TableColumn<?, ?> col : tableView.getColumns()) {
            col.prefWidthProperty().bind(tableView.widthProperty().divide(count));
        }
    }

    private void setStatusColor() {
        status.setCellFactory(col -> new TableCell<approvepojo, String>() {
            private final Label statusLabel = new Label();
            {
                statusLabel.setAlignment(Pos.CENTER);
                statusLabel.setMaxWidth(Double.MAX_VALUE);
                statusLabel.setStyle("-fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold; -fx-font-size: 12px;");
                setGraphic(statusLabel);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                String statusValue = item.toLowerCase();
                statusLabel.setText(statusValue.toUpperCase());
                switch (statusValue) {
                    case "pending":
                        statusLabel.setStyle("-fx-background-color: #FFF9C4; -fx-text-fill: #856404; -fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold; -fx-font-size: 12px;");
                        break;
                    case "approved":
                        statusLabel.setStyle("-fx-background-color: #A5D6A7; -fx-text-fill: #155724; -fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold; -fx-font-size: 12px;");
                        break;
                    case "rejected":
                        statusLabel.setStyle("-fx-background-color: #EF9A9A; -fx-text-fill: #721C24; -fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold; -fx-font-size: 12px;");
                        break;
                    case "resigned":
                        statusLabel.setStyle("-fx-background-color: #B39DDB; -fx-text-fill: #4A148C; -fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold; -fx-font-size: 12px;");
                        break;
                    default:
                        statusLabel.setStyle("-fx-background-color: #E8F0FE; -fx-text-fill: #2C3E50; -fx-padding: 4 12; -fx-background-radius: 15; -fx-font-weight: bold; -fx-font-size: 12px;");
                }
                setGraphic(statusLabel);
                setText(null);
            }
        });
    }

    // ================= ACTION BUTTONS - ICON ONLY =================
    private void addActionButtons() {
        action.setCellFactory(col -> new TableCell<approvepojo, Void>() {
            private final Button approveBtn = new Button("✅");
            private final Button rejectBtn = new Button("❌");
            private final Label doneLabel = new Label();
            private final HBox pendingBox = new HBox(8, approveBtn, rejectBtn);
            private final HBox doneBox = new HBox(doneLabel);

            {
                approveBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 14; -fx-cursor: hand; -fx-padding: 6 10; -fx-background-radius: 4;");
                approveBtn.setTooltip(new Tooltip("Approve Registration"));

                rejectBtn.setStyle("-fx-background-color: #F44336; -fx-text-fill: white; -fx-font-size: 14; -fx-cursor: hand; -fx-padding: 6 10; -fx-background-radius: 4;");
                rejectBtn.setTooltip(new Tooltip("Reject Registration"));

                doneLabel.setStyle("-fx-padding: 6 10; -fx-font-size: 16; -fx-font-weight: bold;");
                pendingBox.setAlignment(Pos.CENTER);
                doneBox.setAlignment(Pos.CENTER);

                approveBtn.setOnAction(e -> {
                    approvepojo user = getTableView().getItems().get(getIndex());
                    String statusValue = user.getStatus().toLowerCase();
                    if ("pending".equals(statusValue)) {
                        updateStatus(user, "approved");
                    }
                });

                rejectBtn.setOnAction(e -> {
                    approvepojo user = getTableView().getItems().get(getIndex());
                    String statusValue = user.getStatus().toLowerCase();
                    if ("pending".equals(statusValue)) {
                        updateStatus(user, "rejected");
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                approvepojo user = getTableView().getItems().get(getIndex());
                String statusValue = user.getStatus().toLowerCase();
                if ("pending".equals(statusValue)) {
                    setGraphic(pendingBox);
                } else if ("approved".equals(statusValue)) {
                    doneLabel.setText("✅");
                    doneLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 16; -fx-padding: 6 10; -fx-font-weight: bold;");
                    doneLabel.setTooltip(new Tooltip("Approved"));
                    setGraphic(doneBox);
                } else if ("rejected".equals(statusValue)) {
                    doneLabel.setText("❌");
                    doneLabel.setStyle("-fx-text-fill: #F44336; -fx-font-size: 16; -fx-padding: 6 10; -fx-font-weight: bold;");
                    doneLabel.setTooltip(new Tooltip("Rejected"));
                    setGraphic(doneBox);
                } else if ("resigned".equals(statusValue)) {
                    doneLabel.setText("🚪");
                    doneLabel.setStyle("-fx-text-fill: #6A1B9A; -fx-font-size: 16; -fx-padding: 6 10; -fx-font-weight: bold;");
                    doneLabel.setTooltip(new Tooltip("Resigned"));
                    setGraphic(doneBox);
                } else {
                    setGraphic(null);
                }
            }
        });
    }

    private void updateStatus(approvepojo user, String newStatus) {
        String sql = "UPDATE register SET status = ?, updated_at = NOW() WHERE email = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setString(2, user.getEmail());
            ps.executeUpdate();

            user.setStatus(newStatus);

            if ("approved".equals(newStatus)) {
                addToEmployees(user);
                showAlert("Success", "✅ Registration Approved successfully!");
            } else {
                // Just update, no alert for reject or resign
                System.out.println("Status updated to: " + newStatus);
            }

            loadData();

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to update status: " + e.getMessage());
        }
    }

    private void addToEmployees(approvepojo user) {
        try (Connection con = dbconnection.getConnection()) {
            int regId = 0;
            String getRegIdSql = "SELECT id FROM register WHERE email = ?";
            try (PreparedStatement ps = con.prepareStatement(getRegIdSql)) {
                ps.setString(1, user.getEmail());
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    regId = rs.getInt("id");
                }
            }

            if (regId == 0) {
                showAlert("Error", "Cannot find register ID for user");
                return;
            }

            String checkSql = "SELECT COUNT(*) FROM employees WHERE reg_id = ?";
            try (PreparedStatement ps = con.prepareStatement(checkSql)) {
                ps.setInt(1, regId);
                ResultSet rs = ps.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    showAlert("Info", "User is already an employee!");
                    return;
                }
            }

            // Dialog for employee code and start date
            Dialog<ButtonType> empDialog = new Dialog<>();
            empDialog.setTitle("Add Employee Details");
            empDialog.setHeaderText("Add " + user.getFullname() + " as Employee");

            VBox dialogVBox = new VBox(10);
            dialogVBox.setPadding(new javafx.geometry.Insets(20));

            TextField empCodeField = new TextField();
            empCodeField.setPromptText("Enter Employee Code (e.g., EMP001)");

            DatePicker startDatePicker = new DatePicker(LocalDate.now());
            startDatePicker.setPromptText("Select Start Date");

            dialogVBox.getChildren().addAll(empCodeField, startDatePicker);
            empDialog.getDialogPane().setContent(dialogVBox);
            empDialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

            Optional<ButtonType> result = empDialog.showAndWait();

            if (result.isPresent() && result.get() == ButtonType.OK) {
                String empCode = empCodeField.getText().trim();
                LocalDate startDate = startDatePicker.getValue();

                if (empCode.isEmpty()) {
                    showAlert("Error", "Employee Code cannot be empty!");
                    return;
                }

                if (startDate == null) {
                    showAlert("Error", "Please select Start Date!");
                    return;
                }

                String insertSql = """
                    INSERT INTO employees (emp_code, reg_id, start_date)
                    SELECT ?, r.id, ?
                    FROM register r
                    WHERE r.email = ?
                """;

                try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                    ps.setString(1, empCode);
                    ps.setDate(2, Date.valueOf(startDate));
                    ps.setString(3, user.getEmail());
                    int rows = ps.executeUpdate();

                    if (rows > 0) {
                        // No alert here - will be handled by updateStatus
                        System.out.println("Employee added: " + empCode);
                    } else {
                        showAlert("Error", "Failed to add employee!");
                    }
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Failed to add employee: " + e.getMessage());
        }
    }

    private void loadData() {
        String sql = """
                SELECT 
                    id,
                    fullname,
                    gender,
                    dateofbirth,
                    departments,
                    email,
                    status
                FROM register
                ORDER BY id DESC
                """;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            data.clear();

            while (rs.next()) {
                LocalDate dob = rs.getDate("dateofbirth") != null
                        ? rs.getDate("dateofbirth").toLocalDate()
                        : null;

                String status = rs.getString("status");
                if (status == null) status = "pending";
                else status = status.toLowerCase();

                approvepojo user = new approvepojo(
                        rs.getString("fullname"),
                        rs.getString("gender"),
                        dob,
                        rs.getString("departments"),
                        rs.getString("email"),
                        status
                );
                data.add(user);
            }

            updateFilter();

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
}