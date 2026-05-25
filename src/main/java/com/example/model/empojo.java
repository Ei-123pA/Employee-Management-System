package com.example.model;

import javafx.scene.image.Image;
import java.time.LocalDate;

public class empojo {

    private String empCode;
    private String fullName;
    private String email;
    private String department;
    private String role;
    private LocalDate startDate;
    private double salary;
    private Image profileImage;

    private String action;
    private LocalDate resignDate;
    private String status;
    private String phone;

    // Constructor accepts Image directly
    public empojo(String empCode, String fullName, String email,
                  String department, String role,
                  LocalDate startDate, double salary, Image profileImage) {

        this.empCode = empCode;
        this.fullName = fullName;
        this.email = email;
        this.department = department;
        this.role = role;
        this.startDate = startDate;
        this.salary = salary;
        this.profileImage = profileImage; // store directly
    }

    public empojo(String empCode, String fullName, String email,
                  String department, String role,
                  LocalDate startDate, String action, Image profileImage,String phone,double salary) {//this is for empcon

        this.empCode = empCode;
        this.fullName = fullName;
        this.email = email;
        this.department = department;
        this.role = role;
        this.startDate = startDate;
        this.action = action;
        this.profileImage = profileImage; // store directly
        this.phone = phone;
        this.salary = salary;
    }

    public empojo(String empCode, String fullName, String email, String department,
                  String role, LocalDate resignDate, Image profileImage, String status,
                  LocalDate startDate) {
        this.empCode = empCode;
        this.fullName = fullName;
        this.email = email;
        this.department = department;
        this.role = role;
        this.resignDate = resignDate;
        this.profileImage = profileImage;
        this.status = status;
        this.startDate = startDate;
    }
    // ===== GETTERS =====

    public LocalDate getResignDate() {
        return resignDate;
    }

    public String getStatus() {
        return status;
    }

    public String getEmpCode() { return empCode; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getDepartment() { return department; }
    public String getRole() { return role; }
    public LocalDate getStartDate() { return startDate; }
    public double getSalary() { return salary; }
    public Image getProfileImage() { return profileImage; }

    public void setEmpCode(String empCode) {
        this.empCode = empCode;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public void setSalary(double salary) {
        this.salary = salary;
    }

    public void setProfileImage(Image profileImage) {
        this.profileImage = profileImage;
    }

    public void setAction(String action) {
        this.action = action;
    }



    public void setStatus(String status) {
        this.status = status;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }


    public String getAction() {
        return action;
    }
    public String getPhone() {
        return phone;
    }
}
