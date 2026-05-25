package com.example.model;

import javafx.animation.TranslateTransition;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;

public class loginandregcon {

    @FXML
    private BorderPane mainBorderPane;

    @FXML
    private StackPane rootStackPane;

    @FXML
    private Button homeButton;

    @FXML
    private Button registerButton;

    @FXML
    private Button loginButton;

    @FXML
    private ImageView leftImage;

    @FXML
    private Text titleText;

    // Card Boxes
    @FXML
    private VBox cardBox1;
    @FXML
    private VBox cardBox2;
    @FXML
    private VBox cardBox3;

    private Node loginContent;
    private Node registerContent;
    private Node originalHomeContent;
    private String currentView = "home";

    @FXML
    private ImageView cardImage1, cardImage2, cardImage3;





    @FXML
    private void initialize() {
        originalHomeContent = mainBorderPane.getCenter();

        System.out.println("initialize called");
        System.out.println("cardBox1: " + cardBox1);
        System.out.println("cardBox2: " + cardBox2);
        System.out.println("cardBox3: " + cardBox3);

        // ✅ Move cards to upper position - FIXED VERSION
        moveCardsToUpperPosition();

        // Hide cards for animation
        hideCards();

        javafx.application.Platform.runLater(() -> {
            startEntranceAnimation();
        });

        makeCircleImage(cardImage1);
        makeCircleImage(cardImage2);
        makeCircleImage(cardImage3);
    }

    private void makeCircleImage(ImageView imageView) {
        if (imageView != null) {
            // Get the image size
            double size = Math.min(imageView.getFitWidth(), imageView.getFitHeight());
             double radius= size / 2;

            // Create circle clip
            Circle clip = new Circle(radius);
            clip.setCenterX(radius);
            clip.setCenterY(radius);
            imageView.setClip(clip);
        }
    }

    // ✅ FIXED method - no casting error
    private void moveCardsToUpperPosition() {
        // Move each card individually by setting translateY
        // This is safer and won't cause ClassCastException

        if (cardBox1 != null) {
            cardBox1.setTranslateY(-25);
            System.out.println("Card 1 moved up by 25px");
        }
        if (cardBox2 != null) {
            cardBox2.setTranslateY(-30);
            System.out.println("Card 2 moved up by 30px");
        }
        if (cardBox3 != null) {
            cardBox3.setTranslateY(-25);
            System.out.println("Card 3 moved up by 25px");
        }

        // If you want to move the entire container (find it by traversing up)
        try {
            if (cardBox1 != null && cardBox1.getParent() != null) {
                Node parent = cardBox1.getParent();
                if (parent instanceof HBox) {
                    HBox hbox = (HBox) parent;
                    hbox.setTranslateY(-20);
                    System.out.println("Card container HBox moved up");
                }
            }
        } catch (Exception e) {
            System.out.println("Could not move container: " + e.getMessage());
        }
    }

    private void hideCards() {
        if (cardBox1 != null) {
            cardBox1.setOpacity(0);
            cardBox1.setTranslateX(-150);
            cardBox1.setTranslateY(-25); // Keep upper position while hidden
        }
        if (cardBox2 != null) {
            cardBox2.setOpacity(0);
            cardBox2.setTranslateX(0);
            cardBox2.setTranslateY(-30); // Keep upper position while hidden
        }
        if (cardBox3 != null) {
            cardBox3.setOpacity(0);
            cardBox3.setTranslateX(150);
            cardBox3.setTranslateY(-25); // Keep upper position while hidden
        }
    }

    private void startEntranceAnimation() {
        // 1. Text Animation - ညာဘက်ကနေ ဘယ်ဘက်ကို
        if (titleText != null) {
            TranslateTransition textTransition = new TranslateTransition(Duration.seconds(0.8), titleText);
            textTransition.setFromX(400);
            textTransition.setToX(0);
            textTransition.play();
            System.out.println("Text animation started");
        }

        // 2. Image Animation - ဘယ်ဘက်ကနေ ညာဘက်ကို
        if (leftImage != null) {
            TranslateTransition imageTransition = new TranslateTransition(Duration.seconds(0.8), leftImage);
            imageTransition.setFromX(-400);
            imageTransition.setToX(0);
            imageTransition.play();
            System.out.println("Image animation started");
        }

        // 3. Card 1 (ဘယ်ဘက်) - ဘယ်ဘက်ကနေ ဝင်လာမယ် (အပေါ်ဘက်မှာ)
        if (cardBox1 != null) {
            FadeTransition fade1 = new FadeTransition(Duration.seconds(0.5), cardBox1);
            fade1.setFromValue(0);
            fade1.setToValue(1);

            TranslateTransition slide1 = new TranslateTransition(Duration.seconds(0.6), cardBox1);
            slide1.setFromX(-150);
            slide1.setToX(0);
            slide1.setToY(10); // End at upper position
            slide1.setDelay(Duration.millis(300));

            ParallelTransition parallel1 = new ParallelTransition(fade1, slide1);
            parallel1.play();
            System.out.println("Card 1 animation started");
        }

        // 4. Card 2 (အလယ်) - အောက်ကနေ အပေါ်ကို ဝင်လာမယ် (အပေါ်ဘက်မှာ)
        if (cardBox2 != null) {
            FadeTransition fade2 = new FadeTransition(Duration.seconds(0.5), cardBox2);
            fade2.setFromValue(0);
            fade2.setToValue(1);

            TranslateTransition slide2 = new TranslateTransition(Duration.seconds(0.6), cardBox2);
            slide2.setFromY(100);
            slide2.setToY(-30); // End at upper position
            slide2.setDelay(Duration.millis(200));

            ParallelTransition parallel2 = new ParallelTransition(fade2, slide2);
            parallel2.play();
            System.out.println("Card 2 animation started");
        }

        // 5. Card 3 (ညာဘက်) - ညာဘက်ကနေ ဝင်လာမယ် (အပေါ်ဘက်မှာ)
        if (cardBox3 != null) {
            FadeTransition fade3 = new FadeTransition(Duration.seconds(0.5), cardBox3);
            fade3.setFromValue(0);
            fade3.setToValue(1);

            TranslateTransition slide3 = new TranslateTransition(Duration.seconds(0.6), cardBox3);
            slide3.setFromX(150);
            slide3.setToX(0);
            slide3.setToY(10); // End at upper position
            slide3.setDelay(Duration.millis(400));

            ParallelTransition parallel3 = new ParallelTransition(fade3, slide3);
            parallel3.play();
            System.out.println("Card 3 animation started");
        }

        // 6. Buttons Animation
        if (homeButton != null) {
            animateButton(homeButton, 0);
        }
        if (registerButton != null) {
            animateButton(registerButton, 1);
        }
        if (loginButton != null) {
            animateButton(loginButton, 2);
        }
    }

