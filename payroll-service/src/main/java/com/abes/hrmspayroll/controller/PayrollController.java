package com.abes.hrmspayroll.controller;

import com.abes.hrmspayroll.dto.*;
import com.abes.hrmspayroll.service.PayrollService;
import com.abes.hrmspayroll.service.PayslipPdfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll")
@Tag(name = "Payroll Processing & Payslips", description = "Monthly payroll generation, approval workflow, payment tracking, and PDF payslip downloads")
public class PayrollController {

    private final PayrollService payrollService;
    private final PayslipPdfService payslipPdfService;

    public PayrollController(PayrollService payrollService, PayslipPdfService payslipPdfService) {
        this.payrollService = payrollService;
        this.payslipPdfService = payslipPdfService;
    }

    @PostMapping("/generate")
    @Operation(summary = "Generate monthly payroll for a single employee")
    public ResponseEntity<PayrollRecordResponseDTO> generatePayroll(
            @Valid @RequestBody PayrollGenerateRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(payrollService.generatePayroll(request));
    }

    @PostMapping("/generate-bulk")
    @Operation(summary = "Generate monthly payroll for all eligible active employees")
    public ResponseEntity<BulkPayrollResponseDTO> generateBulkPayroll(@RequestParam String month) {
        return ResponseEntity.status(HttpStatus.CREATED).body(payrollService.generateBulkPayroll(month));
    }

    @GetMapping("/{payrollId}")
    @Operation(summary = "Get payroll record by payroll ID")
    public ResponseEntity<PayrollRecordResponseDTO> getPayrollById(@PathVariable long payrollId) {
        return ResponseEntity.ok(payrollService.getPayrollById(payrollId));
    }

    @GetMapping("/employee/{employeeId}")
    @Operation(summary = "Get payroll history for an employee")
    public ResponseEntity<List<PayrollRecordResponseDTO>> getPayrollHistoryByEmployee(@PathVariable int employeeId) {
        return ResponseEntity.ok(payrollService.getPayrollHistoryByEmployeeId(employeeId));
    }

    @GetMapping("/month/{month}")
    @Operation(summary = "Get all payroll records for a particular month (YYYY-MM)")
    public ResponseEntity<List<PayrollRecordResponseDTO>> getPayrollsByMonth(@PathVariable String month) {
        return ResponseEntity.ok(payrollService.getPayrollsByMonth(month));
    }

    @GetMapping
    @Operation(summary = "Get all payroll records")
    public ResponseEntity<List<PayrollRecordResponseDTO>> getAllPayrolls() {
        return ResponseEntity.ok(payrollService.getAllPayrolls());
    }

    @GetMapping("/pending")
    @Operation(summary = "Retrieve pending payroll records (DRAFT, GENERATED, APPROVED)")
    public ResponseEntity<List<PayrollRecordResponseDTO>> getPendingPayrolls() {
        return ResponseEntity.ok(payrollService.getPendingPayrolls());
    }

    @PatchMapping("/{payrollId}/status")
    @Operation(summary = "Update payroll status with workflow validation")
    public ResponseEntity<PayrollRecordResponseDTO> updateStatus(
            @PathVariable long payrollId,
            @Valid @RequestBody PayrollStatusUpdateRequestDTO request) {
        return ResponseEntity.ok(payrollService.updatePayrollStatus(payrollId, request));
    }

    @PutMapping("/{payrollId}/approve")
    @Operation(summary = "Approve a generated payroll record (GENERATED -> APPROVED)")
    public ResponseEntity<PayrollRecordResponseDTO> approvePayroll(@PathVariable long payrollId) {
        return ResponseEntity.ok(payrollService.approvePayroll(payrollId));
    }

    @PutMapping("/{payrollId}/pay")
    @Operation(summary = "Mark an approved payroll record as PAID (APPROVED -> PAID)")
    public ResponseEntity<PayrollRecordResponseDTO> markPayrollAsPaid(
            @PathVariable long payrollId,
            @RequestParam(required = false) String paymentReference) {
        return ResponseEntity.ok(payrollService.markPayrollAsPaid(payrollId, paymentReference));
    }

    @GetMapping(value = "/{payrollId}/payslip", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Download professional PDF payslip by payroll ID")
    public ResponseEntity<byte[]> downloadPayslipById(@PathVariable long payrollId) {
        PayrollRecordResponseDTO meta = payrollService.getPayrollById(payrollId);
        byte[] pdfBytes = payslipPdfService.generatePayslipById(payrollId);
        String filename = "Payslip_EMP" + meta.getEmployeeId() + "_" + meta.getPayrollMonth() + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"").body(pdfBytes);
    }

    @GetMapping(value = "/employee/{employeeId}/month/{month}/payslip", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Download professional PDF payslip by employee ID and month (YYYY-MM)")
    public ResponseEntity<byte[]> downloadPayslipByEmployeeAndMonth(
            @PathVariable int employeeId,
            @PathVariable String month) {
        byte[] pdfBytes = payslipPdfService.generatePayslipByEmployeeAndMonth(employeeId, month);
        String filename = "Payslip_EMP" + employeeId + "_" + month + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(pdfBytes);
    }
}
