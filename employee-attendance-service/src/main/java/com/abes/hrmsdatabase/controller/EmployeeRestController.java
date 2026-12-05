package com.abes.hrmsdatabase.controller;

import com.abes.hrmsdatabase.config.SecurityConfig;
import com.abes.hrmsdatabase.dto.EmployeeRequestDTO;
import com.abes.hrmsdatabase.dto.EmployeeResponseDTO;
import com.abes.hrmsdatabase.model.EmploymentStatus;
import com.abes.hrmsdatabase.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/employees")
@Tag(name = "Employee Management", description = "CRUD and directory endpoints for HRMS employees")
public class EmployeeRestController {

    private final EmployeeService employeeService;
    private final SecurityConfig securityConfig;

    public EmployeeRestController(EmployeeService employeeService, SecurityConfig securityConfig) {
        this.employeeService = employeeService;
        this.securityConfig = securityConfig;
    }

    @PostMapping
    @Operation(summary = "Register a new employee")
    public ResponseEntity<EmployeeResponseDTO> registerEmployee(@Valid @RequestBody EmployeeRequestDTO request) {
        EmployeeResponseDTO created = employeeService.createEmployee(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{empid}")
    @Operation(summary = "Get employee details by employee ID")
    public ResponseEntity<EmployeeResponseDTO> getEmployeeById(@PathVariable int empid) {
        securityConfig.verifyEmployeeAccess(empid);
        return ResponseEntity.ok(employeeService.getEmployeeById(empid));
    }

    @GetMapping
    @Operation(summary = "Get all employees")
    public ResponseEntity<List<EmployeeResponseDTO>> getAllEmployees() {
        return ResponseEntity.ok(employeeService.getAllEmployeeDTOs());
    }

    @GetMapping("/status/{status}")
    @Operation(summary = "Filter employees by employment status")
    public ResponseEntity<List<EmployeeResponseDTO>> getEmployeesByStatus(@PathVariable EmploymentStatus status) {
        return ResponseEntity.ok(employeeService.getEmployeesByStatus(status));
    }

    @GetMapping("/department/{department}")
    @Operation(summary = "Filter employees by department")
    public ResponseEntity<List<EmployeeResponseDTO>> getEmployeesByDepartment(@PathVariable String department) {
        return ResponseEntity.ok(employeeService.getEmployeesByDepartment(department));
    }

    @PutMapping("/{empid}")
    @Operation(summary = "Update employee information")
    public ResponseEntity<EmployeeResponseDTO> updateEmployee(
            @PathVariable int empid,
            @Valid @RequestBody EmployeeRequestDTO request) {
        return ResponseEntity.ok(employeeService.updateEmployee(empid, request));
    }

    @DeleteMapping("/{empid}")
    @Operation(summary = "Delete employee by ID (ADMIN only)")
    public ResponseEntity<Map<String, String>> deleteEmployee(@PathVariable int empid) {
        employeeService.deleteEmployee(empid);
        return ResponseEntity.ok(Map.of(
                "message", "Employee #" + empid + " deleted successfully",
                "employeeId", String.valueOf(empid)
        ));
    }
}
