package com.example.model;

public class LeaveTypePojo {
    private int id;
    private String leaveName;
    private int totalDays;
    private String status;

    // ✅ ထပ်ထည့်ရမည့် fields
    private int usedDays;
    private int remainingDays;

    public LeaveTypePojo(int id, String leaveName, int totalDays, String status) {
        this.id = id;
        this.leaveName = leaveName;
        this.totalDays = totalDays;
        this.status = status;
        this.usedDays = 0;
        this.remainingDays = totalDays;
    }

    // Getters and Setters
    public int getId() { return id; }
    public String getLeaveName() { return leaveName; }
    public int getTotalDays() { return totalDays; }
    public String getStatus() { return status; }

    public int getUsedDays() { return usedDays; }
    public void setUsedDays(int usedDays) {
        this.usedDays = usedDays;
        this.remainingDays = this.totalDays - this.usedDays;
    }

    public int getRemainingDays() { return remainingDays; }

    public void setId(int id) { this.id = id; }
    public void setLeaveName(String leaveName) { this.leaveName = leaveName; }
    public void setTotalDays(int totalDays) { this.totalDays = totalDays; }
    public void setStatus(String status) { this.status = status; }
}