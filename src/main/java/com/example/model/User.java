package com.example.model;

import javafx.scene.image.Image;
import java.io.ByteArrayInputStream;
import java.sql.Date;
import java.sql.Timestamp;

public class User {

    // Database columns
    private int id;
    private String username;
    private String password;
    private String role;          // Admin, HR, Employee
    private String fullName;
    private String email;
    private String position;
    private Date hireDate;
    private double salary;
    private String gender;        // Male, Female, Other
    private String address;
    private String profileImage;
    private String phone;
    private String status;        // Active, Inactive
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // For profile image as byte array (for LONGBLOB)
    private byte[] profileImageBytes;

    // ==================== CONSTRUCTORS ====================

    // Default constructor
    public User() {}

    // Minimal constructor for login
    public User(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }

    // Constructor for display (without sensitive data)
    public User(int id, String username, String fullName, String role) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
    }

    // Constructor with profile image bytes
    public User(int id, String username, String fullName, String role, byte[] profileImageBytes) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.profileImageBytes = profileImageBytes;
    }

    // Full constructor
    public User(int id, String username, String password, String role, String fullName,
                String email, String position, Date hireDate, double salary, String gender,
                String address, String profileImage, String phone, String status,
                Timestamp createdAt, Timestamp updatedAt) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.role = role;
        this.fullName = fullName;
        this.email = email;
        this.position = position;
        this.hireDate = hireDate;
        this.salary = salary;
        this.gender = gender;
        this.address = address;
        this.profileImage = profileImage;
        this.phone = phone;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // ==================== GETTERS AND SETTERS ====================

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public Date getHireDate() {
        return hireDate;
    }

    public void setHireDate(Date hireDate) {
        this.hireDate = hireDate;
    }

    public double getSalary() {
        return salary;
    }

    public void setSalary(double salary) {
        this.salary = salary;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getProfileImage() {
        return profileImage;
    }

    public void setProfileImage(String profileImage) {
        this.profileImage = profileImage;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    public byte[] getProfileImageBytes() {
        return profileImageBytes;
    }

    public void setProfileImageBytes(byte[] profileImageBytes) {
        this.profileImageBytes = profileImageBytes;
    }

    // ==================== HELPER METHODS ====================

    // Get display name (full name or username)
    public String getDisplayName() {
        if (fullName != null && !fullName.trim().isEmpty()) {
            return fullName;
        }
        return username != null ? username : "Unknown";
    }

    // Check if user is active
    public boolean isActive() {
        return "Active".equals(status);
    }

    // ✅ ADD THIS METHOD - IMPORTANT for admincon.java
    public void setActive(boolean active) {
        this.status = active ? "Active" : "Inactive";
    }

    // Get status badge (for UI display)
    public String getStatusBadge() {
        if (isActive()) {
            return "🟢 Active";
        } else {
            return "🔴 Inactive";
        }
    }

    // Get status with color (for UI display)
    public String getStatusWithColor() {
        if (isActive()) {
            return "-fx-text-fill: #27ae60; 🟢 Active";
        } else {
            return "-fx-text-fill: #e74c3c; 🔴 Inactive";
        }
    }

    // Get gender icon
    public String getGenderIcon() {
        if (gender == null) return "👤";
        switch(gender) {
            case "Male": return "👨";
            case "Female": return "👩";
            case "Other": return "👤";
            default: return "👤";
        }
    }

    // Get formatted salary
    public String getFormattedSalary() {
        return String.format("%,.0f MMK", salary);
    }

    // Get role badge color (CSS)
    public String getRoleColor() {
        if (role == null) return "#95a5a6";
        switch(role) {
            case "Admin": return "#e74c3c";
            case "HR": return "#3498db";
            case "Employee": return "#2ecc71";
            default: return "#95a5a6";
        }
    }

    // Get role icon
    public String getRoleIcon() {
        if (role == null) return "👤";
        switch(role) {
            case "Admin": return "👑";
            case "HR": return "📋";
            case "Employee": return "👨‍💻";
            default: return "👤";
        }
    }

    // Get formatted hire date
    public String getFormattedHireDate() {
        if (hireDate == null) return "N/A";
        return hireDate.toString();
    }

    // Get profile image as JavaFX Image
    public Image getProfileImageFX() {
        if (profileImageBytes != null && profileImageBytes.length > 0) {
            try {
                return new Image(new ByteArrayInputStream(profileImageBytes));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    // Check if user has profile image
    public boolean hasProfileImage() {
        return profileImageBytes != null && profileImageBytes.length > 0;
    }

    // ==================== STATIC HELPER METHODS ====================

    // Get role options for combo box
    public static String[] getRoleOptions() {
        return new String[]{"Admin", "HR", "Employee"};
    }

    // Get gender options for combo box
    public static String[] getGenderOptions() {
        return new String[]{"Male", "Female", "Other"};
    }

    // Get status options for combo box
    public static String[] getStatusOptions() {
        return new String[]{"Active", "Inactive"};
    }

    // ==================== TO STRING ====================

    @Override
    public String toString() {
        return getDisplayName() + " (" + role + ")";
    }

    // For debugging
    public String toDebugString() {
        return "User{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", fullName='" + fullName + '\'' +
                ", role='" + role + '\'' +
                ", email='" + email + '\'' +
                ", status='" + status + '\'' +
                ", hasImage=" + (profileImageBytes != null && profileImageBytes.length > 0) +
                '}';
    }
}