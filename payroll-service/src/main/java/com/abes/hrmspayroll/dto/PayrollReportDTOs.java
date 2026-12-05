package com.abes.hrmspayroll.dto;

import java.math.BigDecimal;
import java.util.List;

public class PayrollReportDTOs {

    public record MonthlyExpenditureReport(
            String payrollMonth,
            int employeeCount,
            BigDecimal totalBasicSalary,
            BigDecimal totalAllowances,
            BigDecimal totalGrossSalary,
            BigDecimal totalLopDeductions,
            BigDecimal totalPfDeductions,
            BigDecimal totalProfessionalTax,
            BigDecimal totalOtherDeductions,
            BigDecimal totalDeductions,
            BigDecimal totalNetExpenditure,
            BigDecimal totalPaidAmount,
            BigDecimal totalPendingAmount
    ) {}

    public record MonthlyPayrollReport(
            MonthlyExpenditureReport summary,
            List<PayrollRecordResponseDTO> records
    ) {}

    public record EmployeeSalaryHistoryReport(
            Integer employeeId,
            String employeeName,
            String department,
            String designation,
            int totalPayCycles,
            BigDecimal totalGrossEarned,
            BigDecimal totalDeductions,
            BigDecimal totalNetPaidOrPayable,
            List<PayrollRecordResponseDTO> history
    ) {}

    public record DepartmentPayrollSummary(
            String department,
            int employeeCount,
            BigDecimal totalBasicSalary,
            BigDecimal totalGrossSalary,
            BigDecimal totalDeductions,
            BigDecimal totalNetSalary
    ) {}

    public record DepartmentWisePayrollReport(
            String payrollMonth,
            List<DepartmentPayrollSummary> departments,
            BigDecimal grandTotalNetSalary
    ) {}

    public record PendingPaymentReport(
            int totalPendingCount,
            long draftCount,
            long generatedCount,
            long approvedAwaitingPayoutCount,
            BigDecimal totalPendingNetAmount,
            List<PayrollRecordResponseDTO> pendingRecords
    ) {}
}
