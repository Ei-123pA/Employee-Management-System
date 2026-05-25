package com.example.model;




import javafx.scene.image.Image;

import java.sql.Date;

public class Employee {

    private String empCode;
    public String fullname;
    private String email;
    private String departmentName;
    private String roleName;
    private Date startDate;
    private double salary;
    public Image profileImage;

    // ✅ Constructor
    public Employee(String empCode, String fullname, String email,
                    String departmentName, String roleName,
                    Date startDate, double salary, Image profileImage) {

        this.empCode = empCode;
        this.fullname = fullname;
        this.email = email;
        this.departmentName = departmentName;
        this.roleName = roleName;
        this.startDate = startDate;
        this.salary = salary;
        this.profileImage = profileImage;
    }

    // ✅ Getters

    public String getEmpCode() {
        return empCode;
    }

    public String getFullname() {
        return fullname;
    }

    public String getEmail() {
        return email;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public String getRoleName() {
        return roleName;
    }

    public Date getStartDate() {
        return startDate;
    }

    public double getSalary() {
        return salary;
    }

    public Image getProfileImage() { return profileImage; }
}

