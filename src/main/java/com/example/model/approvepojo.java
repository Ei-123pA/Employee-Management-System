package com.example.model;

import javafx.beans.property.*;

import java.time.LocalDate;

public class approvepojo {


    private final SimpleStringProperty fullname;
    private final SimpleStringProperty gender;
    private ObjectProperty<LocalDate> dateOfBirth =
            new SimpleObjectProperty<>();
    private final SimpleStringProperty departments;
    private final SimpleStringProperty email;
    private SimpleStringProperty status;
   

    Object PropertyValueFactory;




    public approvepojo(String fullname, String gender,
                       LocalDate dateOfBirth, String departments, String email,String status) {
        this.fullname = new SimpleStringProperty(fullname);
        this.gender = new SimpleStringProperty(gender);

        this.dateOfBirth = new SimpleObjectProperty<>(dateOfBirth);
        this.departments = new SimpleStringProperty(departments);
        this.email = new SimpleStringProperty(email);
        this.status = new SimpleStringProperty(status);
        
    }

    

    public String getFullname() {
        return fullname.get();
    }

    public String getGender() {
        return gender.get();
    }

    public ObjectProperty<LocalDate> dateOfBirthProperty() {
        return dateOfBirth;
    }

    public String getDepartments() {
        return departments.get();
    }

    public String getEmail() {
        return email.get();
    }

    public String getStatus() {
        return status.get();
    }

    public void setStatus(String status) {
        this.status.set(status);
    }

    public StringProperty statusProperty() {
        return status;
    }


}
