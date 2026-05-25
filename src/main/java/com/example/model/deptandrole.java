package com.example.model;

import javafx.beans.property.SimpleStringProperty;

public class deptandrole {
    private final SimpleStringProperty deptId;
    private final SimpleStringProperty deptName;
    private final SimpleStringProperty action;
    private final SimpleStringProperty status;
    private final SimpleStringProperty role;

    // Constructor 1: 3 parameters (Department only)
    public deptandrole(String deptId, String deptName, String action) {
        this.deptId = new SimpleStringProperty(deptId);
        this.deptName = new SimpleStringProperty(deptName);
        this.action = new SimpleStringProperty(action);
        this.role = new SimpleStringProperty("");
        this.status = new SimpleStringProperty("");
    }

    // Constructor 2: 4 parameters (Department with status) - ADD THIS
    public deptandrole(String deptId, String deptName, String action, String status) {
        this.deptId = new SimpleStringProperty(deptId);
        this.deptName = new SimpleStringProperty(deptName);
        this.action = new SimpleStringProperty(action);
        this.role = new SimpleStringProperty("");
        this.status = new SimpleStringProperty(status);
    }

    // Constructor 3: 5 parameters (Department and Role with status)
    public deptandrole(String deptId, String deptName, String role, String action, String status) {
        this.deptId = new SimpleStringProperty(deptId);
        this.deptName = new SimpleStringProperty(deptName);
        this.role = new SimpleStringProperty(role);
        this.action = new SimpleStringProperty(action);
        this.status = new SimpleStringProperty(status);
    }

    public String getStatus() { return status.get(); }
    public String getRole() { return role.get(); }
    public String getDeptId() { return deptId.get(); }
    public String getDeptName() { return deptName.get(); }
    public String getAction() { return action.get(); }

    public void setDeptId(String val) { deptId.set(val); }
    public void setDeptName(String val) { deptName.set(val); }
    public void setAction(String val) { action.set(val); }
    public void setStatus(String val) { status.set(val); }
    public void setRole(String val) { role.set(val); }
}