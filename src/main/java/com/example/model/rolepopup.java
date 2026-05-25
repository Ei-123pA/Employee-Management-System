package com.example.model;



import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;




public class rolepopup {

    @FXML
    private ComboBox<String> combo;

    @FXML
    private TextField txtRoleName;

    private deparmentscon mainController; // ⭐ reference

    public void setMainController(deparmentscon mainController) {
        this.mainController = mainController;
    }

    //private ComboBox<String> deptCombo = new ComboBox<>();
    private final ObservableList<String> rolelists = FXCollections.observableArrayList();

    private void loadData() {
        String query = "SELECT department_name FROM departments";

        rolelists.clear();

        try (Connection con = dbconnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(query)) {

            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                rolelists.add(rs.getString("department_name"));
            }

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

    }

    public void initialize() {
        loadData();
        combo.setItems(rolelists);
    }

    @FXML
    void closeFun(ActionEvent event) {

    }

    @FXML
    void createFun(ActionEvent event) {

        String deptname = combo.getValue();
        String rolename = txtRoleName.getText();



        if (rolename.isEmpty()) {
            showAlert("Role name required");
            return;
        }

        String sql = "INSERT INTO roles (department,rolename) VALUES (?,?)";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, deptname);
            ps.setString(2,rolename);
            ps.executeUpdate(); // 💾 SAVED TO MYSQL
            // 🔥 AUTO REFRESH TABLE
            if (mainController != null) {
                mainController.loadData();
            }

            showAlert("Roles added successfully");
            closeWindow();


        } catch (Exception e) {
            e.printStackTrace();
        }





    }

    private void closeWindow() {
        Stage stage = (Stage) txtRoleName.getScene().getWindow();
        stage.close();
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }




}








