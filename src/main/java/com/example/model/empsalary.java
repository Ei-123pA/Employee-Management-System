package com.example.model;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;

public class empsalary {

    @FXML private TextField txtFilter;
    @FXML private VBox salaryCardsContainer;
    @FXML private Label lblRecordCount;

    private User currentUser;
    private Connection conn;
    private List<PayrollRecord> allRecords = new ArrayList<>();
    private String currentEmpCode; // Store employee code separately

    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM yyyy");

    public void setUser(User user) {
        this.currentUser = user;
        connectDB();

        // Get employee code from database using user's full name or email
        loadEmployeeCode();
    }


    @FXML
    public void initialize() {

        if (salaryCardsContainer != null) {
            salaryCardsContainer.setStyle("-fx-background-color:  #f1bff2; -fx-background:  #f1bff2;");
            salaryCardsContainer.setBackground(Background.EMPTY);
        }

        // Add search filter listener
        txtFilter.textProperty().addListener((observable, oldValue, newValue) -> {
            filterSalaryRecords(newValue);
        });
    }
    private void loadEmployeeCode() {
        try {
            // First try to get emp_code from employees table using fullname
            String sql = "SELECT e.emp_code, r.fullname FROM employees e " +
                    "JOIN register r ON e.reg_id = r.id " +
                    "WHERE r.fullname = ? OR r.email = ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, currentUser.getFullName());
            ps.setString(2, currentUser.getEmail());
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                currentEmpCode = rs.getString("emp_code");
                System.out.println("Found emp_code: " + currentEmpCode);
                loadEmployeePayroll(currentEmpCode);
            } else {
                showAlert("Error", "Employee code not found for: " + currentUser.getFullName(), Alert.AlertType.ERROR);
                salaryCardsContainer.getChildren().clear();
                Label errorLabel = new Label("No salary records found. Please contact HR.");
                errorLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 14px; -fx-padding: 20;");
                salaryCardsContainer.getChildren().add(errorLabel);
            }
        } catch(Exception e) {
            e.printStackTrace();
            showAlert("Error", "Failed to load employee data: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void connectDB() {
        try {
            conn = dbconnection.getConnection();
        } catch(Exception e){
            e.printStackTrace();
        }
    }

    private void loadEmployeePayroll(String empCode) {
        salaryCardsContainer.getChildren().clear();
        allRecords.clear();

        try {
            String sql = "SELECT * FROM payroll_details WHERE employee_id = ? ORDER BY start_date DESC";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, empCode);
            ResultSet rs = ps.executeQuery();

            while(rs.next()) {
                PayrollRecord record = new PayrollRecord();
                LocalDate start = rs.getDate("start_date").toLocalDate();
                LocalDate end = rs.getDate("end_date").toLocalDate();

                record.setStartDate(start);
                record.setEndDate(end);
                record.setMonthYear(start.getMonth() + " " + start.getYear());
                record.setBasicSalary(rs.getDouble("basic_salary"));
                record.setBonus(rs.getDouble("bonus"));
                record.setDeductions(rs.getDouble("deductions"));
                record.setNetSalary(rs.getDouble("net_salary"));
                record.setPayrollStatus(rs.getString("payroll_status"));
                record.setPaidDate(rs.getDate("created_at") != null ? rs.getDate("created_at").toLocalDate() : LocalDate.now());
                record.setEmployeeName(currentUser.getFullName());
                record.setEmployeeId(empCode);

                allRecords.add(record);
            }

            displaySalaryRecords(allRecords);

            if (lblRecordCount != null) {
                lblRecordCount.setText("📊 Total Records: " + allRecords.size());
            }

        } catch(Exception e){
            e.printStackTrace();
            showAlert("Error", "Failed to load salary records: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void filterSalaryRecords(String searchText) {
        if (searchText == null || searchText.trim().isEmpty()) {
            displaySalaryRecords(allRecords);
            return;
        }

        List<PayrollRecord> filtered = new ArrayList<>();
        String searchLower = searchText.toLowerCase().trim();

        for (PayrollRecord record : allRecords) {
            if (record.getStartDate().format(formatter).toLowerCase().contains(searchLower) ||
                    record.getEndDate().format(formatter).toLowerCase().contains(searchLower) ||
                    String.valueOf(record.getStartDate().getYear()).contains(searchLower) ||
                    record.getPayrollStatus().toLowerCase().contains(searchLower) ||
                    (record.getStartDate().getMonth().toString().toLowerCase().contains(searchLower))) {
                filtered.add(record);
            }
        }

        displaySalaryRecords(filtered);

        if (lblRecordCount != null) {
            lblRecordCount.setText("📊 Showing " + filtered.size() + " of " + allRecords.size() + " records");
        }
    }

    private void displaySalaryRecords(List<PayrollRecord> records) {
        salaryCardsContainer.getChildren().clear();

        // ✅ Force transparent background
        salaryCardsContainer.setStyle("-fx-background-color:  #f1bff2; -fx-background:  #f1bff2;");
        salaryCardsContainer.setBackground(Background.EMPTY);

        if (records.isEmpty()) {
            VBox emptyBox = new VBox();
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setPadding(new Insets(50));
            emptyBox.setSpacing(15);
            emptyBox.setStyle("-fx-background-color:  #f1bff2;");
            emptyBox.setBackground(Background.EMPTY);

            Label iconLabel = new Label("📭");
            iconLabel.setStyle("-fx-font-size: 48px;");

            Label noRecordsLabel = new Label("No salary records found");
            noRecordsLabel.setStyle("-fx-text-fill: #6b7280; -fx-font-size: 16px; -fx-font-weight: bold;");

            Label hintLabel = new Label("Your salary slips will appear here once payroll is processed.");
            hintLabel.setStyle("-fx-text-fill: #9ca3af; -fx-font-size: 12px;");

            emptyBox.getChildren().addAll(iconLabel, noRecordsLabel, hintLabel);
            salaryCardsContainer.getChildren().add(emptyBox);
            return;
        }

        salaryCardsContainer.getChildren().clear();

        // ✅ Force transparent - Strong method
        salaryCardsContainer.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        salaryCardsContainer.setBackground(new Background(new BackgroundFill(
                javafx.scene.paint.Color.TRANSPARENT,
                CornerRadii.EMPTY,
                Insets.EMPTY
        )));

        // Also make the parent scroll pane transparent
        ScrollPane scrollPane = (ScrollPane) salaryCardsContainer.getParent();
        if (scrollPane != null) {
            scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
            scrollPane.setBackground(Background.EMPTY);
        }

        for (PayrollRecord record : records) {
            HBox card = createPayrollCard(record);
            salaryCardsContainer.getChildren().add(card);
        }
    }

    private HBox createPayrollCard(PayrollRecord record) {
        HBox card = new HBox();
        card.setSpacing(20);
        card.setPadding(new Insets(20));
        card.setStyle(
                "-fx-background-color: linear-gradient(to right, #ffffff, #fafafa);" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-radius: 16;" +
                        "-fx-border-color: #e2e8f0;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 10, 0, 0, 3);"
        );
        card.setPrefWidth(900);
        card.setMaxWidth(Double.MAX_VALUE);

        // Add hover effect
        card.setOnMouseEntered(e -> card.setStyle(
                "-fx-background-color: linear-gradient(to right, #ffffff, #f8fafc);" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-radius: 16;" +
                        "-fx-border-color: #cbd5e1;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 15, 0, 0, 5);"
        ));
        card.setOnMouseExited(e -> card.setStyle(
                "-fx-background-color: linear-gradient(to right, #ffffff, #fafafa);" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-radius: 16;" +
                        "-fx-border-color: #e2e8f0;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 10, 0, 0, 3);"
        ));

        // Left section with month/year icon
        VBox iconBox = new VBox();
        iconBox.setAlignment(Pos.CENTER);
        iconBox.setMinWidth(80);
        iconBox.setMaxWidth(80);
        iconBox.setStyle("-fx-background-color: #eef2ff; -fx-background-radius: 12; -fx-padding: 15;");

        VBox monthBox = new VBox();
        monthBox.setAlignment(Pos.CENTER);

        Label monthLabel = new Label(record.getStartDate().getMonth().toString().substring(0, 3));
        monthLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #1e40af;");

        Label yearLabel = new Label(String.valueOf(record.getStartDate().getYear()));
        yearLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #64748b;");

        monthBox.getChildren().addAll(monthLabel, yearLabel);
        iconBox.getChildren().add(monthBox);

        // Middle section - Details
        VBox detailsBox = new VBox();
        detailsBox.setSpacing(10);
        HBox.setHgrow(detailsBox, Priority.ALWAYS);

        // Period with status badge
        HBox periodBox = new HBox();
        periodBox.setSpacing(15);
        periodBox.setAlignment(Pos.CENTER_LEFT);

        Label lblPeriod = new Label(
                record.getStartDate().format(formatter) + " - " + record.getEndDate().format(formatter)
        );
        lblPeriod.setStyle("-fx-font-weight: bold; -fx-text-fill: #1e40af; -fx-font-size: 16px;");

        Label lblStatus = new Label(record.getPayrollStatus());
        String statusStyle = record.getPayrollStatus().equalsIgnoreCase("Paid") ?
                "-fx-background-color: #d1fae5; -fx-text-fill: #065f46; -fx-padding: 4 12 4 12; -fx-background-radius: 20; -fx-font-size: 11px; -fx-font-weight: bold;" :
                "-fx-background-color: #fed7aa; -fx-text-fill: #92400e; -fx-padding: 4 12 4 12; -fx-background-radius: 20; -fx-font-size: 11px; -fx-font-weight: bold;";
        lblStatus.setStyle(statusStyle);

        periodBox.getChildren().addAll(lblPeriod, lblStatus);

        // Grid layout for details
        GridPane detailsGrid = new GridPane();
        detailsGrid.setHgap(50);
        detailsGrid.setVgap(10);

        // Row 0
        Label lblYearIcon = new Label("📅");
        lblYearIcon.setStyle("-fx-font-size: 14px;");
        Label lblYear = new Label("Year: " + record.getStartDate().getYear());
        lblYear.setStyle("-fx-text-fill: #4b5563; -fx-font-size: 13px;");

        Label lblPaidIcon = new Label("💳");
        lblPaidIcon.setStyle("-fx-font-size: 14px;");
        Label lblPaid = new Label("Paid: " + record.getPaidDate().format(formatter));
        lblPaid.setStyle("-fx-text-fill: #4b5563; -fx-font-size: 13px;");

        // Row 1
        Label lblBasicIcon = new Label("💰");
        lblBasicIcon.setStyle("-fx-font-size: 14px;");
        Label lblBasicSalary = new Label("Basic: " + String.format("%,.2f", record.getBasicSalary()) + " MMK");
        lblBasicSalary.setStyle("-fx-text-fill: #4b5563; -fx-font-size: 13px;");

        Label lblBonusIcon = new Label("🎁");
        lblBonusIcon.setStyle("-fx-font-size: 14px;");
        Label lblBonus = new Label("Bonus: " + String.format("%,.2f", record.getBonus()) + " MMK");
        lblBonus.setStyle("-fx-text-fill: #059669; -fx-font-size: 13px;");

        // Row 2
        Label lblDeductionsIcon = new Label("📉");
        lblDeductionsIcon.setStyle("-fx-font-size: 14px;");
        Label lblDeductions = new Label("Deductions: " + String.format("%,.2f", record.getDeductions()) + " MMK");
        lblDeductions.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px;");

        Label lblNetIcon = new Label("💵");
        lblNetIcon.setStyle("-fx-font-size: 14px;");
        Label lblNetSalary = new Label("Net: " + String.format("%,.2f", record.getNetSalary()) + " MMK");
        lblNetSalary.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold; -fx-font-size: 15px;");

        // Add to grid
        detailsGrid.add(lblYearIcon, 0, 0);
        detailsGrid.add(lblYear, 1, 0);
        detailsGrid.add(lblPaidIcon, 2, 0);
        detailsGrid.add(lblPaid, 3, 0);

        detailsGrid.add(lblBasicIcon, 0, 1);
        detailsGrid.add(lblBasicSalary, 1, 1);
        detailsGrid.add(lblBonusIcon, 2, 1);
        detailsGrid.add(lblBonus, 3, 1);

        detailsGrid.add(lblDeductionsIcon, 0, 2);
        detailsGrid.add(lblDeductions, 1, 2);
        detailsGrid.add(lblNetIcon, 2, 2);
        detailsGrid.add(lblNetSalary, 3, 2);

        detailsBox.getChildren().addAll(periodBox, detailsGrid);

        // Right section - Button
        VBox buttonBox = new VBox();
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        buttonBox.setMinWidth(120);

        Button viewSlipBtn = new Button("📄 View Slip");
        viewSlipBtn.setStyle(
                "-fx-background-color: #2563eb;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10 20 10 20;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;"
        );
        viewSlipBtn.setOnMouseEntered(e -> viewSlipBtn.setStyle(
                "-fx-background-color: #1d4ed8;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10 20 10 20;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;"
        ));
        viewSlipBtn.setOnMouseExited(e -> viewSlipBtn.setStyle(
                "-fx-background-color: #2563eb;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10 20 10 20;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;"
        ));

        viewSlipBtn.setOnAction(e -> showSalarySlipDialog(record));

        buttonBox.getChildren().add(viewSlipBtn);

        card.getChildren().addAll(iconBox, detailsBox, buttonBox);

        return card;
    }

    private void showSalarySlipDialog(PayrollRecord record) {
        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setTitle("Salary Slip - " + record.getStartDate().format(formatter) + " to " + record.getEndDate().format(formatter));
        dialogStage.setWidth(550);
        dialogStage.setHeight(700);
        dialogStage.setResizable(false);

        VBox dialogVBox = new VBox();
        dialogVBox.setSpacing(15);
        dialogVBox.setPadding(new Insets(25));
        dialogVBox.setStyle("-fx-background-color: linear-gradient(to bottom, #f8fafc, #f1f5f9);");

        // Header with Company Logo and Name
        VBox headerBox = new VBox();
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setSpacing(10);

        HBox logoContainer = new HBox();
        logoContainer.setAlignment(Pos.CENTER);
        logoContainer.setSpacing(15);

        ImageView companyIcon = null;
        try {
            InputStream logoStream = getClass().getResourceAsStream("/images/emplogo.png");
            if (logoStream == null) {
                logoStream = getClass().getResourceAsStream("emplogo.png");
            }
            if (logoStream != null) {
                Image companyImage = new Image(logoStream);
                companyIcon = new ImageView(companyImage);
                companyIcon.setFitWidth(60);
                companyIcon.setFitHeight(60);
                companyIcon.setPreserveRatio(true);
            }
        } catch(Exception e) {
            System.out.println("Could not load logo: " + e.getMessage());
        }

        if (companyIcon == null) {
            StackPane defaultLogo = new StackPane();
            defaultLogo.setStyle(
                    "-fx-background-color: linear-gradient(135deg, #1e40af, #3b82f6);" +
                            "-fx-background-radius: 30;" +
                            "-fx-min-width: 60;" +
                            "-fx-min-height: 60;"
            );
            Label companyInitial = new Label("WH");
            companyInitial.setStyle("-fx-text-fill: white; -fx-font-size: 22px; -fx-font-weight: bold;");
            defaultLogo.getChildren().add(companyInitial);
            logoContainer.getChildren().add(defaultLogo);
        } else {
            logoContainer.getChildren().add(companyIcon);
        }

        VBox companyInfoBox = new VBox();
        companyInfoBox.setAlignment(Pos.CENTER_LEFT);
        companyInfoBox.setSpacing(5);

        Label companyNameLabel = new Label("WorkHub");
        companyNameLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1e40af;");

        Label companyAddressLabel = new Label("HR Management System");
        companyAddressLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #6b7280;");

        companyInfoBox.getChildren().addAll(companyNameLabel, companyAddressLabel);
        logoContainer.getChildren().add(companyInfoBox);

        HBox.setHgrow(companyInfoBox, Priority.ALWAYS);
        headerBox.getChildren().add(logoContainer);

        // Title
        Label titleLabel = new Label("SALARY SLIP");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #1e40af; -fx-padding: 5 0 0 0;");
        headerBox.getChildren().add(titleLabel);

        Separator separator = new Separator();
        separator.setStyle("-fx-background-color: #cbd5e1;");

        // Employee Info
        VBox infoBox = new VBox();
        infoBox.setSpacing(10);
        infoBox.setStyle("-fx-background-color: white; -fx-padding: 18; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 12;");

        Label empInfoTitle = new Label("📋 EMPLOYEE INFORMATION");
        empInfoTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1e40af; -fx-letter-spacing: 1px;");

        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(20);
        infoGrid.setVgap(12);

        // Style for labels
        String labelStyle = "-fx-text-fill: #6b7280; -fx-font-size: 12px;";
        String valueStyle = "-fx-text-fill: #1f2937; -fx-font-size: 13px; -fx-font-weight: bold;";

        Label empNameLabel = new Label("Employee Name:");
        empNameLabel.setStyle(labelStyle);
        Label empNameValue = new Label(record.getEmployeeName());
        empNameValue.setStyle(valueStyle);

        Label empIdLabel = new Label("Employee ID:");
        empIdLabel.setStyle(labelStyle);
        Label empIdValue = new Label(record.getEmployeeId());
        empIdValue.setStyle(valueStyle);

        Label periodLabel = new Label("Pay Period:");
        periodLabel.setStyle(labelStyle);
        Label periodValue = new Label(record.getStartDate().format(formatter) + " - " + record.getEndDate().format(formatter));
        periodValue.setStyle(valueStyle);

        Label paidDateLabel = new Label("Payment Date:");
        paidDateLabel.setStyle(labelStyle);
        Label paidDateValue = new Label(record.getPaidDate().format(formatter));
        paidDateValue.setStyle(valueStyle);

        infoGrid.add(empNameLabel, 0, 0);
        infoGrid.add(empNameValue, 1, 0);
        infoGrid.add(empIdLabel, 0, 1);
        infoGrid.add(empIdValue, 1, 1);
        infoGrid.add(periodLabel, 0, 2);
        infoGrid.add(periodValue, 1, 2);
        infoGrid.add(paidDateLabel, 0, 3);
        infoGrid.add(paidDateValue, 1, 3);

        infoBox.getChildren().addAll(empInfoTitle, infoGrid);

        // Salary Details
        VBox salaryBox = new VBox();
        salaryBox.setSpacing(10);
        salaryBox.setStyle("-fx-background-color: white; -fx-padding: 18; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 12;");

        Label salaryDetailsTitle = new Label("💰 SALARY DETAILS");
        salaryDetailsTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1e40af; -fx-letter-spacing: 1px;");

        GridPane salaryGrid = new GridPane();
        salaryGrid.setHgap(20);
        salaryGrid.setVgap(12);

        String salaryLabelStyle = "-fx-text-fill: #6b7280; -fx-font-size: 13px;";
        String salaryValueStyle = "-fx-text-fill: #1f2937; -fx-font-size: 13px;";

        Label basicSalaryLabel = new Label("Basic Salary:");
        basicSalaryLabel.setStyle(salaryLabelStyle);
        Label basicSalaryValue = new Label(String.format("%,.2f", record.getBasicSalary()) + " MMK");
        basicSalaryValue.setStyle(salaryValueStyle);

        Label bonusLabel = new Label("Bonus:");
        bonusLabel.setStyle(salaryLabelStyle);
        Label bonusValue = new Label(String.format("%,.2f", record.getBonus()) + " MMK");
        bonusValue.setStyle("-fx-text-fill: #059669; -fx-font-size: 13px;");

        Label deductionsLabel = new Label("Deductions:");
        deductionsLabel.setStyle(salaryLabelStyle);
        Label deductionsValue = new Label(String.format("%,.2f", record.getDeductions()) + " MMK");
        deductionsValue.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px;");

        salaryGrid.add(basicSalaryLabel, 0, 0);
        salaryGrid.add(basicSalaryValue, 1, 0);
        salaryGrid.add(bonusLabel, 0, 1);
        salaryGrid.add(bonusValue, 1, 1);
        salaryGrid.add(deductionsLabel, 0, 2);
        salaryGrid.add(deductionsValue, 1, 2);

        salaryBox.getChildren().addAll(salaryDetailsTitle, salaryGrid);

        // Separator for net salary
        Separator thinSep = new Separator();
        thinSep.setStyle("-fx-background-color: #e2e8f0;");
        salaryBox.getChildren().add(thinSep);

        // Net Salary Box
        HBox netBox = new HBox();
        netBox.setAlignment(Pos.CENTER);
        netBox.setSpacing(20);
        netBox.setPadding(new Insets(10, 0, 5, 0));

        Label netSalaryLabel = new Label("NET SALARY:");
        netSalaryLabel.setStyle("-fx-text-fill: #1f2937; -fx-font-weight: bold; -fx-font-size: 16px;");

        Label netSalaryValue = new Label(String.format("%,.2f", record.getNetSalary()) + " MMK");
        netSalaryValue.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold; -fx-font-size: 20px;");

        netBox.getChildren().addAll(netSalaryLabel, netSalaryValue);
        salaryBox.getChildren().add(netBox);

        // Status
        VBox statusBox = new VBox();
        statusBox.setAlignment(Pos.CENTER);
        statusBox.setPadding(new Insets(5, 0, 5, 0));

        Label statusLabel = new Label("✓ " + record.getPayrollStatus());
        String statusColor = record.getPayrollStatus().equalsIgnoreCase("Paid") ? "#10b981" : "#f59e0b";
        statusLabel.setStyle("-fx-text-fill: " + statusColor + "; -fx-font-weight: bold; -fx-font-size: 14px;");
        statusBox.getChildren().add(statusLabel);

        // Buttons
        HBox buttonBox = new HBox();
        buttonBox.setSpacing(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(10, 0, 0, 0));

        Button downloadBtn = new Button("⬇ Download PDF");
        downloadBtn.setStyle(
                "-fx-background-color: #16a34a;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10 25 10 25;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;"
        );
        downloadBtn.setOnMouseEntered(e -> downloadBtn.setStyle(
                "-fx-background-color: #15803d;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10 25 10 25;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;"
        ));
        downloadBtn.setOnMouseExited(e -> downloadBtn.setStyle(
                "-fx-background-color: #16a34a;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10 25 10 25;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;"
        ));

        Button cancelBtn = new Button("✖ Close");
        cancelBtn.setStyle(
                "-fx-background-color: #6b7280;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10 25 10 25;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;"
        );
        cancelBtn.setOnMouseEntered(e -> cancelBtn.setStyle(
                "-fx-background-color: #4b5563;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10 25 10 25;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;"
        ));
        cancelBtn.setOnMouseExited(e -> cancelBtn.setStyle(
                "-fx-background-color: #6b7280;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10 25 10 25;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;"
        ));

        downloadBtn.setOnAction(e -> downloadSalarySlipPDF(record));
        cancelBtn.setOnAction(e -> dialogStage.close());

        buttonBox.getChildren().addAll(downloadBtn, cancelBtn);

        dialogVBox.getChildren().addAll(headerBox, separator, infoBox, salaryBox, statusBox, buttonBox);

        ScrollPane scrollPane = new ScrollPane(dialogVBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");

        Scene dialogScene = new Scene(scrollPane, 550, 700);
        dialogStage.setScene(dialogScene);
        dialogStage.showAndWait();
    }

    private void downloadSalarySlipPDF(PayrollRecord record) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Salary Slip");
        fileChooser.setInitialFileName("Salary_Slip_" + record.getEmployeeId() + "_" +
                record.getStartDate().getYear() + "_" + record.getStartDate().getMonthValue() + ".pdf");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));

        File file = fileChooser.showSaveDialog(null);

        if (file != null) {
            try {
                PdfWriter writer = new PdfWriter(new FileOutputStream(file));
                PdfDocument pdfDoc = new PdfDocument(writer);
                Document document = new Document(pdfDoc);

                // Title
                document.add(new Paragraph("WORKHUB HR MANAGEMENT SYSTEM")
                        .setTextAlignment(TextAlignment.CENTER)
                        .setFontSize(16)
                        .setBold());

                document.add(new Paragraph("SALARY SLIP")
                        .setTextAlignment(TextAlignment.CENTER)
                        .setFontSize(14)
                        .setBold());

                document.add(new Paragraph(" "));

                // Employee Information
                document.add(new Paragraph("EMPLOYEE INFORMATION")
                        .setFontSize(12)
                        .setBold()
                        .setUnderline());

                document.add(new Paragraph("Employee Name: " + record.getEmployeeName()));
                document.add(new Paragraph("Employee ID: " + record.getEmployeeId()));
                document.add(new Paragraph("Pay Period: " + record.getStartDate().format(formatter) + " - " + record.getEndDate().format(formatter)));
                document.add(new Paragraph("Payment Date: " + record.getPaidDate().format(formatter)));

                document.add(new Paragraph(" "));

                // Salary Details
                document.add(new Paragraph("SALARY DETAILS")
                        .setFontSize(12)
                        .setBold()
                        .setUnderline());

                Table table = new Table(UnitValue.createPercentArray(2));
                table.setWidth(UnitValue.createPercentValue(100));

                table.addCell("Basic Salary:");
                table.addCell(String.format("%,.2f MMK", record.getBasicSalary()));
                table.addCell("Bonus:");
                table.addCell(String.format("%,.2f MMK", record.getBonus()));
                table.addCell("Deductions:");
                table.addCell(String.format("%,.2f MMK", record.getDeductions()));

                document.add(table);

                document.add(new Paragraph(" "));
                document.add(new Paragraph("Net Salary: " + String.format("%,.2f MMK", record.getNetSalary()))
                        .setFontSize(12)
                        .setBold());

                document.add(new Paragraph(" "));
                document.add(new Paragraph("Status: " + record.getPayrollStatus())
                        .setFontSize(10));

                document.add(new Paragraph(" "));
                document.add(new Paragraph("Generated on: " + LocalDate.now().format(formatter))
                        .setFontSize(9)
                        .setTextAlignment(TextAlignment.CENTER));

                document.close();

                showAlert("Success", "Salary slip downloaded successfully!\n" + file.getAbsolutePath(), Alert.AlertType.INFORMATION);

            } catch (Exception e) {
                e.printStackTrace();
                showAlert("Error", "Failed to download PDF: " + e.getMessage(), Alert.AlertType.ERROR);
            }
        }
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // PayrollRecord class
    public static class PayrollRecord {
        private String monthYear;
        private LocalDate startDate;
        private LocalDate endDate;
        private double basicSalary;
        private double bonus;
        private double deductions;
        private double netSalary;
        private String payrollStatus;
        private LocalDate paidDate;
        private String employeeName;
        private String employeeId;

        // Getters and Setters
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public String getMonthYear() { return monthYear; }
        public void setMonthYear(String monthYear) { this.monthYear = monthYear; }
        public double getBasicSalary() { return basicSalary; }
        public void setBasicSalary(double basicSalary) { this.basicSalary = basicSalary; }
        public double getBonus() { return bonus; }
        public void setBonus(double bonus) { this.bonus = bonus; }
        public double getDeductions() { return deductions; }
        public void setDeductions(double deductions) { this.deductions = deductions; }
        public double getNetSalary() { return netSalary; }
        public void setNetSalary(double netSalary) { this.netSalary = netSalary; }
        public String getPayrollStatus() { return payrollStatus; }
        public void setPayrollStatus(String payrollStatus) { this.payrollStatus = payrollStatus; }
        public LocalDate getPaidDate() { return paidDate; }
        public void setPaidDate(LocalDate paidDate) { this.paidDate = paidDate; }
        public String getEmployeeName() { return employeeName; }
        public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
        public String getEmployeeId() { return employeeId; }
        public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    }
}