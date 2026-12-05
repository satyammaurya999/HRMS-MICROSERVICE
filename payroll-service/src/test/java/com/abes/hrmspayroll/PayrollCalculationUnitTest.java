package com.abes.hrmspayroll;

import com.abes.hrmspayroll.client.EmployeeAttendanceClient;
import com.abes.hrmspayroll.config.SecurityConfig;
import com.abes.hrmspayroll.dto.ExternalAttendanceSummaryDTO;
import com.abes.hrmspayroll.dto.ExternalEmployeeDTO;
import com.abes.hrmspayroll.entity.PayrollRecord;
import com.abes.hrmspayroll.entity.PayrollStatus;
import com.abes.hrmspayroll.entity.SalaryStructure;
import com.abes.hrmspayroll.exception.BusinessValidationException;
import com.abes.hrmspayroll.mapper.PayrollMapper;
import com.abes.hrmspayroll.repository.PayrollRecordRepository;
import com.abes.hrmspayroll.repository.SalaryStructureRepository;
import com.abes.hrmspayroll.service.PayrollService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class PayrollCalculationUnitTest {

    private PayrollService payrollService;

    @BeforeEach
    void setUp() {
        payrollService = new PayrollService(
                mock(PayrollRecordRepository.class),
                mock(SalaryStructureRepository.class),
                mock(EmployeeAttendanceClient.class),
                new PayrollMapper(),
                new SecurityConfig()
        );
        ReflectionTestUtils.setField(payrollService, "autoCoverAbsencesWithPaidQuota", true);
        ReflectionTestUtils.setField(payrollService, "prorateAllowances", true);
    }

    @Test
    void shouldApplyPaidLeaveQuotaBeforeDeductingLossOfPay() {
        ExternalEmployeeDTO emp = new ExternalEmployeeDTO();
        emp.setId(101);
        emp.setName("Priya Verma");
        emp.setDept("Engineering");
        emp.setDesignation("Software Engineer");
        emp.setEmploymentStatus("ACTIVE");

        SalaryStructure structure = new SalaryStructure();
        structure.setEmployeeId(101);
        structure.setBasicSalary(new BigDecimal("50000.00"));
        structure.setHra(new BigDecimal("20000.00"));
        structure.setDa(new BigDecimal("5000.00"));
        structure.setConveyanceAllowance(new BigDecimal("2000.00"));
        structure.setMedicalAllowance(new BigDecimal("1500.00"));
        structure.setSpecialAllowance(new BigDecimal("1500.00"));
        structure.setOtherAllowances(BigDecimal.ZERO);
        structure.setPfDeduction(new BigDecimal("6000.00"));
        structure.setProfessionalTax(new BigDecimal("200.00"));
        structure.setOtherDeductions(BigDecimal.ZERO);
        structure.setPaidLeaveQuotaPerMonth(2);
        structure.recalculateTotals();

        // Total Gross = 80,000.00, Deductions = 6,200.00, Full Net = 73,800.00
        assertEquals(new BigDecimal("80000.00"), structure.getGrossSalary());
        assertEquals(new BigDecimal("73800.00"), structure.getNetSalary());

        // 20 working days, 17 present, 3 absences -> 2 covered by paid leave quota, only 1 LOP day -> 19/20 payable
        ExternalAttendanceSummaryDTO att = new ExternalAttendanceSummaryDTO();
        att.setEmployeeId(101);
        att.setTotalWorkingDays(20);
        att.setPresentDays(17.0);
        att.setPaidLeaveDays(0);
        att.setUnpaidLeaveDays(0);

        PayrollRecord record = payrollService.calculatePayrollRecord(
                emp, structure, att, "2026-11", false, "Monthly payroll");

        assertEquals(2.0, record.getPaidLeaveDays());
        assertEquals(1.0, record.getUnpaidLeaveDays());
        assertEquals(19.0, record.getPayableDays());
        assertEquals(new BigDecimal("76000.00"), record.getGrossSalary());
        assertEquals(new BigDecimal("4000.00"), record.getLopDeduction());
        assertEquals(new BigDecimal("69800.00"), record.getNetSalary());
        assertEquals(PayrollStatus.GENERATED, record.getStatus());
    }

    @Test
    void shouldRejectInvalidPayrollStatusTransitions() {
        assertDoesNotThrow(() -> payrollService.validateStatusTransition(PayrollStatus.GENERATED, PayrollStatus.APPROVED));
        assertDoesNotThrow(() -> payrollService.validateStatusTransition(PayrollStatus.APPROVED, PayrollStatus.PAID));
        assertThrows(BusinessValidationException.class,
                () -> payrollService.validateStatusTransition(PayrollStatus.GENERATED, PayrollStatus.PAID));
        assertThrows(BusinessValidationException.class,
                () -> payrollService.validateStatusTransition(PayrollStatus.PAID, PayrollStatus.CANCELLED));
    }
}
