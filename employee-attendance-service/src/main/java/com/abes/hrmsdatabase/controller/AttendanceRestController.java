package com.abes.hrmsdatabase.controller;

import com.abes.hrmsdatabase.config.SecurityConfig;
import com.abes.hrmsdatabase.dto.*;
import com.abes.hrmsdatabase.service.AttendenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@Tag(name = "Attendance Management", description = "Check-in, check-out, attendance history, and monthly payroll summaries")
public class AttendanceRestController {

    private final AttendenceService attendenceService;
    private final SecurityConfig securityConfig;

    public AttendanceRestController(AttendenceService attendenceService, SecurityConfig securityConfig) {
        this.attendenceService = attendenceService;
        this.securityConfig = securityConfig;
    }

    @PostMapping("/mark")
    @Operation(summary = "Mark attendance for a specific date and status (PRESENT, HALF_DAY, PAID_LEAVE, UNPAID_LEAVE, ABSENT)")
    public ResponseEntity<AttendanceResponseDTO> markAttendance(@Valid @RequestBody AttendanceRequestDTO request) {
        securityConfig.verifyEmployeeAccess(request.getEmployeeId());
        return ResponseEntity.status(HttpStatus.CREATED).body(attendenceService.markAttendance(request));
    }

    @PostMapping("/check-in")
    @Operation(summary = "Record daily employee check-in")
    public ResponseEntity<AttendanceResponseDTO> checkIn(@Valid @RequestBody CheckInRequestDTO request) {
        securityConfig.verifyEmployeeAccess(request.getEmployeeId());
        return ResponseEntity.status(HttpStatus.CREATED).body(attendenceService.checkIn(request));
    }

    @PostMapping("/check-out")
    @Operation(summary = "Record daily employee check-out and compute worked hours")
    public ResponseEntity<AttendanceResponseDTO> checkOut(@Valid @RequestBody CheckOutRequestDTO request) {
        securityConfig.verifyEmployeeAccess(request.getEmployeeId());
        return ResponseEntity.ok(attendenceService.checkOut(request));
    }

    @GetMapping
    @Operation(summary = "Get all attendance records")
    public ResponseEntity<List<AttendanceResponseDTO>> getAllAttendance() {
        return ResponseEntity.ok(attendenceService.getAllAttendanceDTOs());
    }

    @GetMapping("/employee/{empId}")
    @Operation(summary = "Retrieve attendance history by employee ID")
    public ResponseEntity<List<AttendanceResponseDTO>> getAttendanceByEmployee(@PathVariable int empId) {
        securityConfig.verifyEmployeeAccess(empId);
        return ResponseEntity.ok(attendenceService.getAttendanceByEmployeeId(empId));
    }

    @GetMapping("/date/{date}")
    @Operation(summary = "Retrieve all attendance records for a specific date (YYYY-MM-DD)")
    public ResponseEntity<List<AttendanceResponseDTO>> getAttendanceByDate(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(attendenceService.getAttendanceByDate(date));
    }

    @GetMapping("/employee/{empId}/monthly")
    @Operation(summary = "Retrieve monthly attendance records for an employee (month=YYYY-MM)")
    public ResponseEntity<List<AttendanceResponseDTO>> getMonthlyAttendance(
            @PathVariable int empId,
            @RequestParam String month) {
        securityConfig.verifyEmployeeAccess(empId);
        return ResponseEntity.ok(attendenceService.getMonthlyAttendance(empId, month));
    }

    @GetMapping("/employee/{empId}/summary")
    @Operation(summary = "Calculate monthly working days, present days, leaves, and absences for Payroll Service")
    public ResponseEntity<MonthlyAttendanceSummaryDTO> getMonthlyAttendanceSummary(
            @PathVariable int empId,
            @RequestParam String month) {
        securityConfig.verifyEmployeeAccess(empId);
        return ResponseEntity.ok(attendenceService.getMonthlyAttendanceSummary(empId, month));
    }
}
