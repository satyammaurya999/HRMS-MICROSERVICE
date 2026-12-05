package com.abes.hrmspayroll.service;

import com.abes.hrmspayroll.dto.PayrollRecordResponseDTO;
import com.abes.hrmspayroll.dto.PayrollReportDTOs.*;
import com.abes.hrmspayroll.entity.PayrollRecord;
import com.abes.hrmspayroll.entity.PayrollStatus;
import com.abes.hrmspayroll.exception.ResourceNotFoundException;
import com.abes.hrmspayroll.mapper.PayrollMapper;
import com.abes.hrmspayroll.repository.PayrollRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PayrollReportService {

    private final PayrollRecordRepository payrollRecordRepository;
    private final PayrollMapper payrollMapper;

    public PayrollReportService(PayrollRecordRepository payrollRecordRepository, PayrollMapper payrollMapper) {
        this.payrollRecordRepository = payrollRecordRepository;
        this.payrollMapper = payrollMapper;
    }

    @Transactional(readOnly = true)
    public MonthlyExpenditureReport getMonthlyExpenditureReport(String month) {
        List<PayrollRecord> activeRecords = payrollRecordRepository.findByPayrollMonthOrderByEmployeeIdAsc(month).stream()
                .filter(r -> r.getStatus() != PayrollStatus.CANCELLED)
                .toList();

        BigDecimal totalBasic = sum(activeRecords, PayrollRecord::getBasicSalary);
        BigDecimal totalAllowances = sum(activeRecords, PayrollRecord::getTotalAllowances);
        BigDecimal totalGross = sum(activeRecords, PayrollRecord::getGrossSalary);
        BigDecimal totalLop = sum(activeRecords, PayrollRecord::getLopDeduction);
        BigDecimal totalPf = sum(activeRecords, PayrollRecord::getPfDeduction);
        BigDecimal totalPt = sum(activeRecords, PayrollRecord::getProfessionalTax);
        BigDecimal totalOtherDed = sum(activeRecords, PayrollRecord::getOtherDeductions);
        BigDecimal totalDeductions = sum(activeRecords, PayrollRecord::getTotalDeductions);
        BigDecimal totalNet = sum(activeRecords, PayrollRecord::getNetSalary);

        BigDecimal totalPaid = activeRecords.stream()
                .filter(r -> r.getStatus() == PayrollStatus.PAID)
                .map(PayrollRecord::getNetSalary)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalPending = activeRecords.stream()
                .filter(r -> r.getStatus() != PayrollStatus.PAID)
                .map(PayrollRecord::getNetSalary)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return new MonthlyExpenditureReport(
                month,
                activeRecords.size(),
                totalBasic,
                totalAllowances,
                totalGross,
                totalLop,
                totalPf,
                totalPt,
                totalOtherDed,
                totalDeductions,
                totalNet,
                totalPaid,
                totalPending
        );
    }

    @Transactional(readOnly = true)
    public MonthlyPayrollReport getMonthlyPayrollReport(String month) {
        MonthlyExpenditureReport summary = getMonthlyExpenditureReport(month);
        List<PayrollRecordResponseDTO> records = payrollRecordRepository.findByPayrollMonthOrderByEmployeeIdAsc(month).stream()
                .map(payrollMapper::toResponseDTO)
                .toList();
        return new MonthlyPayrollReport(summary, records);
    }

    @Transactional(readOnly = true)
    public EmployeeSalaryHistoryReport getEmployeeSalaryHistory(int employeeId) {
        List<PayrollRecord> records = payrollRecordRepository.findByEmployeeIdOrderByPayrollMonthDesc(employeeId);
        if (records.isEmpty()) {
            throw new ResourceNotFoundException("No payroll history found for employee ID: " + employeeId);
        }

        List<PayrollRecord> valid = records.stream()
                .filter(r -> r.getStatus() != PayrollStatus.CANCELLED)
                .toList();

        PayrollRecord latest = records.get(0);
        BigDecimal totalGross = sum(valid, PayrollRecord::getGrossSalary);
        BigDecimal totalDed = sum(valid, PayrollRecord::getTotalDeductions);
        BigDecimal totalNet = sum(valid, PayrollRecord::getNetSalary);

        return new EmployeeSalaryHistoryReport(
                employeeId,
                latest.getEmployeeName(),
                latest.getDepartment(),
                latest.getDesignation(),
                valid.size(),
                totalGross,
                totalDed,
                totalNet,
                records.stream().map(payrollMapper::toResponseDTO).toList()
        );
    }

    @Transactional(readOnly = true)
    public DepartmentWisePayrollReport getDepartmentWiseReport(String month) {
        List<PayrollRecord> active = payrollRecordRepository.findByPayrollMonthOrderByEmployeeIdAsc(month).stream()
                .filter(r -> r.getStatus() != PayrollStatus.CANCELLED)
                .toList();

        Map<String, List<PayrollRecord>> grouped = active.stream()
                .collect(Collectors.groupingBy(r -> r.getDepartment() != null ? r.getDepartment() : "Unassigned"));

        List<DepartmentPayrollSummary> summaries = grouped.entrySet().stream()
                .map(entry -> new DepartmentPayrollSummary(
                        entry.getKey(),
                        entry.getValue().size(),
                        sum(entry.getValue(), PayrollRecord::getBasicSalary),
                        sum(entry.getValue(), PayrollRecord::getGrossSalary),
                        sum(entry.getValue(), PayrollRecord::getTotalDeductions),
                        sum(entry.getValue(), PayrollRecord::getNetSalary)
                ))
                .sorted(Comparator.comparing(DepartmentPayrollSummary::department))
                .toList();

        BigDecimal grandTotal = sum(active, PayrollRecord::getNetSalary);
        return new DepartmentWisePayrollReport(month, summaries, grandTotal);
    }

    @Transactional(readOnly = true)
    public PendingPaymentReport getPendingPaymentReport() {
        List<PayrollRecord> pending = payrollRecordRepository.findByStatusInOrderByPayrollMonthDescEmployeeIdAsc(
                Set.of(PayrollStatus.DRAFT, PayrollStatus.GENERATED, PayrollStatus.APPROVED));

        long draftCount = pending.stream().filter(r -> r.getStatus() == PayrollStatus.DRAFT).count();
        long genCount = pending.stream().filter(r -> r.getStatus() == PayrollStatus.GENERATED).count();
        long approvedCount = pending.stream().filter(r -> r.getStatus() == PayrollStatus.APPROVED).count();
        BigDecimal pendingTotal = sum(pending, PayrollRecord::getNetSalary);

        return new PendingPaymentReport(
                pending.size(),
                draftCount,
                genCount,
                approvedCount,
                pendingTotal,
                pending.stream().map(payrollMapper::toResponseDTO).toList()
        );
    }

    private BigDecimal sum(List<PayrollRecord> records, java.util.function.Function<PayrollRecord, BigDecimal> extractor) {
        return records.stream()
                .map(extractor)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
