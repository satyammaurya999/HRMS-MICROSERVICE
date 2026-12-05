package com.abes.hrmspayroll.service;

import com.abes.hrmspayroll.client.EmployeeAttendanceClient;
import com.abes.hrmspayroll.dto.ExternalEmployeeDTO;
import com.abes.hrmspayroll.dto.SalaryStructureRequestDTO;
import com.abes.hrmspayroll.dto.SalaryStructureResponseDTO;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
public class SalaryStructureService {

    private static final Logger log = LoggerFactory.getLogger(SalaryStructureService.class);

    private final SalaryStructureRepository salaryStructureRepository;
    private final PayrollRecordRepository payrollRecordRepository;
    private final EmployeeAttendanceClient employeeAttendanceClient;
    private final PayrollMapper payrollMapper;

    public SalaryStructureService(SalaryStructureRepository salaryStructureRepository,
                                  PayrollRecordRepository payrollRecordRepository,
                                  EmployeeAttendanceClient employeeAttendanceClient,
                                  PayrollMapper payrollMapper) {
        this.salaryStructureRepository = salaryStructureRepository;
        this.payrollRecordRepository = payrollRecordRepository;
        this.employeeAttendanceClient = employeeAttendanceClient;
        this.payrollMapper = payrollMapper;
    }

    @Transactional
    public SalaryStructureResponseDTO createSalaryStructure(SalaryStructureRequestDTO request) {
        if (salaryStructureRepository.existsByEmployeeId(request.getEmployeeId())) {
            throw new DuplicateResourceException(
                    "Salary structure already exists for employee ID: " + request.getEmployeeId());
        }

        ExternalEmployeeDTO employee = employeeAttendanceClient.getEmployeeById(request.getEmployeeId());
        SalaryStructure structure = payrollMapper.toEntity(request);
        structure.setEmployeeName(employee.getName());
        structure.setDepartment(employee.getDept());
        structure.setDesignation(employee.getDesignation() != null ? employee.getDesignation() : "Employee");

        if (structure.getNetSalary().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException("Total deductions cannot exceed gross salary");
        }

        SalaryStructure saved = salaryStructureRepository.save(structure);
        log.info("Created salary structure for employee #{} (Gross={}, Net={})",
                saved.getEmployeeId(), saved.getGrossSalary(), saved.getNetSalary());
        return payrollMapper.toResponseDTO(saved);
    }

    @Transactional
    public SalaryStructureResponseDTO updateSalaryStructureByEmployeeId(int employeeId, SalaryStructureRequestDTO request) {
        SalaryStructure existing = salaryStructureRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Salary structure not found for employee ID: " + employeeId));

        ExternalEmployeeDTO employee = employeeAttendanceClient.getEmployeeById(employeeId);
        existing.setEmployeeName(employee.getName());
        existing.setDepartment(employee.getDept());
        existing.setDesignation(employee.getDesignation() != null ? employee.getDesignation() : existing.getDesignation());

        payrollMapper.updateEntity(existing, request);
        if (existing.getNetSalary().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException("Total deductions cannot exceed gross salary");
        }

        SalaryStructure saved = salaryStructureRepository.save(existing);
        log.info("Updated salary structure for employee #{} (Gross={}, Net={})",
                employeeId, saved.getGrossSalary(), saved.getNetSalary());
        return payrollMapper.toResponseDTO(saved);
    }

    @Transactional(readOnly = true)
    public SalaryStructureResponseDTO getByEmployeeId(int employeeId) {
        SalaryStructure structure = salaryStructureRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Salary structure not found for employee ID: " + employeeId));
        return payrollMapper.toResponseDTO(structure);
    }

    @Transactional(readOnly = true)
    public List<SalaryStructureResponseDTO> getAllSalaryStructures() {
        return salaryStructureRepository.findAll().stream()
                .map(payrollMapper::toResponseDTO)
                .toList();
    }

    @Transactional
    public void deleteByEmployeeId(int employeeId) {
        SalaryStructure existing = salaryStructureRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Salary structure not found for employee ID: " + employeeId));

        boolean hasProtectedPayrolls = payrollRecordRepository.existsByEmployeeIdAndStatusIn(
                employeeId, Set.of(PayrollStatus.APPROVED, PayrollStatus.PAID));
        if (hasProtectedPayrolls) {
            throw new BusinessValidationException(
                    "Cannot delete salary structure for employee #" + employeeId
                            + " because APPROVED or PAID payroll records already exist.");
        }

        salaryStructureRepository.delete(existing);
        log.info("Deleted salary structure for employee #{}", employeeId);
    }
}
