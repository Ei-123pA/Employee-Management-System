package com.example.model;

public class HourLeavePojo {
    private int id;
    private String empId;
    private String name;
    private String department;
    private String role;
    private String leaveDate;
    private String startTime;
    private String endTime;
    private String status;
    private String reason;
    private String totalHours;

    public HourLeavePojo(int id, String empId, String name, String department, String role,
                         String leaveDate, String startTime, String endTime,
                         String status, String reason) {
        this.id = id;
        this.empId = empId;
        this.name = name;
        this.department = department;
        this.role = role;
        this.leaveDate = leaveDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.reason = reason;
        this.totalHours = calculateTotalHours(startTime, endTime);
    }

    private String calculateTotalHours(String start, String end) {
        try {
            java.time.LocalTime startTime = java.time.LocalTime.parse(start);
            java.time.LocalTime endTime = java.time.LocalTime.parse(end);
            long minutes = java.time.temporal.ChronoUnit.MINUTES.between(startTime, endTime);
            double hours = Math.round((minutes / 60.0) * 10) / 10.0;
            return String.valueOf(hours);
        } catch (Exception e) {
            return "0";
        }
    }

    // Getters
    public int getId() { return id; }
    public String getEmpId() { return empId; }
    public String getName() { return name; }
    public String getDepartment() { return department; }
    public String getRole() { return role; }
    public String getLeaveDate() { return leaveDate; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public String getStatus() { return status; }
    public String getReason() { return reason; }
    public String getTotalHours() { return totalHours; }

    // Setters
    public void setId(int id) { this.id = id; }
    public void setEmpId(String empId) { this.empId = empId; }
    public void setName(String name) { this.name = name; }
    public void setDepartment(String department) { this.department = department; }
    public void setRole(String role) { this.role = role; }
    public void setLeaveDate(String leaveDate) { this.leaveDate = leaveDate; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public void setStatus(String status) { this.status = status; }
    public void setReason(String reason) { this.reason = reason; }
    public void setTotalHours(String totalHours) { this.totalHours = totalHours; }
}