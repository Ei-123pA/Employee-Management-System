package com.example.model;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.io.ByteArrayInputStream;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.ResourceBundle;
import java.util.Set;

public class terminateEmp implements Initializable {

    @FXML
    private TableColumn<empojo, String> date;
    @FXML
    private TableColumn<empojo, String> dept;
    @FXML
    private TableColumn<empojo, String> email;
    @FXML
    private TableColumn<empojo, String> empId;
    @FXML
    private TableColumn<empojo, String> name;
    @FXML
    private TableColumn<empojo, Image> pfImg;
    @FXML
    private TableColumn<empojo, String> role;
    @FXML
    private TableColumn<empojo, Void> actionColumn;
    @FXML
    private TableView<empojo> tableview;
    @FXML
    private TextField txtFilter;
    @FXML
    private HBox deptFilterContainer;
    @FXML
    private Label lblTotalTerminated;

    private final ObservableList<empojo> resignList = FXCollections.observableArrayList();
    private ObservableList<empojo> filteredList = FXCollections.observableArrayList();
    private String currentDeptFilter = "All";
    private String currentSearchText = "";
    private Set<String> departments = new HashSet<>();
    private ToggleButton btnAllDepts;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        setupColumns();
        setupProfileImageColumn();
        setupActionColumn();
        setupFilterButtons();
        setupSearch();
        loadResignedEmployees();
        autoResizeColumns();

