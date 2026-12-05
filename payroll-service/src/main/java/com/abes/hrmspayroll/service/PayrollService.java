package com.abes.hrmspayroll.service;

import com.abes.hrmspayroll.client.EmployeeAttendanceClient;
import com.abes.hrmspayroll.config.SecurityConfig;
import com.abes.hrmspayroll.dto.*;
import com.abes.hrmspayroll.entity.PayrollRecord;
import com.abes.hrmspayroll.entity.PayrollStatus;
import com.abes.hrmspayroll.entity.SalaryStructure;
import com.abes.hrmspayroll.exception.BusinessValidationException;
import com.abes.hrmspayroll.exception.DuplicateResourceException;
import com.abes.hrmspayroll.exception.ResourceNotFoundException;
import com.abes.hrmspayroll.mapper.PayrollMapper;
import com.abes.hrmspayroll.repository.PayrollRecordRepository;
import com.abes.hrmspayroll.repository.SalaryStructureRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class PayrollService {

    private static final Logger log = LoggerFactory.getLogger(PayrollService.class);

    private final PayrollRecordRepository payrollRecordRepository;
    private final SalaryStructureRepository salaryStructureRepository;
    private final EmployeeAttendanceClient employeeAttendanceClient;
    private final PayrollMapper payrollMapper;
    private final SecurityConfig securityConfig;

    @Value("${hrms.payroll.require-attendance-records:false}")
    private boolean requireAttendanceRecords;

    @Value("${hrms.payroll.auto-cover-absences-with-paid-quota:true}")
    private boolean autoCoverAbsencesWithPaidQuota;

    @Value("${hrms.payroll.prorate-allowances:true}")
    private boolean prorateAllowances;

    @Value("${hrms.payroll.allow-future-months:false}")
    private boolean allowFutureMonths;

    public PayrollService(PayrollRecordRepository payrollRecordRepository,
                          SalaryStructureRepository salaryStructureRepository,
                          EmployeeAttendanceClient employeeAttendanceClient,
                          PayrollMapper payrollMapper,
                          SecurityConfig securityConfig) {
        this.payrollRecordRepository = payrollRecordRepository;
        this.salaryStructureRepository = salaryStructureRepository;
        this.employeeAttendanceClient = employeeAttendanceClient;
        this.payrollMapper = payrollMapper;
        this.securityConfig = securityConfig;
    }

    @Transactional
    public PayrollRecordResponseDTO generatePayroll(PayrollGenerateRequestDTO request) {
        YearMonth ym = validatePayrollMonth(request.getPayrollMonth());
        String monthStr = ym.toString();
        int empId = request.getEmployeeId();

        // Prevent duplicate non-cancelled payroll for the same employee & month
        if (payrollRecordRepository.existsByEmployeeIdAndPayrollMonthAndStatusNot(
                empId, monthStr, PayrollStatus.CANCELLED)) {
            throw new DuplicateResourceException(
                    "Payroll already exists for employee #" + empId + " for month " + monthStr);
        }

        // If a previous CANCELLED record exists for the same employee & month, remove it before regenerating
        payrollRecordRepository.findByEmployeeIdAndPayrollMonth(empId, monthStr)
                .filter(existing -> existing.getStatus() == PayrollStatus.CANCELLED)
                .ifPresent(payrollRecordRepository::delete);

        // 1. Fetch Employee info from Employee Service
        ExternalEmployeeDTO employee = employeeAttendanceClient.getEmployeeById(empId);
        validateEligibleEmployee(employee);

        // 2. Fetch Salary Structure
        SalaryStructure structure = salaryStructureRepository.findByEmployeeId(empId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Salary structure not found for employee #" + empId + ". Configure salary structure first."));

        // 3. Fetch Attendance Summary from Attendance Service
        ExternalAttendanceSummaryDTO attendance = employeeAttendanceClient.getMonthlyAttendanceSummary(empId, monthStr);
        if (requireAttendanceRecords && attendance.isAttendanceRecordsMissing()) {
            throw new BusinessValidationException(
                    "No attendance records found for employee #" + empId + " in " + monthStr);
        }

        PayrollRecord record = calculatePayrollRecord(
                employee, structure, attendance, monthStr, request.isDraft(), request.getRemarks());

        PayrollRecord saved = payrollRecordRepository.save(record);
        log.info("Generated payroll ID={} for employee #{} month={} status={} netSalary={}",
                saved.getId(), empId, monthStr, saved.getStatus(), saved.getNetSalary());
        return payrollMapper.toResponseDTO(saved);
    }

    @Transactional
    public BulkPayrollResponseDTO generateBulkPayroll(String month) {
        YearMonth ym = validatePayrollMonth(month);
        String monthStr = ym.toString();

        List<ExternalEmployeeDTO> allEmployees = employeeAttendanceClient.getAllEmployees();
        List<PayrollRecordResponseDTO> generated = new ArrayList<>();
        List<Map<String, Object>> skippedOrFailed = new ArrayList<>();
        int skippedCount = 0;
        int failedCount = 0;

        for (ExternalEmployeeDTO emp : allEmployees) {
            if (!isEligibleStatus(emp.getEmploymentStatus())) {
                skippedCount++;
                skippedOrFailed.add(Map.of(
                        "employeeId", emp.getId(),
                        "employeeName", emp.getName(),
                        "reason", "Ineligible employment status: " + emp.getEmploymentStatus()
                ));
                continue;
            }
            if (payrollRecordRepository.existsByEmployeeIdAndPayrollMonthAndStatusNot(
                    emp.getId(), monthStr, PayrollStatus.CANCELLED)) {
                skippedCount++;
                skippedOrFailed.add(Map.of(
                        "employeeId", emp.getId(),
                        "employeeName", emp.getName(),
                        "reason", "Payroll already generated for " + monthStr
                ));
                continue;
            }
            Optional<SalaryStructure> structureOpt = salaryStructureRepository.findByEmployeeId(emp.getId());
            if (structureOpt.isEmpty()) {
                failedCount++;
                skippedOrFailed.add(Map.of(
                        "employeeId", emp.getId(),
                        "employeeName", emp.getName(),
                        "reason", "Missing salary structure configuration"
                ));
                continue;
            }

            try {
                PayrollGenerateRequestDTO req = new PayrollGenerateRequestDTO();
                req.setEmployeeId(emp.getId());
                req.setPayrollMonth(monthStr);
                req.setDraft(false);
                req.setRemarks("Batch monthly payroll run");
                generated.add(generatePayroll(req));
            } catch (Exception ex) {
                failedCount++;
                skippedOrFailed.add(Map.of(
                        "employeeId", emp.getId(),
                        "employeeName", emp.getName(),
                        "reason", ex.getMessage()
                ));
            }
        }

        BulkPayrollResponseDTO response = new BulkPayrollResponseDTO();
        response.setPayrollMonth(monthStr);
        response.setTotalEligibleEmployees(allEmployees.size());
        response.setGeneratedCount(generated.size());
        response.setSkippedExistingCount(skippedCount);
        response.setFailedCount(failedCount);
        response.setGeneratedRecords(generated);
        response.setSkippedOrFailedDetails(skippedOrFailed);
        return response;
    }

    /**
     * Core deterministic BigDecimal salary calculation applying configurable paid-leave and unpaid-leave rules.
     */
    public PayrollRecord calculatePayrollRecord(ExternalEmployeeDTO employee,
                                                SalaryStructure structure,
                                                ExternalAttendanceSummaryDTO attendance,
                                                String payrollMonth,
                                                boolean draft,
                                                String customRemarks) {
        int totalWorkingDays = Math.max(1, attendance.getTotalWorkingDays());
        double presentDays = Math.max(0.0, Math.min(totalWorkingDays, attendance.getPresentDays()));
        int paidLeaveQuota = structure.getPaidLeaveQuotaPerMonth() != null ? structure.getPaidLeaveQuotaPerMonth() : 2;

        double explicitPaidLeaves = Math.max(0.0, attendance.getPaidLeaveDays());
        double explicitUnpaidLeaves = Math.max(0.0, attendance.getUnpaidLeaveDays());
        double unexplainedAbsences = Math.max(0.0,
                totalWorkingDays - presentDays - explicitPaidLeaves - explicitUnpaidLeaves);

        double effectivePaidLeaveDays;
        if (autoCoverAbsencesWithPaidQuota) {
            double eligibleForQuota = explicitPaidLeaves + unexplainedAbsences;
            effectivePaidLeaveDays = Math.min(paidLeaveQuota, eligibleForQuota);
        } else {
            effectivePaidLeaveDays = Math.min(paidLeaveQuota, explicitPaidLeaves);
        }

        double maxAdditionalPaid = Math.max(0.0, totalWorkingDays - presentDays);
        effectivePaidLeaveDays = Math.min(effectivePaidLeaveDays, maxAdditionalPaid);

        double payableDays = Math.min(totalWorkingDays, presentDays + effectivePaidLeaveDays);
        double unpaidLeaveDays = Math.max(0.0, totalWorkingDays - payableDays);

        BigDecimal ratio = BigDecimal.valueOf(payableDays)
                .divide(BigDecimal.valueOf(totalWorkingDays), MathContext.DECIMAL64);

        BigDecimal payableBasic = prorate(structure.getBasicSalary(), ratio);
        BigDecimal payableHra = prorateAllowances ? prorate(structure.getHra(), ratio) : scale(structure.getHra());
        BigDecimal payableDa = prorateAllowances ? prorate(structure.getDa(), ratio) : scale(structure.getDa());
        BigDecimal payableConv = prorateAllowances ? prorate(structure.getConveyanceAllowance(), ratio) : scale(structure.getConveyanceAllowance());
        BigDecimal payableMed = prorateAllowances ? prorate(structure.getMedicalAllowance(), ratio) : scale(structure.getMedicalAllowance());
        BigDecimal payableSpec = prorateAllowances ? prorate(structure.getSpecialAllowance(), ratio) : scale(structure.getSpecialAllowance());
        BigDecimal payableOtherAll = prorateAllowances ? prorate(structure.getOtherAllowances(), ratio) : scale(structure.getOtherAllowances());

        BigDecimal totalAllowances = payableHra.add(payableDa).add(payableConv)
                .add(payableMed).add(payableSpec).add(payableOtherAll)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal earnedGross = payableBasic.add(totalAllowances).setScale(2, RoundingMode.HALF_UP);
        BigDecimal structuredGross = scale(structure.getGrossSalary());
        BigDecimal lopDeduction = structuredGross.subtract(earnedGross).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        // Apply statutory deductions only when payable days > 0 so zero-attendance net pay never goes negative
        BigDecimal pf = payableDays > 0 ? scale(structure.getPfDeduction()) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal pt = payableDays > 0 ? scale(structure.getProfessionalTax()) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal otherDed = payableDays > 0 ? scale(structure.getOtherDeductions()) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalDeductions = pf.add(pt).add(otherDed).setScale(2, RoundingMode.HALF_UP);
        BigDecimal netSalary = earnedGross.subtract(totalDeductions).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        PayrollRecord record = new PayrollRecord();
        record.setEmployeeId(employee.getId());
        record.setEmployeeName(employee.getName());
        record.setDepartment(employee.getDept());
        record.setDesignation(employee.getDesignation() != null ? employee.getDesignation() : structure.getDesignation());
        record.setEmail(employee.getEmail());
        record.setBankAccountNumber(employee.getBankAccountNumber());
        record.setPanNumber(employee.getPanNumber());
        record.setPayrollMonth(payrollMonth);

        record.setTotalWorkingDays(totalWorkingDays);
        record.setPresentDays(presentDays);
        record.setPaidLeaveDays(effectivePaidLeaveDays);
        record.setUnpaidLeaveDays(unpaidLeaveDays);
        record.setPayableDays(payableDays);

        record.setStructuredGrossSalary(structuredGross);
        record.setBasicSalary(payableBasic);
        record.setHra(payableHra);
        record.setDa(payableDa);
        record.setConveyanceAllowance(payableConv);
        record.setMedicalAllowance(payableMed);
        record.setSpecialAllowance(payableSpec);
        record.setOtherAllowances(payableOtherAll);
        record.setTotalAllowances(totalAllowances);
        record.setGrossSalary(earnedGross);

        record.setLopDeduction(lopDeduction);
        record.setPfDeduction(pf);
        record.setProfessionalTax(pt);
        record.setOtherDeductions(otherDed);
        record.setTotalDeductions(totalDeductions);
        record.setNetSalary(netSalary);

        record.setStatus(draft ? PayrollStatus.DRAFT : PayrollStatus.GENERATED);
        record.setGeneratedBy(securityConfig.currentUsername());

        String note = customRemarks != null && !customRemarks.isBlank() ? customRemarks : "";
        if (attendance.isAttendanceRecordsMissing()) {
            note = (note.isEmpty() ? "" : note + " | ")
                    + "Generated with 0 attendance entries (paid leave quota=" + paidLeaveQuota + "d applied)";
        }
        record.setRemarks(note.isEmpty() ? null : note);
        return record;
    }

    @Transactional(readOnly = true)
    public PayrollRecord getEntityById(long payrollId) {
        return payrollRecordRepository.findById(payrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll record not found with ID: " + payrollId));
    }

    @Transactional(readOnly = true)
    public PayrollRecordResponseDTO getPayrollById(long payrollId) {
        PayrollRecord record = getEntityById(payrollId);
        securityConfig.verifyEmployeeAccess(record.getEmployeeId());
        return payrollMapper.toResponseDTO(record);
    }

    @Transactional(readOnly = true)
    public List<PayrollRecordResponseDTO> getPayrollHistoryByEmployeeId(int employeeId) {
        securityConfig.verifyEmployeeAccess(employeeId);
        return payrollRecordRepository.findByEmployeeIdOrderByPayrollMonthDesc(employeeId).stream()
                .map(payrollMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PayrollRecordResponseDTO> getPayrollsByMonth(String month) {
        YearMonth ym = validatePayrollMonth(month);
        return payrollRecordRepository.findByPayrollMonthOrderByEmployeeIdAsc(ym.toString()).stream()
                .map(payrollMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PayrollRecordResponseDTO> getAllPayrolls() {
        return payrollRecordRepository.findAll().stream()
                .map(payrollMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PayrollRecordResponseDTO> getPendingPayrolls() {
        return payrollRecordRepository.findByStatusInOrderByPayrollMonthDescEmployeeIdAsc(
                        Set.of(PayrollStatus.DRAFT, PayrollStatus.GENERATED, PayrollStatus.APPROVED))
                .stream()
                .map(payrollMapper::toResponseDTO)
                .toList();
    }

    @Transactional
    public PayrollRecordResponseDTO approvePayroll(long payrollId) {
        PayrollStatusUpdateRequestDTO dto = new PayrollStatusUpdateRequestDTO();
        dto.setStatus(PayrollStatus.APPROVED);
        return updatePayrollStatus(payrollId, dto);
    }

    @Transactional
    public PayrollRecordResponseDTO markPayrollAsPaid(long payrollId, String paymentReference) {
        PayrollStatusUpdateRequestDTO dto = new PayrollStatusUpdateRequestDTO();
        dto.setStatus(PayrollStatus.PAID);
        dto.setPaymentReference(paymentReference);
        return updatePayrollStatus(payrollId, dto);
    }

    @Transactional
    public PayrollRecordResponseDTO updatePayrollStatus(long payrollId, PayrollStatusUpdateRequestDTO request) {
        PayrollRecord record = getEntityById(payrollId);
        PayrollStatus current = record.getStatus();
        PayrollStatus target = request.getStatus();

        validateStatusTransition(current, target);

        String actor = securityConfig.currentUsername();
        record.setStatus(target);

        if (target == PayrollStatus.APPROVED) {
            record.setApprovedBy(actor);
            record.setApprovedAt(LocalDateTime.now());
        } else if (target == PayrollStatus.PAID) {
            record.setPaymentDate(LocalDate.now());
            record.setPaidBy(actor);
            record.setPaymentReference(request.getPaymentReference() != null && !request.getPaymentReference().isBlank()
                    ? request.getPaymentReference()
                    : "TXN-" + record.getPayrollMonth().replace("-", "") + "-" + record.getId());
        }

        if (request.getRemarks() != null && !request.getRemarks().isBlank()) {
            record.setRemarks(request.getRemarks());
        }

        PayrollRecord saved = payrollRecordRepository.save(record);
        log.info("Updated payroll ID={} status from {} to {} by {}", payrollId, current, target, actor);
        return payrollMapper.toResponseDTO(saved);
    }

    public void validateStatusTransition(PayrollStatus current, PayrollStatus target) {
        if (current == target) {
            throw new BusinessValidationException("Payroll record is already in status: " + current);
        }
        boolean allowed = switch (current) {
            case DRAFT -> target == PayrollStatus.GENERATED || target == PayrollStatus.CANCELLED;
            case GENERATED -> target == PayrollStatus.APPROVED || target == PayrollStatus.CANCELLED;
            case APPROVED -> target == PayrollStatus.PAID || target == PayrollStatus.CANCELLED;
            case PAID -> false;
            case CANCELLED -> false;
        };
        if (!allowed) {
            throw new BusinessValidationException(
                    "Invalid payroll status transition from " + current + " to " + target);
        }
    }

    private YearMonth validatePayrollMonth(String month) {
        if (month == null || month.isBlank()) {
            throw new BusinessValidationException("Payroll month is required in YYYY-MM format");
        }
        try {
            YearMonth ym = YearMonth.parse(month.trim());
            if (!allowFutureMonths && ym.isAfter(YearMonth.now())) {
                throw new BusinessValidationException(
                        "Cannot generate or query payroll for future month: " + ym);
            }
            return ym;
        } catch (DateTimeParseException ex) {
            throw new BusinessValidationException(
                    "Invalid payroll month '" + month + "'. Expected YYYY-MM format (e.g., 2026-11).");
        }
    }

    private void validateEligibleEmployee(ExternalEmployeeDTO employee) {
        if (!isEligibleStatus(employee.getEmploymentStatus())) {
            throw new BusinessValidationException(
                    "Employee #" + employee.getId() + " (" + employee.getName()
                            + ") has status " + employee.getEmploymentStatus() + " and is not eligible for payroll.");
        }
    }

    private boolean isEligibleStatus(String status) {
        if (status == null || status.isBlank()) {
            return true;
        }
        return status.equalsIgnoreCase("ACTIVE")
                || status.equalsIgnoreCase("PROBATION")
                || status.equalsIgnoreCase("ON_LEAVE");
    }

    private BigDecimal prorate(BigDecimal amount, BigDecimal ratio) {
        return scale(amount).multiply(ratio).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal scale(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : value.setScale(2, RoundingMode.HALF_UP);
    }
}
