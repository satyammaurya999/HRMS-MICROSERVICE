package com.abes.hrmsdatabase.service;

import com.abes.hrmsdatabase.dto.*;
import com.abes.hrmsdatabase.exception.BusinessValidationException;
import com.abes.hrmsdatabase.exception.DuplicateResourceException;
import com.abes.hrmsdatabase.exception.ResourceNotFoundException;
import com.abes.hrmsdatabase.mapper.AttendanceMapper;
import com.abes.hrmsdatabase.model.Attendance;
import com.abes.hrmsdatabase.model.AttendanceStatus;
import com.abes.hrmsdatabase.model.Employee;
import com.abes.hrmsdatabase.repository.AttendenceRepository;
import com.abes.hrmsdatabase.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
public class AttendenceService {

    private static final Logger log = LoggerFactory.getLogger(AttendenceService.class);

    private final AttendenceRepository attendenceRepository;
    private final EmployeeRepository employeeRepository;
    private final AttendanceMapper attendanceMapper;

    @Value("${hrms.attendance.working-days-per-week:5}")
    private int workingDaysPerWeek;

    public AttendenceService(AttendenceRepository attendenceRepository,
                             EmployeeRepository employeeRepository,
                             AttendanceMapper attendanceMapper) {
        this.attendenceRepository = attendenceRepository;
        this.employeeRepository = employeeRepository;
        this.attendanceMapper = attendanceMapper;
    }

    // Legacy compatibility endpoint /v1/user/Attendence
    @Transactional(readOnly = true)
    public List<Attendance> getAllAttendance() {
        return attendenceRepository.findAll();
    }

    // Legacy compatibility endpoint /v1/user/Attendence/mark
    @Transactional
    public String markAttendence(Attendance attendence) {
        if (attendence.getEmployee() == null || attendence.getEmployee().getId() == null) {
            return "Employee ID is required";
        }
        Integer empId = attendence.getEmployee().getId();
        Employee employee = employeeRepository.findById(empId).orElse(null);
        if (employee == null) {
            return "Employee does not exist";
        }
        LocalDate targetDate = attendence.getAttendancedate() != null ? attendence.getAttendancedate() : LocalDate.now();
        if (attendenceRepository.existsByEmployee_IdAndAttendancedate(empId, targetDate)) {
            return "Attendance already marked for " + targetDate;
        }
        attendence.setEmployee(employee);
        attendence.setAttendenceDate(targetDate);
        if (attendence.getInTime() == null && (attendence.getStatus() == null || attendence.getStatus() == AttendanceStatus.PRESENT)) {
            attendence.setInTime(LocalDateTime.now());
        }
        if (attendence.getStatus() == null) {
            attendence.setStatus(AttendanceStatus.PRESENT);
        }
        attendenceRepository.save(attendence);
        return "Attendance marked successfully";
    }

