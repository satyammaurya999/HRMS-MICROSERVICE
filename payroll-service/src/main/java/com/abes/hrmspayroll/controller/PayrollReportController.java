package com.abes.hrmspayroll.controller;

import com.abes.hrmspayroll.dto.PayrollReportDTOs.*;
import com.abes.hrmspayroll.service.PayrollReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payroll/reports")
@Tag(name = "Payroll Reports & Analytics", description = "Monthly payroll expenditure, department-wise breakdowns, employee history, and pending payment reports")
public class PayrollReportController {

    private final PayrollReportService payrollReportService;

    public PayrollReportController(PayrollReportService payrollReportService) {
        this.payrollReportService = payrollReportService;
    }

    @GetMapping("/monthly")
    @Operation(summary = "Get complete monthly payroll report (summary + records)")
    public ResponseEntity<MonthlyPayrollReport> getMonthlyPayrollReport(@RequestParam String month) {
        return ResponseEntity.ok(payrollReportService.getMonthlyPayrollReport(month));
    }

    @GetMapping("/expenditure")
    @Operation(summary = "Get total monthly salary expenditure and deductions summary")
    public ResponseEntity<MonthlyExpenditureReport> getMonthlyExpenditure(@RequestParam String month) {
        return ResponseEntity.ok(payrollReportService.getMonthlyExpenditureReport(month));
    }

    @GetMapping("/employee/{employeeId}/history")
    @Operation(summary = "Get employee cumulative salary history report")
    public ResponseEntity<EmployeeSalaryHistoryReport> getEmployeeSalaryHistory(@PathVariable int employeeId) {
        return ResponseEntity.ok(payrollReportService.getEmployeeSalaryHistory(employeeId));
    }

    @GetMapping("/department")
    @Operation(summary = "Get department-wise payroll expenditure report for a month")
    public ResponseEntity<DepartmentWisePayrollReport> getDepartmentWiseReport(@RequestParam String month) {
        return ResponseEntity.ok(payrollReportService.getDepartmentWiseReport(month));
    }

    @GetMapping("/pending")
    @Operation(summary = "Get pending payroll disbursements report")
    public ResponseEntity<PendingPaymentReport> getPendingPaymentReport() {
        return ResponseEntity.ok(payrollReportService.getPendingPaymentReport());
    }
}
