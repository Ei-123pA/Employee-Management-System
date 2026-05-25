package com.example.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class activitydao {

    // ✅ Show ONLY approved users who are NOT yet in employees table
    public List<notipojo> fetchActivities() {
        List<notipojo> list = new ArrayList<>();

        // Query: Get approved users from register
        // who do NOT exist in employees table
        String sql = """
            SELECT r.* 
            FROM register r
            WHERE r.status = 'approved' 
            AND r.id NOT IN (
                SELECT e.reg_id 
                FROM employees e 
                WHERE e.reg_id IS NOT NULL
            )
            ORDER BY r.updated_at DESC
            """;

        try (Connection con = dbconnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                list.add(new notipojo(
                        rs.getString("fullname"),
                        rs.getString("departments"),
                        rs.getString("status"),
                        rs.getInt("id"),
                        rs.getString("updated_at")
                ));
            }

            System.out.println("Found " + list.size() + " approved users not yet added as employees");

        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // ✅ Check if a user is already an employee
    public boolean isAlreadyEmployee(int registerId) {
        String sql = "SELECT COUNT(*) FROM employees WHERE reg_id = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, registerId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public void markActivityCompleted(int registerId) {
        String sql = "UPDATE register SET status = 'approved' WHERE id = ?";

        try (Connection con = dbconnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, registerId);
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}