        txtFilter.setPromptText("Search by ID, Name, Department or Role...");
        Tooltip searchTooltip = new Tooltip("Search employees by ID, Name, Department or Role");
        searchTooltip.setShowDelay(Duration.millis(500));
        txtFilter.setTooltip(searchTooltip);
    }

    private void setupColumns() {
        empId.setCellValueFactory(new PropertyValueFactory<>("empCode"));
        name.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        email.setCellValueFactory(new PropertyValueFactory<>("email"));
        dept.setCellValueFactory(new PropertyValueFactory<>("department"));
        role.setCellValueFactory(new PropertyValueFactory<>("role"));
        date.setCellValueFactory(new PropertyValueFactory<>("resignDate"));

        empId.setStyle("-fx-alignment: CENTER_LEFT;");
        name.setStyle("-fx-alignment: CENTER_LEFT;");
        email.setStyle("-fx-alignment: CENTER_LEFT;");
        dept.setStyle("-fx-alignment: CENTER_LEFT;");
        role.setStyle("-fx-alignment: CENTER_LEFT;");
        date.setStyle("-fx-alignment: CENTER;");
    }

    private void setupProfileImageColumn() {
        pfImg.setCellValueFactory(new PropertyValueFactory<>("profileImage"));
        pfImg.setCellFactory(col -> new TableCell<empojo, Image>() {
            private final ImageView imageView = new ImageView();

            {
                imageView.setFitWidth(35);
                imageView.setFitHeight(35);
                imageView.setPreserveRatio(true);
                setAlignment(Pos.CENTER);
            }

            @Override
            protected void updateItem(Image item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    imageView.setImage(item);
                    setGraphic(imageView);
                }
            }
        });
    }

    private void setupActionColumn() {
        actionColumn.setCellFactory(col -> new TableCell<empojo, Void>() {
            private final Button viewBtn = new Button("📄 View Details");

            {
                viewBtn.setStyle("-fx-background-color: #3498DB; -fx-text-fill: white; " +
                        "-fx-background-radius: 5; -fx-padding: 8 15; -fx-font-size: 12px; -fx-font-weight: bold; -fx-cursor: hand;");
                viewBtn.setOnMouseEntered(e -> viewBtn.setStyle("-fx-background-color: #2980B9; -fx-text-fill: white; " +
                        "-fx-background-radius: 5; -fx-padding: 8 15; -fx-font-size: 12px; -fx-font-weight: bold; -fx-cursor: hand;"));
                viewBtn.setOnMouseExited(e -> viewBtn.setStyle("-fx-background-color: #3498DB; -fx-text-fill: white; " +
                        "-fx-background-radius: 5; -fx-padding: 8 15; -fx-font-size: 12px; -fx-font-weight: bold; -fx-cursor: hand;"));

                viewBtn.setOnAction(e -> {
                    empojo emp = getTableView().getItems().get(getIndex());
                    showEmployeeDetailsDialog(emp);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(viewBtn);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        actionColumn.setStyle("-fx-alignment: CENTER;");
    }

    private void showEmployeeDetailsDialog(empojo emp) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Employee Details");
        dialog.setHeaderText("📋 Terminated Employee Information");

        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.setStyle("-fx-font-family: 'Segoe UI'; -fx-background-color: #F5F5F5;");

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(15);
        grid.setPadding(new Insets(25));
        grid.setAlignment(Pos.TOP_CENTER);
        grid.setStyle("-fx-background-color: white; -fx-background-radius: 10;");

        // Get data directly from resign table (join_date is now in resign table)
        LocalDate joinDate = null;
        LocalDate resignDate = null;
        double salary = 0;
        String departmentName = emp.getDepartment();
        String roleName = emp.getRole();
        String phone = "";

        // Query to get join_date from resign table
        String sql = "SELECT r.join_date, r.resign_date, e.salary, e.phone " +
                "FROM resign r " +
                "LEFT JOIN employees e ON r.emp_code = e.emp_code " +
                "WHERE r.emp_code = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, emp.getEmpCode());
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                // Get join_date from resign table
                java.sql.Date joinDateSql = rs.getDate("join_date");
                if (joinDateSql != null) {
                    joinDate = joinDateSql.toLocalDate();
                }

                // Get resign_date from resign table
                java.sql.Date resignDateSql = rs.getDate("resign_date");
                if (resignDateSql != null) {
                    resignDate = resignDateSql.toLocalDate();
                }

                salary = rs.getDouble("salary");
                phone = rs.getString("phone");

                System.out.println("Join Date from resign table: " + joinDate);
                System.out.println("Resign Date from resign table: " + resignDate);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // If joinDate still null, try to get from emp object
        if (joinDate == null) {
            joinDate = emp.getStartDate();
        }
        if (resignDate == null) {
            resignDate = emp.getResignDate();
        }

        // Calculate working duration
        long workingDays = 0;
        String workingPeriod = "";

        if (joinDate != null && resignDate != null) {
            workingDays = ChronoUnit.DAYS.between(joinDate, resignDate);

            if (workingDays > 0) {
                long years = workingDays / 365;
                long remainingDaysAfterYears = workingDays % 365;
                long months = remainingDaysAfterYears / 30;
                long days = remainingDaysAfterYears % 30;

                if (years > 0) {
                    workingPeriod = years + " year" + (years > 1 ? "s" : "");
                    if (months > 0) {
                        workingPeriod += " " + months + " month" + (months > 1 ? "s" : "");
                    }
                    if (days > 0 && months == 0) {
                        workingPeriod += " " + days + " day" + (days > 1 ? "s" : "");
                    }
                } else if (months > 0) {
                    workingPeriod = months + " month" + (months > 1 ? "s" : "");
                    if (days > 0) {
                        workingPeriod += " " + days + " day" + (days > 1 ? "s" : "");
                    }
                } else {
                    workingPeriod = days + " day" + (days > 1 ? "s" : "");
                }
            } else {
                workingPeriod = "0 days";
            }
        } else {
            workingPeriod = "N/A";
            System.out.println("Join Date is null: " + (joinDate == null));
            System.out.println("Resign Date is null: " + (resignDate == null));
        }

        // Profile Image Section
        VBox profileBox = new VBox(10);
        profileBox.setAlignment(Pos.CENTER);

        ImageView profileView = new ImageView();
        if (emp.getProfileImage() != null) {
            profileView.setImage(emp.getProfileImage());
            profileView.setFitWidth(100);
            profileView.setFitHeight(100);
            profileView.setPreserveRatio(true);

            Circle clip = new Circle(50, 50, 50);
            profileView.setClip(clip);
            profileView.setStyle("-fx-border-color: #3498DB; -fx-border-width: 3; -fx-border-radius: 50;");
        } else {
            profileView.setFitWidth(100);
            profileView.setFitHeight(100);
        }

        Label profileLabel = new Label(emp.getFullName());
        profileLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2C3E50;");
        profileBox.getChildren().addAll(profileView, profileLabel);

        Separator separator1 = new Separator();
        separator1.setPadding(new Insets(10, 0, 10, 0));

        Font labelFont = Font.font("Segoe UI", FontWeight.BOLD, 14);
        Font valueFont = Font.font("Segoe UI", 14);
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        // Row 0: Profile
        grid.add(profileBox, 0, 0, 2, 1);
        GridPane.setHalignment(profileBox, HPos.CENTER);

        grid.add(separator1, 0, 1, 2, 1);

        // Employee Information Section
        Label sectionTitle = new Label("📌 Employee Information");
        sectionTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2C3E50; -fx-border-color: #3498DB; -fx-border-width: 0 0 2 0; -fx-padding: 0 0 5 0;");
        grid.add(sectionTitle, 0, 2, 2, 1);

        addDetailRow(grid, "Employee Code:", emp.getEmpCode(), labelFont, valueFont, 3);
        addDetailRow(grid, "Full Name:", emp.getFullName(), labelFont, valueFont, 4);
        addDetailRow(grid, "Email:", emp.getEmail(), labelFont, valueFont, 5);
        addDetailRow(grid, "Department:", departmentName, labelFont, valueFont, 6);
        addDetailRow(grid, "Role:", roleName, labelFont, valueFont, 7);

        int nextRow = 8;
        if (phone != null && !phone.isEmpty()) {
            addDetailRow(grid, "Phone:", phone, labelFont, valueFont, nextRow);
            nextRow++;
        }
        if (salary > 0) {
            addDetailRow(grid, "Salary:", String.format("%,.0f MMK", salary), labelFont, valueFont, nextRow);
            nextRow++;
        }

        Separator separator2 = new Separator();
        separator2.setPadding(new Insets(10, 0, 10, 0));
        grid.add(separator2, 0, nextRow, 2, 1);
        nextRow++;

        // Employment Duration Section
        Label durationTitle = new Label("⏱️ Employment Duration");
        durationTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2C3E50; -fx-border-color: #3498DB; -fx-border-width: 0 0 2 0; -fx-padding: 0 0 5 0;");
        grid.add(durationTitle, 0, nextRow, 2, 1);
        nextRow++;

        // Join Date (Start Date)
        HBox joinBox = new HBox(10);
        joinBox.setAlignment(Pos.CENTER_LEFT);
        Label joinIcon = new Label("📅");
        joinIcon.setStyle("-fx-font-size: 16px;");
        Label joinLabel = new Label("Join Date:");
        joinLabel.setFont(labelFont);
        String joinDateStr = joinDate != null ? joinDate.format(dateFormatter) : "N/A";
        Label joinValue = new Label(joinDateStr);
        joinValue.setFont(valueFont);
        if (joinDate != null) {
            joinValue.setStyle("-fx-text-fill: #2E7D32; -fx-font-weight: bold;");
        }
        joinBox.getChildren().addAll(joinIcon, joinLabel, joinValue);
        grid.add(joinBox, 0, nextRow, 2, 1);
        nextRow++;

        // Resign Date
        HBox resignBox = new HBox(10);
        resignBox.setAlignment(Pos.CENTER_LEFT);
        Label resignIcon = new Label("🚪");
        resignIcon.setStyle("-fx-font-size: 16px;");
        Label resignLabel = new Label("Resign Date:");
        resignLabel.setFont(labelFont);
        String resignDateStr = resignDate != null ? resignDate.format(dateFormatter) : "N/A";
        Label resignValue = new Label(resignDateStr);
        resignValue.setFont(valueFont);
        if (resignDate != null) {
            resignValue.setStyle("-fx-text-fill: #C62828; -fx-font-weight: bold;");
        }
        resignBox.getChildren().addAll(resignIcon, resignLabel, resignValue);
        grid.add(resignBox, 0, nextRow, 2, 1);
        nextRow++;

        // Working Duration
        HBox durationBox = new HBox(10);
        durationBox.setAlignment(Pos.CENTER_LEFT);
        Label durationIcon = new Label("⏰");
        durationIcon.setStyle("-fx-font-size: 16px;");
        Label durationLabel = new Label("Total Duration:");
        durationLabel.setFont(labelFont);
        Label durationValue = new Label(workingPeriod);
        durationValue.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        if (!workingPeriod.equals("N/A")) {
            durationValue.setStyle("-fx-text-fill: #2E7D32;");
        } else {
            durationValue.setStyle("-fx-text-fill: #F39C12;");
        }
        durationBox.getChildren().addAll(durationIcon, durationLabel, durationValue);
        grid.add(durationBox, 0, nextRow, 2, 1);
        nextRow++;

        // Total Days
        if (workingDays > 0) {
            HBox daysBox = new HBox(10);
            daysBox.setAlignment(Pos.CENTER_LEFT);
            Label daysIcon = new Label("📊");
            daysIcon.setStyle("-fx-font-size: 16px;");
            Label daysLabel = new Label("Total Working Days:");
            daysLabel.setFont(labelFont);
            Label daysValue = new Label(workingDays + " days");
            daysValue.setFont(valueFont);
            daysBox.getChildren().addAll(daysIcon, daysLabel, daysValue);
            grid.add(daysBox, 0, nextRow, 2, 1);
            nextRow++;
        }

        // Status with badge
        HBox statusBox = new HBox(10);
        statusBox.setAlignment(Pos.CENTER_LEFT);
        Label statusIcon = new Label("⚡");
        statusIcon.setStyle("-fx-font-size: 16px;");
        Label statusLabelText = new Label("Status:");
        statusLabelText.setFont(labelFont);
        Label statusValue = new Label("TERMINATED");
        statusValue.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        statusValue.setStyle("-fx-text-fill: #C62828; -fx-background-color: #FFEBEE; -fx-padding: 5 15; -fx-background-radius: 20;");
        statusBox.getChildren().addAll(statusIcon, statusLabelText, statusValue);
        grid.add(statusBox, 0, nextRow, 2, 1);
        nextRow++;

        // Additional note based on working duration
        if (workingDays < 90 && workingDays > 0) {
            Label noteLabel = new Label("ℹ️ Employee worked for less than 3 months (probation period)");
            noteLabel.setStyle("-fx-text-fill: #F39C12; -fx-font-size: 12px; -fx-font-style: italic;");
            grid.add(noteLabel, 0, nextRow, 2, 1);
            GridPane.setHalignment(noteLabel, HPos.CENTER);
        } else if (workingDays > 365 * 5) {
            Label noteLabel = new Label("🏆 Long service employee - worked for more than 5 years");
            noteLabel.setStyle("-fx-text-fill: #27AE60; -fx-font-size: 12px; -fx-font-style: italic; -fx-font-weight: bold;");
            grid.add(noteLabel, 0, nextRow, 2, 1);
            GridPane.setHalignment(noteLabel, HPos.CENTER);
        }

        // Close button
        ButtonType closeButton = new ButtonType("Close", ButtonBar.ButtonData.OK_DONE);
        dialogPane.getButtonTypes().add(closeButton);

        Button closeBtn = (Button) dialogPane.lookupButton(closeButton);
        closeBtn.setStyle("-fx-background-color: #E74C3C; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;");
        closeBtn.setOnMouseEntered(e -> closeBtn.setStyle("-fx-background-color: #C0392B; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;"));
        closeBtn.setOnMouseExited(e -> closeBtn.setStyle("-fx-background-color: #E74C3C; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 5; -fx-cursor: hand;"));

        ScrollPane scrollPane = new ScrollPane(grid);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
        scrollPane.setPrefHeight(600);

        dialogPane.setContent(scrollPane);
        dialog.setResizable(true);
        dialogPane.setMinWidth(500);
        dialogPane.setPrefWidth(550);

        dialog.showAndWait();
    }

    private void addDetailRow(GridPane grid, String label, String value, Font labelFont, Font valueFont, int row) {
        Label lbl = new Label(label);
        lbl.setFont(labelFont);
        Label val = new Label(value != null ? value : "N/A");
        val.setFont(valueFont);
        val.setWrapText(true);
        grid.add(lbl, 0, row);
        grid.add(val, 1, row);
        GridPane.setHgrow(val, Priority.ALWAYS);
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void setupFilterButtons() {
        btnAllDepts = new ToggleButton("All Departments");
        btnAllDepts.setStyle("-fx-background-color: #3498DB; -fx-text-fill: white; -fx-background-radius: 15; -fx-padding: 6 15; -fx-font-size: 12px; -fx-font-weight: bold; -fx-cursor: hand;");
        btnAllDepts.setSelected(true);
        btnAllDepts.setOnAction(e -> {
            currentDeptFilter = "All";
            updateFilter();
            updateDeptButtonStyles(btnAllDepts);
        });
        deptFilterContainer.getChildren().add(btnAllDepts);
        deptFilterContainer.setSpacing(8);
        deptFilterContainer.setAlignment(Pos.CENTER_LEFT);
    }

    private void updateDeptButtonStyles(ToggleButton selected) {
        String activeStyle = "-fx-background-color: #3498DB; -fx-text-fill: white; -fx-background-radius: 15; -fx-padding: 6 15; -fx-font-size: 12px; -fx-font-weight: bold; -fx-cursor: hand;";
        String defaultStyle = "-fx-background-color: #E8F0FE; -fx-text-fill: #2C3E50; -fx-background-radius: 15; -fx-padding: 6 15; -fx-font-size: 12px; -fx-cursor: hand;";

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
            btn.setStyle("-fx-background-color: #E8F0FE; -fx-text-fill: #2C3E50; -fx-background-radius: 15; -fx-padding: 6 15; -fx-font-size: 12px; -fx-cursor: hand;");
            btn.setOnAction(e -> {
                currentDeptFilter = deptName;
                updateFilter();
                updateDeptButtonStyles(btn);
            });
            deptFilterContainer.getChildren().add(btn);
        }
    }

    private void setupSearch() {
        txtFilter.textProperty().addListener((obs, old, newVal) -> {
            currentSearchText = newVal == null ? "" : newVal;
            updateFilter();
        });
    }

    private void updateFilter() {
        filteredList.clear();

        for (empojo item : resignList) {
            if (!currentDeptFilter.equals("All") && !item.getDepartment().equals(currentDeptFilter)) {
                continue;
            }

            if (!currentSearchText.isEmpty()) {
                String searchLower = currentSearchText.toLowerCase();
                if (!item.getEmpCode().toLowerCase().contains(searchLower) &&
                        !item.getFullName().toLowerCase().contains(searchLower) &&
                        !item.getDepartment().toLowerCase().contains(searchLower) &&
                        !item.getRole().toLowerCase().contains(searchLower)) {
                    continue;
                }
            }

            filteredList.add(item);
        }

        tableview.setItems(filteredList);
        int count = filteredList.size();
        lblTotalTerminated.setText("📊 " + count + " terminated employee" + (count != 1 ? "s" : ""));
        lblTotalTerminated.setStyle("-fx-text-fill: #E74C3C; -fx-font-weight: bold; -fx-font-size: 14px;");
    }

    private void autoResizeColumns() {
        tableview.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        pfImg.setPrefWidth(60);
        empId.setPrefWidth(100);
        name.setPrefWidth(150);
        email.setPrefWidth(180);
        dept.setPrefWidth(120);
        role.setPrefWidth(120);
        date.setPrefWidth(100);
        actionColumn.setPrefWidth(120);
    }

    private void loadResignedEmployees() {
        resignList.clear();
        departments.clear();

        // Updated query to get join_date directly from resign table
        String sql = "SELECT r.emp_code, r.fullname, r.email, r.department, r.role, " +
                "r.resign_date, r.join_date, r.profileimage, " +
                "e.salary " +
                "FROM resign r " +
                "LEFT JOIN employees e ON r.emp_code = e.emp_code " +
                "ORDER BY r.resign_date DESC";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                byte[] imgBytes = rs.getBytes("profileimage");
                Image profileImage = null;
                if (imgBytes != null) {
                    profileImage = new Image(new ByteArrayInputStream(imgBytes));
                }

                String deptName = rs.getString("department");
                if (deptName != null && !deptName.isEmpty()) {
                    departments.add(deptName);
                }

                LocalDate resignDate = rs.getDate("resign_date") != null ?
                        rs.getDate("resign_date").toLocalDate() : null;
                LocalDate joinDate = rs.getDate("join_date") != null ?
                        rs.getDate("join_date").toLocalDate() : null;

                double salary = rs.getDouble("salary");

                System.out.println("Loading: " + rs.getString("emp_code") +
                        ", Join Date: " + joinDate +
                        ", Resign Date: " + resignDate);

                empojo emp = new empojo(
                        rs.getString("emp_code"),
                        rs.getString("fullname"),
                        rs.getString("email"),
                        deptName != null ? deptName : "N/A",
                        rs.getString("role") != null ? rs.getString("role") : "N/A",
                        resignDate,
                        profileImage,
                        "Terminated",
                        joinDate  // join_date from resign table
                );

                resignList.add(emp);
            }

            deptFilterContainer.getChildren().clear();
            setupFilterButtons();
            if (departments.size() > 0) {
                loadDepartmentFilters();
            }
            updateFilter();

            if (resignList.isEmpty()) {
                lblTotalTerminated.setText("📊 No terminated employees");
                tableview.setPlaceholder(new Label("No terminated employees found"));
            } else {
                System.out.println("Total employees loaded: " + resignList.size());
            }

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Database Error", "Failed to load terminated employees: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
}