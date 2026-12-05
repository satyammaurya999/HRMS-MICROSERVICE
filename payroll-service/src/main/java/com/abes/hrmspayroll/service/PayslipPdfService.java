package com.abes.hrmspayroll.service;

import com.abes.hrmspayroll.config.SecurityConfig;
import com.abes.hrmspayroll.entity.PayrollRecord;
import com.abes.hrmspayroll.exception.ResourceNotFoundException;
import com.abes.hrmspayroll.repository.PayrollRecordRepository;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class PayslipPdfService {

    private final PayrollRecordRepository payrollRecordRepository;
    private final SecurityConfig securityConfig;

    @Value("${hrms.company.name:PeopleDesk HRMS Technologies Pvt. Ltd.}")
    private String companyName;

    @Value("${hrms.company.address:Enterprise IT Park, Sector 62, Noida - 201309, India}")
    private String companyAddress;

    @Value("${hrms.company.currency-prefix:INR }")
    private String currencyPrefix;

    public PayslipPdfService(PayrollRecordRepository payrollRecordRepository, SecurityConfig securityConfig) {
        this.payrollRecordRepository = payrollRecordRepository;
        this.securityConfig = securityConfig;
    }

    @Transactional(readOnly = true)
    public byte[] generatePayslipById(long payrollId) {
        PayrollRecord record = payrollRecordRepository.findById(payrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll record not found with ID: " + payrollId));
        securityConfig.verifyEmployeeAccess(record.getEmployeeId());
        return renderPayslipPdf(record);
    }

    @Transactional(readOnly = true)
    public byte[] generatePayslipByEmployeeAndMonth(int employeeId, String month) {
        securityConfig.verifyEmployeeAccess(employeeId);
        PayrollRecord record = payrollRecordRepository.findByEmployeeIdAndPayrollMonth(employeeId, month)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No payroll record found for employee #" + employeeId + " in month " + month));
        return renderPayslipPdf(record);
    }

    public byte[] renderPayslipPdf(PayrollRecord record) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            Color primaryGreen = new Color(47, 104, 72);
            Color softTint = new Color(238, 244, 239);
            Color borderGray = new Color(210, 220, 212);
            Color textDark = new Color(36, 56, 44);
            Color mutedGray = new Color(105, 118, 110);

            Font companyFont = new Font(Font.HELVETICA, 16, Font.BOLD, Color.WHITE);
            Font subtitleFont = new Font(Font.HELVETICA, 9, Font.NORMAL, new Color(220, 235, 225));
            Font sectionFont = new Font(Font.HELVETICA, 10, Font.BOLD, primaryGreen);
            Font labelFont = new Font(Font.HELVETICA, 9, Font.BOLD, mutedGray);
            Font valueFont = new Font(Font.HELVETICA, 9, Font.NORMAL, textDark);
            Font boldValueFont = new Font(Font.HELVETICA, 9, Font.BOLD, textDark);
            Font netPayFont = new Font(Font.HELVETICA, 13, Font.BOLD, primaryGreen);

            // Header Banner
            PdfPTable headerTable = new PdfPTable(1);
            headerTable.setWidthPercentage(100);
            PdfPCell banner = new PdfPCell();
            banner.setBackgroundColor(primaryGreen);
            banner.setPadding(16);
            banner.setBorder(Rectangle.NO_BORDER);

            Paragraph pCompany = new Paragraph(companyName, companyFont);
            Paragraph pAddr = new Paragraph(companyAddress, subtitleFont);
            String formattedMonth = formatMonth(record.getPayrollMonth());
            Paragraph pTitle = new Paragraph("SALARY PAYSLIP  |  " + formattedMonth.toUpperCase(),
                    new Font(Font.HELVETICA, 11, Font.BOLD, Color.WHITE));
            pTitle.setSpacingBefore(6);

            banner.addElement(pCompany);
            banner.addElement(pAddr);
            banner.addElement(pTitle);
            headerTable.addCell(banner);
            document.add(headerTable);

            document.add(new Paragraph(" "));

            // Employee & Payment Metadata Grid
            PdfPTable metaTable = new PdfPTable(4);
            metaTable.setWidthPercentage(100);
            metaTable.setWidths(new float[]{22f, 28f, 22f, 28f});

            addMetaRow(metaTable, "Employee ID", "#" + record.getEmployeeId(),
                    "Payroll Month", formattedMonth, labelFont, valueFont, softTint, borderGray);
            addMetaRow(metaTable, "Employee Name", record.getEmployeeName(),
                    "Payslip No.", "PS-" + record.getPayrollMonth().replace("-", "") + "-" + record.getId(),
                    labelFont, valueFont, softTint, borderGray);
            addMetaRow(metaTable, "Department", record.getDepartment(),
                    "Payment Status", record.getStatus().name(), labelFont, valueFont, softTint, borderGray);
            addMetaRow(metaTable, "Designation", record.getDesignation() != null ? record.getDesignation() : "Employee",
                    "Payment Date", record.getPaymentDate() != null ? record.getPaymentDate().toString() : "Pending Disbursement",
                    labelFont, valueFont, softTint, borderGray);

            document.add(metaTable);
            document.add(new Paragraph(" "));

            // Attendance Summary Strip
            Paragraph attHeading = new Paragraph("ATTENDANCE & LEAVE SUMMARY", sectionFont);
            attHeading.setSpacingAfter(4);
            document.add(attHeading);

            PdfPTable attTable = new PdfPTable(5);
            attTable.setWidthPercentage(100);
            String[] attHeaders = {"Working Days", "Present Days", "Paid Leave Days", "Unpaid Leave (LOP)", "Payable Days"};
            String[] attValues = {
                    String.valueOf(record.getTotalWorkingDays()),
                    formatDays(record.getPresentDays()),
                    formatDays(record.getPaidLeaveDays()),
                    formatDays(record.getUnpaidLeaveDays()),
                    formatDays(record.getPayableDays())
            };
            for (String h : attHeaders) {
                PdfPCell c = new PdfPCell(new Phrase(h, labelFont));
                c.setBackgroundColor(softTint);
                c.setBorderColor(borderGray);
                c.setPadding(6);
                c.setHorizontalAlignment(Element.ALIGN_CENTER);
                attTable.addCell(c);
            }
            for (String v : attValues) {
                PdfPCell c = new PdfPCell(new Phrase(v, boldValueFont));
                c.setBorderColor(borderGray);
                c.setPadding(7);
                c.setHorizontalAlignment(Element.ALIGN_CENTER);
                attTable.addCell(c);
            }
            document.add(attTable);
            document.add(new Paragraph(" "));

            // Earnings & Deductions Side-by-Side Table
            Paragraph salHeading = new Paragraph("EARNINGS & DEDUCTIONS BREAKDOWN", sectionFont);
            salHeading.setSpacingAfter(4);
            document.add(salHeading);

            PdfPTable salaryTable = new PdfPTable(4);
            salaryTable.setWidthPercentage(100);
            salaryTable.setWidths(new float[]{32f, 18f, 32f, 18f});

            addTableHeader(salaryTable, "EARNINGS COMPONENT", primaryGreen);
            addTableHeader(salaryTable, "AMOUNT", primaryGreen);
            addTableHeader(salaryTable, "DEDUCTIONS COMPONENT", primaryGreen);
            addTableHeader(salaryTable, "AMOUNT", primaryGreen);

            addSalaryRow(salaryTable, "Basic Salary", fmt(record.getBasicSalary()),
                    "Provident Fund (PF)", fmt(record.getPfDeduction()), valueFont, borderGray);
            addSalaryRow(salaryTable, "House Rent Allowance (HRA)", fmt(record.getHra()),
                    "Professional Tax", fmt(record.getProfessionalTax()), valueFont, borderGray);
            addSalaryRow(salaryTable, "Dearness Allowance (DA)", fmt(record.getDa()),
                    "Other Deductions", fmt(record.getOtherDeductions()), valueFont, borderGray);
            addSalaryRow(salaryTable, "Conveyance Allowance", fmt(record.getConveyanceAllowance()),
                    "Loss of Pay (Informational)", fmt(record.getLopDeduction()), valueFont, borderGray);
            addSalaryRow(salaryTable, "Medical Allowance", fmt(record.getMedicalAllowance()),
                    "", "", valueFont, borderGray);
            addSalaryRow(salaryTable, "Special Allowance", fmt(record.getSpecialAllowance()),
                    "", "", valueFont, borderGray);
            addSalaryRow(salaryTable, "Other Allowances", fmt(record.getOtherAllowances()),
                    "", "", valueFont, borderGray);

            // Totals Row
            addTotalCell(salaryTable, "GROSS SALARY", boldValueFont, softTint, borderGray, Element.ALIGN_LEFT);
            addTotalCell(salaryTable, fmt(record.getGrossSalary()), boldValueFont, softTint, borderGray, Element.ALIGN_RIGHT);
            addTotalCell(salaryTable, "TOTAL DEDUCTIONS", boldValueFont, softTint, borderGray, Element.ALIGN_LEFT);
            addTotalCell(salaryTable, fmt(record.getTotalDeductions()), boldValueFont, softTint, borderGray, Element.ALIGN_RIGHT);

            document.add(salaryTable);
            document.add(new Paragraph(" "));

            // Net Salary Highlight Box
            PdfPTable netBox = new PdfPTable(2);
            netBox.setWidthPercentage(100);
            netBox.setWidths(new float[]{65f, 35f});

            PdfPCell leftNet = new PdfPCell();
            leftNet.setBackgroundColor(softTint);
            leftNet.setBorderColor(primaryGreen);
            leftNet.setPadding(12);
            leftNet.addElement(new Paragraph("NET PAYABLE SALARY (Gross Salary - Total Deductions)", boldValueFont));
            if (record.getPaymentReference() != null) {
                leftNet.addElement(new Paragraph("Payment Reference: " + record.getPaymentReference(), labelFont));
            }

            PdfPCell rightNet = new PdfPCell(new Phrase(fmt(record.getNetSalary()), netPayFont));
            rightNet.setBackgroundColor(softTint);
            rightNet.setBorderColor(primaryGreen);
            rightNet.setPadding(12);
            rightNet.setHorizontalAlignment(Element.ALIGN_RIGHT);
            rightNet.setVerticalAlignment(Element.ALIGN_MIDDLE);

            netBox.addCell(leftNet);
            netBox.addCell(rightNet);
            document.add(netBox);

            Paragraph footer = new Paragraph(
                    "This is a system-generated payslip from PeopleDesk HRMS Payroll Service and does not require a physical signature.",
                    new Font(Font.HELVETICA, 8, Font.ITALIC, mutedGray));
            footer.setSpacingBefore(18);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate PDF payslip: " + ex.getMessage(), ex);
        }
    }

    private void addMetaRow(PdfPTable table, String l1, String v1, String l2, String v2,
                            Font labelFont, Font valueFont, Color bg, Color border) {
        PdfPCell c1 = new PdfPCell(new Phrase(l1, labelFont));
        c1.setBackgroundColor(bg);
        c1.setBorderColor(border);
        c1.setPadding(6);

        PdfPCell c2 = new PdfPCell(new Phrase(v1, valueFont));
        c2.setBorderColor(border);
        c2.setPadding(6);

        PdfPCell c3 = new PdfPCell(new Phrase(l2, labelFont));
        c3.setBackgroundColor(bg);
        c3.setBorderColor(border);
        c3.setPadding(6);

        PdfPCell c4 = new PdfPCell(new Phrase(v2, valueFont));
        c4.setBorderColor(border);
        c4.setPadding(6);

        table.addCell(c1);
        table.addCell(c2);
        table.addCell(c3);
        table.addCell(c4);
    }

    private void addTableHeader(PdfPTable table, String text, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, new Font(Font.HELVETICA, 8, Font.BOLD, Color.WHITE)));
        cell.setBackgroundColor(bg);
        cell.setPadding(7);
        cell.setBorderColor(bg);
        table.addCell(cell);
    }

    private void addSalaryRow(PdfPTable table, String eLabel, String eVal, String dLabel, String dVal,
                              Font font, Color border) {
        PdfPCell c1 = new PdfPCell(new Phrase(eLabel, font));
        c1.setPadding(6);
        c1.setBorderColor(border);

        PdfPCell c2 = new PdfPCell(new Phrase(eVal, font));
        c2.setPadding(6);
        c2.setBorderColor(border);
        c2.setHorizontalAlignment(Element.ALIGN_RIGHT);

        PdfPCell c3 = new PdfPCell(new Phrase(dLabel, font));
        c3.setPadding(6);
        c3.setBorderColor(border);

        PdfPCell c4 = new PdfPCell(new Phrase(dVal, font));
        c4.setPadding(6);
        c4.setBorderColor(border);
        c4.setHorizontalAlignment(Element.ALIGN_RIGHT);

        table.addCell(c1);
        table.addCell(c2);
        table.addCell(c3);
        table.addCell(c4);
    }

    private void addTotalCell(PdfPTable table, String text, Font font, Color bg, Color border, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(border);
        cell.setPadding(7);
        cell.setHorizontalAlignment(align);
        table.addCell(cell);
    }

    private String fmt(BigDecimal amount) {
        BigDecimal safe = amount != null ? amount : BigDecimal.ZERO;
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return currencyPrefix + nf.format(safe);
    }

    private String formatDays(double days) {
        if (days == Math.floor(days)) {
            return String.valueOf((int) days);
        }
        return String.format(Locale.US, "%.1f", days);
    }

    private String formatMonth(String ym) {
        try {
            YearMonth parsed = YearMonth.parse(ym);
            return parsed.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)) + " (" + ym + ")";
        } catch (Exception e) {
            return ym;
        }
    }
}
