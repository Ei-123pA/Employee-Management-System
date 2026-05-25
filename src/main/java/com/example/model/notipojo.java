package com.example.model;

import java.security.Timestamp;

public class notipojo {
    private int registerId;
    private String name;
    private String departments;
    private String status;
    private String approveDate; // 👈 add this






    public notipojo( String name,String departments, String status,int registerId,String approveDate) {

        this.name = name;

        this.departments = departments;
        this.status = status;
        this.registerId = registerId;
        this.approveDate = approveDate;

    }

    // Getters
    public String getName() { return name; }
    public String getApproveDate() { return approveDate; }

    public String getDepartments() {
        return departments;
    }

    public String getStatus() {
        return status;
    }

    public int getRegisterId() {
        return registerId;
    }
}

