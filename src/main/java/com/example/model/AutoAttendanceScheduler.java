package com.example.model;

import javafx.application.Platform;
import java.sql.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class AutoAttendanceScheduler {

    private static ScheduledExecutorService scheduler;
    private static boolean isRunning = false;

    // Start auto attendance scheduler (runs without login)
    public static void startScheduler() {
        if (isRunning) {
            System.out.println("Scheduler already running");
            return;
        }

        System.out.println("=========================================");
        System.out.println("=== AUTO ATTENDANCE SCHEDULER STARTED ===");
        System.out.println("=== No Login Required                 ===");
        System.out.println("=========================================");

        // Run immediately on startup in background thread
        new Thread(() -> {
            try {
                Thread.sleep(5000); // Wait 5 seconds for DB connection
                runAutoAttendance();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();

        // Schedule to run every day at 1:00 AM
        scheduler = Executors.newSingleThreadScheduledExecutor();

        // Calculate delay until next 1:00 AM
        LocalTime now = LocalTime.now();
        LocalTime targetTime = LocalTime.of(1, 0);
        long initialDelay;
        if (now.isBefore(targetTime)) {
            initialDelay = java.time.Duration.between(now, targetTime).getSeconds();
        } else {
            initialDelay = java.time.Duration.between(now, LocalTime.MIDNIGHT).getSeconds()
                    + targetTime.toSecondOfDay();
        }

        System.out.println("Next auto attendance run at: " + targetTime);
        System.out.println("Initial delay: " + initialDelay + " seconds");

        scheduler.scheduleAtFixedRate(() -> {
            System.out.println("[" + LocalTime.now() + "] Auto attendance scheduler running...");
            runAutoAttendance();
        }, initialDelay, 86400, TimeUnit.SECONDS); // Run every 24 hours

        isRunning = true;
    }

    public static void stopScheduler() {
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdown();
            isRunning = false;
            System.out.println("Auto Attendance Scheduler Stopped");
        }
    }

    public static void runAutoAttendance() {
        System.out.println("[" + LocalTime.now() + "] Running auto attendance update...");

        // Get all active employees (not resigned)
        String getAllEmployees = "SELECT emp_code, start_date, COALESCE(start_date, CURDATE()) as effective_start FROM employees WHERE emp_code NOT IN (SELECT emp_code FROM resign)";

        int totalEmployees = 0;
        int totalRecordsCreated = 0;

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(getAllEmployees);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String empCode = rs.getString("emp_code");
                Date startDateSql = rs.getDate("effective_start");
                LocalDate startDate = (startDateSql != null) ? startDateSql.toLocalDate() : LocalDate.now().minusMonths(6);

                // Create absent records for this employee
                int created = createAbsentRecordsForEmployee(empCode, startDate);
                totalRecordsCreated += created;
                totalEmployees++;
            }

            System.out.println("Auto attendance update completed!");
            System.out.println("  - Employees processed: " + totalEmployees);
            System.out.println("  - Records created/updated: " + totalRecordsCreated);

        } catch (SQLException e) {
            System.err.println("Error in auto attendance scheduler: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static int createAbsentRecordsForEmployee(String empCode, LocalDate startDate) {
        LocalDate today = LocalDate.now();
        LocalDate endDate = today.plusMonths(3); // Create up to 3 months in future
        LocalDate current = startDate;

        int createdCount = 0;

        while (!current.isAfter(endDate)) {
            if (isWorkingDay(current)) {
                if (createOrUpdateAbsentRecord(empCode, current)) {
                    createdCount++;
                }
            }
            current = current.plusDays(1);
        }

        if (createdCount > 0) {
            System.out.println("  - Employee " + empCode + ": " + createdCount + " records");
        }
        return createdCount;
    }

    private static boolean createOrUpdateAbsentRecord(String empCode, LocalDate date) {
        try (Connection con = dbconnection.getConnection()) {
            // Check if attendance record exists
            String checkSql = "SELECT time_in, time_out, status FROM attendance WHERE emp_id = ? AND attendance_date = ?";
            boolean recordExists = false;
            Time timeIn = null;
            Time timeOut = null;
            String currentStatus = null;

            try (PreparedStatement ps = con.prepareStatement(checkSql)) {
                ps.setString(1, empCode);
                ps.setDate(2, Date.valueOf(date));
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    recordExists = true;
                    timeIn = rs.getTime("time_in");
                    timeOut = rs.getTime("time_out");
                    currentStatus = rs.getString("status");
                }
            }

            // Check if on approved leave
            boolean isOnLeave = isOnApprovedLeave(empCode, date);
            double hourLeave = getApprovedHourLeaveForDate(empCode, date);

            // Determine appropriate status
            String newStatus = null;
            if (isOnLeave) {
                if (hourLeave > 0) {
                    newStatus = "🌴 Paid Leave + Hour Leave (" + hourLeave + "h)";
                } else {
                    newStatus = "🌴 On Paid Leave";
                }
            } else if (hourLeave > 0 && timeIn == null) {
                newStatus = "Hour Leave (" + hourLeave + "h)";
            } else if (timeIn != null && timeOut == null) {
                // Has check-in but no check-out
                LocalTime checkInTime = timeIn.toLocalTime();
                LocalTime graceTime = LocalTime.of(9, 0).plusMinutes(15);
                boolean isLate = checkInTime.isAfter(graceTime);
                if (isLate) {
                    newStatus = "Late";
                } else {
                    newStatus = "Present";
                }
                if (hourLeave > 0) {
                    newStatus = newStatus + " (Hour Leave: " + hourLeave + "h)";
                }
            } else if (timeIn != null && timeOut != null) {
                // Has both check-in and check-out
                LocalTime checkInTime = timeIn.toLocalTime();
                LocalTime graceTime = LocalTime.of(9, 0).plusMinutes(15);
                boolean isLate = checkInTime.isAfter(graceTime);
                if (isLate) {
                    newStatus = "Late";
                } else {
                    newStatus = "Present";
                }
                if (hourLeave > 0) {
                    newStatus = newStatus + " (Hour Leave: " + hourLeave + "h)";
                }
            } else if (timeIn == null && !isOnLeave && hourLeave == 0) {
                newStatus = "Absent";
            }

            // Create or update record
            if (!recordExists && newStatus != null) {
                String insertSql = "INSERT INTO attendance (emp_id, attendance_date, status, total_hours, total_minutes) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement insertPs = con.prepareStatement(insertSql)) {
                    insertPs.setString(1, empCode);
                    insertPs.setDate(2, Date.valueOf(date));
                    insertPs.setString(3, newStatus);
                    insertPs.setDouble(4, 0.0);
                    insertPs.setInt(5, 0);
                    insertPs.executeUpdate();
                    return true;
                }
            } else if (recordExists && newStatus != null && !newStatus.equals(currentStatus) && timeIn == null) {
                // Update status only if no check-in (don't override user's check-in)
                String updateSql = "UPDATE attendance SET status = ? WHERE emp_id = ? AND attendance_date = ? AND time_in IS NULL";
                try (PreparedStatement updatePs = con.prepareStatement(updateSql)) {
                    updatePs.setString(1, newStatus);
                    updatePs.setString(2, empCode);
                    updatePs.setDate(3, Date.valueOf(date));
                    int updated = updatePs.executeUpdate();
                    return updated > 0;
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private static boolean isWorkingDay(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY;
    }

    private static boolean isOnApprovedLeave(String empId, LocalDate date) {
        String sql = "SELECT COUNT(*) FROM leavereport WHERE employee_id = ? AND start_date <= ? AND end_date >= ? AND status = 'APPROVED'";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empId);
            ps.setDate(2, Date.valueOf(date));
            ps.setDate(3, Date.valueOf(date));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private static double getApprovedHourLeaveForDate(String empId, LocalDate date) {
        String sql = "SELECT SUM(TIMESTAMPDIFF(HOUR, start_time, end_time)) as total_hours FROM hour_leave WHERE employee_id = ? AND date = ? AND status = 'APPROVED'";
        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, empId);
            ps.setDate(2, Date.valueOf(date));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getDouble("total_hours");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
}