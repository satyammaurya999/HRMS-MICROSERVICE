package com.abes.hrmspayroll.controller;

import com.abes.hrmspayroll.dto.SalaryStructureRequestDTO;
import com.abes.hrmspayroll.dto.SalaryStructureResponseDTO;
import com.abes.hrmspayroll.service.SalaryStructureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payroll/salary-structures")
@Tag(name = "Salary Structure Management", description = "Configure employee CTC, allowances, deductions, and paid leave quotas")
public class SalaryStructureController {

    private final SalaryStructureService salaryStructureService;

    public SalaryStructureController(SalaryStructureService salaryStructureService) {
        this.salaryStructureService = salaryStructureService;
    }

    @PostMapping
    @Operation(summary = "Create salary structure for an employee")
    public ResponseEntity<SalaryStructureResponseDTO> createSalaryStructure(
            @Valid @RequestBody SalaryStructureRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(salaryStructureService.createSalaryStructure(request));
    }

    @PutMapping("/employee/{employeeId}")
    @Operation(summary = "Update salary structure for an employee")
    public ResponseEntity<SalaryStructureResponseDTO> updateSalaryStructure(
            @PathVariable int employeeId,
            @Valid @RequestBody SalaryStructureRequestDTO request) {
        return ResponseEntity.ok(salaryStructureService.updateSalaryStructureByEmployeeId(employeeId, request));
    }

    @GetMapping("/employee/{employeeId}")
    @Operation(summary = "Get salary structure by employee ID")
    public ResponseEntity<SalaryStructureResponseDTO> getByEmployeeId(@PathVariable int employeeId) {
        return ResponseEntity.ok(salaryStructureService.getByEmployeeId(employeeId));
    }

    @GetMapping
    @Operation(summary = "Get all configured salary structures")
    public ResponseEntity<List<SalaryStructureResponseDTO>> getAllSalaryStructures() {
        return ResponseEntity.ok(salaryStructureService.getAllSalaryStructures());
    }

    @DeleteMapping("/employee/{employeeId}")
    @Operation(summary = "Delete salary structure where permitted (no APPROVED/PAID payrolls)")
    public ResponseEntity<Map<String, String>> deleteByEmployeeId(@PathVariable int employeeId) {
        salaryStructureService.deleteByEmployeeId(employeeId);
        return ResponseEntity.ok(Map.of(
                "message", "Salary structure removed for employee #" + employeeId,
                "employeeId", String.valueOf(employeeId)
        ));
    }
}
