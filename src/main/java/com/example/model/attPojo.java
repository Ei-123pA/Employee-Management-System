package com.example.model;

public class attPojo {

    private String empId;
    private String name;
    private String date;
    private String checkIn;
    private String checkOut;
    private String status;

    public attPojo(String empId, String name, String date,
                      String checkIn, String checkOut, String status) {
        this.empId = empId;
        this.name = name;
        this.date = date;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.status = status;
    }

    public String getEmpId() { return empId; }
    public String getName() { return name; }
    public String getDate() { return date; }
    public String getCheckIn() { return checkIn; }
    public String getCheckOut() { return checkOut; }
    public String getStatus() { return status; }
}
