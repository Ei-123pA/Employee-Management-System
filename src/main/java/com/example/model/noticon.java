package com.example.model;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

public class noticon {

    @FXML
    private VBox activityContainer;



    @FXML
    private VBox empContainer;



    @FXML
    private TextField searchField;
    private final activitydao dao = new activitydao();

    // create ObservableList
    private final ObservableList<empojo> tableData = FXCollections.observableArrayList();

    @FXML
    public void initialize() throws IOException {


        loadNotifications();

    }




    private void loadNotifications() {

        List<notipojo> notifications = dao.fetchActivities();

        for (notipojo n : notifications) {
            activityContainer.getChildren().add(createCard(n));
        }
    }

    private VBox createCard(notipojo n) {
        VBox card = new VBox(10);
        card.setStyle("""
        -fx-background-color: #F8F9FA;
        -fx-background-radius: 6;
        -fx-border-color: #E9ECEF;
        -fx-border-radius: 6;
        -fx-padding: 10;
    """);

        card.setMaxWidth(Double.MAX_VALUE);
        card.setMinWidth(600);

        HBox topRow = new HBox(12);
        topRow.setAlignment(Pos.CENTER_LEFT);
        topRow.setFillHeight(true);

        // Create initials circle
        String fullName = n.getName();
        String[] nameParts = fullName.split(" ");
        StringBuilder initialsBuilder = new StringBuilder();
        for (String part : nameParts) {
            if (!part.isEmpty()) {
                initialsBuilder.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        String initials = initialsBuilder.toString();

        Text initialsText = new Text(initials);
        initialsText.setFill(Color.WHITE);
        initialsText.setFont(Font.font("Arial", 14));

        Circle circle = new Circle(20, Color.web("#34495E"));
        StackPane st = new StackPane();
        st.getChildren().addAll(circle, initialsText);
        st.setAlignment(Pos.CENTER);

        // ✅ Name and Department in HBox (horizontal layout)
        HBox nameDeptContainer = new HBox(8);
        nameDeptContainer.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(nameDeptContainer, Priority.ALWAYS);

        Label name = new Label(fullName);
        name.setStyle("-fx-font-size:14; -fx-font-weight:bold; -fx-text-fill:#2C3E50;");
        name.setWrapText(true);

        // Department badge
        Label dept = new Label(n.getDepartments());
        dept.setStyle("""
        -fx-background-color:#E9ECEF;
        -fx-padding:4 8;
        -fx-background-radius:4;
        -fx-font-size:12;
    """);

        nameDeptContainer.getChildren().addAll(name, dept);

        // Format and create date
        String formattedDate = formatDate(n.getApproveDate());

        HBox dateContainer = new HBox(5);
        dateContainer.setAlignment(Pos.CENTER);
        dateContainer.setMinWidth(120);
        dateContainer.setPrefWidth(120);

        Label dateIcon = new Label("📅");
        dateIcon.setStyle("-fx-font-size:14;");

        Label dateLabel = new Label(formattedDate);
        dateLabel.setStyle("-fx-font-size:12; -fx-text-fill:#2C3E50;");

        dateContainer.getChildren().addAll(dateIcon, dateLabel);

        Button addBtn = new Button("Add Employee");
        addBtn.setStyle("""
        -fx-background-color:#3498DB;
        -fx-text-fill:white;
        -fx-font-size:12;
        -fx-padding:5 10;
        -fx-background-radius:3;
    """);
        addBtn.setOnAction(e -> {
            try {
                handleAdd(n, card);
            } catch (IOException ex) {
                throw new RuntimeException(ex);
            }
        });

        topRow.getChildren().addAll(st, nameDeptContainer, dateContainer, addBtn);

        // Status section
        Label statusIcon = new Label("⏳");
        statusIcon.setStyle("-fx-font-size:12;");
        Label status = new Label(n.getStatus());
        status.setStyle("-fx-text-fill:#27AE60; -fx-font-size:12; -fx-font-weight:bold;");

        HBox statusBox = new HBox(5, statusIcon, status);
        statusBox.setAlignment(Pos.CENTER_LEFT);


        card.getChildren().addAll(topRow, statusBox);

        return card;
    }

    // ✅ Helper method to format date
    private String formatDate(String originalDate) {
        if (originalDate == null || originalDate.isEmpty()) {
            return "No date";
        }

        try {
            // If date comes as "2026-03-20 22:15:09" or similar
            // Extract just the date part
            String datePart = originalDate.split(" ")[0];

            // Parse and reformat to yyyy/M/d
            String[] parts = datePart.split("-");
            if (parts.length == 3) {
                int year = Integer.parseInt(parts[0]);
                int month = Integer.parseInt(parts[1]);
                int day = Integer.parseInt(parts[2]);

                // Format without leading zeros (2026/3/26)
                return year + "/" + month + "/" + day;
            }

            // If already in different format, try to parse
            return originalDate;

        } catch (Exception e) {
            // If parsing fails, return original
            return originalDate;
        }
    }



    private void handleAdd(notipojo n,VBox card) throws IOException {
        // System.out.println("Added: " + n.getName() + " - " + n.getDepartments());
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("addemployee.fxml")
        );
        Parent root = loader.load();





        addempcon controller = loader.getController();
        controller.setRegisterId(n.getRegisterId());

        // ✅ Listener: Save button click → TableView auto update
        controller.setEmployeeAddListener(() -> {
            empojo newEmp = new empojo(
                    controller.getTxtEmpId(),
                    controller.getTxtName(),
                    controller.getTxtEmail(),
                    controller.getCmbDepartment(),
                    controller.getCmbRole(),
                    controller.getDpJoinDate(),
                    controller.getTxtSalaryDouble(),
                    controller.getProfileImage()
            );

            // ✅ Add to TableView
            tableData.add(newEmp);

            // ✅ Remove notification card
            activityContainer.getChildren().remove(card);

            // ✅ Update Add button state

        });
        Stage stage = new Stage();
        stage.setTitle("Register");
        stage.setScene(new Scene(root, 500, 600));
        stage.show();


    }



}
