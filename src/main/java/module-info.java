module com.example.model {
    requires javafx.controls;
    requires javafx.fxml;

//    requires org.controlsfx.controls;
//    requires com.dlsc.formsfx;
//    requires java.xml;
    requires java.sql;
    requires java.desktop;
    requires jdk.compiler;
    requires mysql.connector.j;
    requires kernel;
    requires layout;
    requires java.mail;
    //requires jav.media;
    //requires javafx.web;

    // Open packages to JavaFX for reflection
    opens com.example.model to javafx.fxml;



    // Export packages
    exports com.example.model;

    //exports com.example.controller;

    //opens com.example.model.controller to javafx.fxml;
}