    private void animateButton(Button button, int index) {
        button.setOpacity(0);
        button.setTranslateY(50);

        FadeTransition fade = new FadeTransition(Duration.seconds(0.4), button);
        fade.setFromValue(0);
        fade.setToValue(1);

        TranslateTransition slide = new TranslateTransition(Duration.seconds(0.5), button);
        slide.setFromY(50);
        slide.setToY(0);
        slide.setDelay(Duration.millis(500 + (index * 100)));

        ParallelTransition parallel = new ParallelTransition(fade, slide);
        parallel.play();
    }

    @FXML
    private void handleLoginButton(MouseEvent event) {
        try {
            if (loginContent == null) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("loginpf.fxml"));
                loginContent = loader.load();
            }

            if (!"login".equals(currentView)) {
                FadeTransition fadeOut = new FadeTransition(Duration.millis(200), mainBorderPane.getCenter());
                fadeOut.setFromValue(1);
                fadeOut.setToValue(0);
                fadeOut.setOnFinished(e -> {
                    mainBorderPane.setCenter(loginContent);
                    FadeTransition fadeIn = new FadeTransition(Duration.millis(200), mainBorderPane.getCenter());
                    fadeIn.setFromValue(0);
                    fadeIn.setToValue(1);
                    fadeIn.play();
                });
                fadeOut.play();
                currentView = "login";
            }

        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Error loading login form: " + e.getMessage());
        }
    }

    @FXML
    private void handleRegisterButton(MouseEvent event) {
        try {
            if (registerContent == null) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("empregistration.fxml"));
                registerContent = loader.load();
            }

            if (!"register".equals(currentView)) {
                FadeTransition fadeOut = new FadeTransition(Duration.millis(200), mainBorderPane.getCenter());
                fadeOut.setFromValue(1);
                fadeOut.setToValue(0);
                fadeOut.setOnFinished(e -> {
                    mainBorderPane.setCenter(registerContent);
                    FadeTransition fadeIn = new FadeTransition(Duration.millis(200), mainBorderPane.getCenter());
                    fadeIn.setFromValue(0);
                    fadeIn.setToValue(1);
                    fadeIn.play();
                });
                fadeOut.play();
                currentView = "register";
            }

        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Error loading registration form: " + e.getMessage());
        }
    }

    @FXML
    private void handleHomeButton(MouseEvent event) {
        if (originalHomeContent != null && !"home".equals(currentView)) {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(200), mainBorderPane.getCenter());
            fadeOut.setFromValue(1);
            fadeOut.setToValue(0);
            fadeOut.setOnFinished(e -> {
                mainBorderPane.setCenter(originalHomeContent);
                FadeTransition fadeIn = new FadeTransition(Duration.millis(200), mainBorderPane.getCenter());
                fadeIn.setFromValue(0);
                fadeIn.setToValue(1);
                fadeIn.play();

                // Reset and restart animation with cards in upper position
                resetCards();
                moveCardsToUpperPosition(); // Ensure cards stay upper
                startEntranceAnimation();
            });
            fadeOut.play();
            currentView = "home";
        }
    }

    private void resetCards() {
        if (cardBox1 != null) {
            cardBox1.setOpacity(0);
            cardBox1.setTranslateX(-150);
            cardBox1.setTranslateY(-25); // Upper position
        }
        if (cardBox2 != null) {
            cardBox2.setOpacity(0);
            cardBox2.setTranslateY(-30); // Upper position
        }
        if (cardBox3 != null) {
            cardBox3.setOpacity(0);
            cardBox3.setTranslateX(150);
            cardBox3.setTranslateY(-25); // Upper position
        }
    }

    public void navigateToRegister() {
        try {
            if (registerContent == null) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("empregistration.fxml"));
                registerContent = loader.load();
            }

            if (!"register".equals(currentView)) {
                mainBorderPane.setCenter(registerContent);
                currentView = "register";
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void navigateToLogin() {
        try {
            if (loginContent == null) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("loginpf.fxml"));
                loginContent = loader.load();
            }

            if (!"login".equals(currentView)) {
                mainBorderPane.setCenter(loginContent);
                currentView = "login";
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public String getCurrentView() {
        return currentView;
    }


    // Add this method to loginandregcon.java
    public void navigateToHome() {
        if (originalHomeContent != null && !"home".equals(currentView)) {
            mainBorderPane.setCenter(originalHomeContent);
            currentView = "home";

            // Reset and restart animation with cards in upper position
            resetCards();
            moveCardsToUpperPosition();
            startEntranceAnimation();
        }
    }



}