package com.example.model;

import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;

public class emailboxcon {

    @FXML
    private TextField formField;

    @FXML
    private TextArea text;

    @FXML
    private TextField toField;

    public void setEmployeeEmail(String email, String name,String code) {
        formField.setText("hr123@gmail.com");
        toField.setText(email);
        //subjectField.setText("Welcome to the Company");


        text.setText(
                "Dear " + name + ",\n\n" +
                        "We are pleased to inform you that your employee profile " +
                        "has been successfully created in our system.\n\n" +
                        "Please contact HR if you have any questions.\n\n" +
                        "Best regards,\nHR Department\n\n"+
                "Your Employee code : "+code

        );
    }

    @FXML
    void sendFun(MouseEvent event) {
        String to = toField.getText();
        String subject = formField.getText(); // or add a subject field
        String content = text.getText();

        // Send real email
        new Thread(() -> {
            try {
                EmailService.sendEmail(to, subject, content);
                javafx.application.Platform.runLater(() -> {
                    showAlert("Email Sent", "Email successfully sent to " + to);
                    ((javafx.stage.Stage) toField.getScene().getWindow()).close();
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    showAlert("Error", "Failed to send email: " + e.getMessage());
                });
            }
        }).start();
    }

    private void showAlert(String title, String message) {
        javafx.scene.control.Alert alert =
                new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

}