    @Transactional
    public AttendanceResponseDTO markAttendance(AttendanceRequestDTO request) {
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + request.getEmployeeId()));

        LocalDate targetDate = request.getAttendanceDate() != null ? request.getAttendanceDate() : LocalDate.now();
        AttendanceStatus status = request.getStatus() != null ? request.getStatus() : AttendanceStatus.PRESENT;
        Attendance existing = attendenceRepository.findByEmployee_IdAndAttendancedate(employee.getId(), targetDate)
                .orElse(null);
        if (existing != null) {
            boolean statusCanUpdateOpenRecord = status == AttendanceStatus.PAID_LEAVE
                    || status == AttendanceStatus.UNPAID_LEAVE
                    || status == AttendanceStatus.HALF_DAY
                    || status == AttendanceStatus.ABSENT;
            if (statusCanUpdateOpenRecord && request.getOutTime() == null && existing.getOutTime() == null) {
                existing.setStatus(status);
                existing.setComment(request.getComment());
                if (status == AttendanceStatus.PAID_LEAVE
                        || status == AttendanceStatus.UNPAID_LEAVE
                        || status == AttendanceStatus.ABSENT) {
                    existing.setInTime(null);
                    existing.setOutTime(null);
                }
                Attendance updated = attendenceRepository.save(existing);
                log.info("Updated attendance [{}] for employee #{} on {}", status, employee.getId(), targetDate);
                return attendanceMapper.toResponseDTO(updated);
            }
            throw new DuplicateResourceException(
                    "Attendance already recorded for employee #" + employee.getId() + " on " + targetDate);
        }

        if (request.getInTime() != null && request.getOutTime() != null
                && request.getOutTime().isBefore(request.getInTime())) {
            throw new BusinessValidationException("Check-out time cannot be earlier than check-in time");
        }

        Attendance attendance = new Attendance();
        attendance.setEmployee(employee);
        attendance.setAttendancedate(targetDate);
        attendance.setStatus(status);

        if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.HALF_DAY) {
            attendance.setInTime(resolveDateTime(targetDate, request.getInTime()));
            attendance.setOutTime(request.getOutTime());
        } else {
            attendance.setInTime(request.getInTime());
            attendance.setOutTime(request.getOutTime());
        }
        attendance.setComment(request.getComment());

        Attendance saved = attendenceRepository.save(attendance);
        log.info("Marked attendance [{}] for employee #{} on {}", status, employee.getId(), targetDate);
        return attendanceMapper.toResponseDTO(saved);
    }

    @Transactional
    public AttendanceResponseDTO checkIn(CheckInRequestDTO request) {
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + request.getEmployeeId()));

        LocalDate targetDate = request.getDate() != null ? request.getDate() : LocalDate.now();
        if (attendenceRepository.existsByEmployee_IdAndAttendancedate(employee.getId(), targetDate)) {
            throw new DuplicateResourceException(
                    "Check-in already recorded for employee #" + employee.getId() + " on " + targetDate);
        }

        Attendance attendance = new Attendance();
        attendance.setEmployee(employee);
        attendance.setAttendancedate(targetDate);
        attendance.setInTime(resolveDateTime(targetDate, request.getCheckInTime()));
        attendance.setStatus(AttendanceStatus.PRESENT);
        attendance.setComment(request.getComment() != null ? request.getComment() : "Checked in");

        Attendance saved = attendenceRepository.save(attendance);
        log.info("Employee #{} checked in at {}", employee.getId(), saved.getInTime());
        return attendanceMapper.toResponseDTO(saved);
    }

    @Transactional
    public AttendanceResponseDTO checkOut(CheckOutRequestDTO request) {
        if (!employeeRepository.existsById(request.getEmployeeId())) {
            throw new ResourceNotFoundException("Employee not found with ID: " + request.getEmployeeId());
        }
        LocalDate targetDate = request.getDate() != null ? request.getDate() : LocalDate.now();
        Attendance attendance = attendenceRepository.findByEmployee_IdAndAttendancedate(request.getEmployeeId(), targetDate)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No check-in record found for employee #" + request.getEmployeeId() + " on " + targetDate));

        LocalDateTime outTime = resolveDateTime(targetDate, request.getCheckOutTime());
        if (attendance.getInTime() != null && outTime.isBefore(attendance.getInTime())) {
            throw new BusinessValidationException("Check-out time cannot be earlier than check-in time");
        }

        attendance.setOutTime(outTime);
        if (request.getComment() != null && !request.getComment().isBlank()) {
            attendance.setComment(request.getComment());
        }
        Attendance saved = attendenceRepository.save(attendance);
        log.info("Employee #{} checked out at {} (hours={})", request.getEmployeeId(), outTime, saved.getWorkHours());
        return attendanceMapper.toResponseDTO(saved);
    }

    private LocalDateTime resolveDateTime(LocalDate targetDate, LocalDateTime provided) {
        return provided != null ? provided : LocalDateTime.of(targetDate, LocalTime.now());
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponseDTO> getAllAttendanceDTOs() {
        return attendenceRepository.findAll().stream()
                .map(attendanceMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponseDTO> getAttendanceByEmployeeId(int empId) {
        if (!employeeRepository.existsById(empId)) {
            throw new ResourceNotFoundException("Employee not found with ID: " + empId);
        }
        return attendenceRepository.findByEmployee_IdOrderByAttendancedateDesc(empId).stream()
                .map(attendanceMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponseDTO> getAttendanceByDate(LocalDate date) {
        return attendenceRepository.findByAttendancedateOrderByEmployee_IdAsc(date).stream()
                .map(attendanceMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponseDTO> getMonthlyAttendance(int empId, String month) {
        if (!employeeRepository.existsById(empId)) {
            throw new ResourceNotFoundException("Employee not found with ID: " + empId);
        }
        YearMonth ym = parseYearMonth(month);
        return attendenceRepository
                .findByEmployee_IdAndAttendancedateBetweenOrderByAttendancedateAsc(empId, ym.atDay(1), ym.atEndOfMonth())
                .stream()
                .map(attendanceMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public MonthlyAttendanceSummaryDTO getMonthlyAttendanceSummary(int empId, String month) {
        Employee employee = employeeRepository.findById(empId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + empId));

        YearMonth ym = parseYearMonth(month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        int totalWorkingDays = countWorkingDays(ym, employee.getJoiningDate());
        List<Attendance> records = attendenceRepository
                .findByEmployee_IdAndAttendancedateBetweenOrderByAttendancedateAsc(empId, start, end);

        int fullPresent = 0;
        int halfDays = 0;
        int paidLeaves = 0;
        int unpaidLeaves = 0;
        int explicitAbsent = 0;
        int holidays = 0;
        double totalHours = 0.0;

        for (Attendance rec : records) {
            AttendanceStatus status = rec.getStatus() != null ? rec.getStatus() : AttendanceStatus.PRESENT;
            switch (status) {
                case PRESENT -> fullPresent++;
                case HALF_DAY -> halfDays++;
                case PAID_LEAVE -> paidLeaves++;
                case UNPAID_LEAVE -> unpaidLeaves++;
                case ABSENT -> explicitAbsent++;
                case HOLIDAY -> holidays++;
            }
            if (rec.getWorkHours() != null) {
                totalHours += rec.getWorkHours();
            }
        }

        int effectiveWorkingDays = Math.max(1, totalWorkingDays - holidays);
        double presentDays = fullPresent + (halfDays * 0.5);
        int accountedWorkingDays = fullPresent + halfDays + paidLeaves + unpaidLeaves + explicitAbsent;
        int unrecordedWorkingDays = Math.max(0, effectiveWorkingDays - accountedWorkingDays);
        double totalAbsentDays = explicitAbsent + unpaidLeaves + unrecordedWorkingDays;

        MonthlyAttendanceSummaryDTO summary = new MonthlyAttendanceSummaryDTO();
        summary.setEmployeeId(employee.getId());
        summary.setEmployeeName(employee.getName());
        summary.setDepartment(employee.getDept());
        summary.setPayrollMonth(ym.toString());
        summary.setTotalWorkingDays(effectiveWorkingDays);
        summary.setPresentDays(presentDays);
        summary.setFullPresentDays(fullPresent);
        summary.setHalfDays(halfDays);
        summary.setPaidLeaveDays(paidLeaves);
        summary.setUnpaidLeaveDays(unpaidLeaves);
        summary.setExplicitAbsentDays(explicitAbsent);
        summary.setUnrecordedWorkingDays(unrecordedWorkingDays);
        summary.setTotalAbsentDays(totalAbsentDays);
        summary.setTotalWorkHours(Math.round(totalHours * 100.0) / 100.0);
        summary.setRecordedEntriesCount(records.size());
        summary.setAttendanceRecordsMissing(records.isEmpty());
        return summary;
    }

    private YearMonth parseYearMonth(String month) {
        try {
            return YearMonth.parse(month);
        } catch (DateTimeParseException ex) {
            throw new BusinessValidationException("Invalid month format '" + month + "'. Expected YYYY-MM (e.g., 2026-11).");
        }
    }

    private int countWorkingDays(YearMonth ym, LocalDate joiningDate) {
        LocalDate effectiveStart = ym.atDay(1);
        if (joiningDate != null && joiningDate.isAfter(effectiveStart) && !joiningDate.isAfter(ym.atEndOfMonth())) {
            effectiveStart = joiningDate;
        }
        int workingDays = 0;
        for (LocalDate d = effectiveStart; !d.isAfter(ym.atEndOfMonth()); d = d.plusDays(1)) {
            DayOfWeek dow = d.getDayOfWeek();
            if (workingDaysPerWeek == 6) {
                if (dow != DayOfWeek.SUNDAY) {
                    workingDays++;
                }
            } else {
                if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) {
                    workingDays++;
                }
            }
        }
        return Math.max(1, workingDays);
    }
}
