package com.example.model;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;

public class SalaryHistoryPojo {

    private final SimpleStringProperty employeeCode;
    private final SimpleStringProperty employeeName;
    private final SimpleDoubleProperty basicSalary;
    private final SimpleDoubleProperty bonus;
    private final SimpleDoubleProperty deductions;
    private final SimpleDoubleProperty leaveDeduction;
    private final SimpleDoubleProperty grossSalary;
    private final SimpleDoubleProperty netSalary;
    private final SimpleStringProperty payPeriod;
    private final SimpleStringProperty status;

    public SalaryHistoryPojo(String employeeCode, String employeeName,
                             double basicSalary, double bonus, double deductions,
                             double leaveDeduction, double grossSalary, double netSalary,
                             String payPeriod, String status) {
        this.employeeCode = new SimpleStringProperty(employeeCode);
        this.employeeName = new SimpleStringProperty(employeeName);
        this.basicSalary = new SimpleDoubleProperty(basicSalary);
        this.bonus = new SimpleDoubleProperty(bonus);
        this.deductions = new SimpleDoubleProperty(deductions);
        this.leaveDeduction = new SimpleDoubleProperty(leaveDeduction);
        this.grossSalary = new SimpleDoubleProperty(grossSalary);
        this.netSalary = new SimpleDoubleProperty(netSalary);
        this.payPeriod = new SimpleStringProperty(payPeriod);
        this.status = new SimpleStringProperty(status);
    }

    // Getters
    public String getEmployeeCode() { return employeeCode.get(); }
    public String getEmployeeName() { return employeeName.get(); }
    public double getBasicSalary() { return basicSalary.get(); }
    public double getBonus() { return bonus.get(); }
    public double getDeductions() { return deductions.get(); }
    public double getLeaveDeduction() { return leaveDeduction.get(); }
    public double getGrossSalary() { return grossSalary.get(); }
    public double getNetSalary() { return netSalary.get(); }
    public String getPayPeriod() { return payPeriod.get(); }
    public String getStatus() { return status.get(); }
}