package com.example.model;



import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;

public class workReportPojo {

    private SimpleStringProperty empId;
    private SimpleStringProperty name;
    private SimpleStringProperty department;
    private SimpleStringProperty role;
    private SimpleStringProperty status;
    private SimpleStringProperty reason;
    private SimpleStringProperty date;
    private SimpleStringProperty stdate;
    private SimpleStringProperty endate;
    private SimpleStringProperty leaveType;
    private SimpleIntegerProperty id;

    public workReportPojo(Integer id,String empId, String name, String department, String role, String status,  String date,String reason) {
        this.empId = new SimpleStringProperty(empId);
        this.name = new SimpleStringProperty(name);
        this.department = new SimpleStringProperty(department);
        this.role = new SimpleStringProperty(role);
        this.status = new SimpleStringProperty(status);

        this.date = new SimpleStringProperty(date);
        this.reason = new SimpleStringProperty(reason);
        this.id = new SimpleIntegerProperty(id);
    }

    public workReportPojo(String empId, String name, String department, String role,  String leaveType,String stdate,String endate,String status,String reason) {
        this.empId = new SimpleStringProperty(empId);
        this.name = new SimpleStringProperty(name);
        this.department = new SimpleStringProperty(department);
        this.role = new SimpleStringProperty(role);
        this.status = new SimpleStringProperty(status);
        this.leaveType = new SimpleStringProperty(leaveType);
        this.stdate=new SimpleStringProperty(stdate);
        this.endate=new SimpleStringProperty(endate);
        this.reason = new SimpleStringProperty(reason);


    }

    // Getters


    public String getEndate() {
        return endate.get();
    }

    public Integer getId() {
        return id.get();
    }

    public String getLeaveType() {
        return leaveType.get();
    }

    public String getStdate() {
        return stdate.get();
    }

    public String getEmpId() {
        return empId.get();
    }

    public String getReason() {
        return reason.get();
    }

    public String getName() { return name.get(); }
    public String getDepartment() { return department.get(); }
    public String getRole() { return role.get(); }
    public String getStatus() { return status.get(); }

    public String getDate() { return date.get(); }

    // Setters (optional)

    public void setEmpId(String empId) {
        this.empId.set(empId);
    }

    public void setName(String value) { name.set(value); }
    public void setDepartment(String value) { department.set(value); }
    public void setRole(String value) { role.set(value); }
    public void setStatus(String value) { status.set(value); }

    public void setDate(String value) { date.set(value); }
}
