package com.abes.hrmspayroll.mapper;

import com.abes.hrmspayroll.dto.PayrollRecordResponseDTO;
import com.abes.hrmspayroll.dto.SalaryStructureRequestDTO;
import com.abes.hrmspayroll.dto.SalaryStructureResponseDTO;
import com.abes.hrmspayroll.entity.PayrollRecord;
import com.abes.hrmspayroll.entity.SalaryStructure;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class PayrollMapper {

    public SalaryStructure toEntity(SalaryStructureRequestDTO dto) {
        SalaryStructure entity = new SalaryStructure();
        entity.setEmployeeId(dto.getEmployeeId());
        applyFields(entity, dto);
        return entity;
    }

    public void updateEntity(SalaryStructure entity, SalaryStructureRequestDTO dto) {
        applyFields(entity, dto);
    }

    private void applyFields(SalaryStructure entity, SalaryStructureRequestDTO dto) {
        entity.setBasicSalary(defaultZero(dto.getBasicSalary()));
        entity.setHra(defaultZero(dto.getHra()));
        entity.setDa(defaultZero(dto.getDa()));
        entity.setConveyanceAllowance(defaultZero(dto.getConveyanceAllowance()));
        entity.setMedicalAllowance(defaultZero(dto.getMedicalAllowance()));
        entity.setSpecialAllowance(defaultZero(dto.getSpecialAllowance()));
        entity.setOtherAllowances(defaultZero(dto.getOtherAllowances()));
        entity.setPfDeduction(defaultZero(dto.getPfDeduction()));
        entity.setProfessionalTax(defaultZero(dto.getProfessionalTax()));
        entity.setOtherDeductions(defaultZero(dto.getOtherDeductions()));
        if (dto.getPaidLeaveQuotaPerMonth() != null) {
            entity.setPaidLeaveQuotaPerMonth(dto.getPaidLeaveQuotaPerMonth());
        }
        if (dto.getEffectiveFrom() != null) {
            entity.setEffectiveFrom(dto.getEffectiveFrom());
        }
        entity.recalculateTotals();
    }

    public SalaryStructureResponseDTO toResponseDTO(SalaryStructure entity) {
        SalaryStructureResponseDTO dto = new SalaryStructureResponseDTO();
        dto.setId(entity.getId());
        dto.setEmployeeId(entity.getEmployeeId());
        dto.setEmployeeName(entity.getEmployeeName());
        dto.setDepartment(entity.getDepartment());
        dto.setDesignation(entity.getDesignation());
        dto.setBasicSalary(entity.getBasicSalary());
        dto.setHra(entity.getHra());
        dto.setDa(entity.getDa());
        dto.setConveyanceAllowance(entity.getConveyanceAllowance());
        dto.setMedicalAllowance(entity.getMedicalAllowance());
        dto.setSpecialAllowance(entity.getSpecialAllowance());
        dto.setOtherAllowances(entity.getOtherAllowances());
        dto.setPfDeduction(entity.getPfDeduction());
        dto.setProfessionalTax(entity.getProfessionalTax());
        dto.setOtherDeductions(entity.getOtherDeductions());
        dto.setGrossSalary(entity.getGrossSalary());
        dto.setTotalDeductions(entity.getTotalDeductions());
        dto.setNetSalary(entity.getNetSalary());
        dto.setPaidLeaveQuotaPerMonth(entity.getPaidLeaveQuotaPerMonth());
        dto.setActive(entity.getActive());
        dto.setEffectiveFrom(entity.getEffectiveFrom());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }

    public PayrollRecordResponseDTO toResponseDTO(PayrollRecord record) {
        PayrollRecordResponseDTO dto = new PayrollRecordResponseDTO();
        dto.setId(record.getId());
        dto.setEmployeeId(record.getEmployeeId());
        dto.setEmployeeName(record.getEmployeeName());
        dto.setDepartment(record.getDepartment());
        dto.setDesignation(record.getDesignation());
        dto.setEmail(record.getEmail());
        dto.setPayrollMonth(record.getPayrollMonth());
        dto.setTotalWorkingDays(record.getTotalWorkingDays());
        dto.setPresentDays(record.getPresentDays());
        dto.setPaidLeaveDays(record.getPaidLeaveDays());
        dto.setUnpaidLeaveDays(record.getUnpaidLeaveDays());
        dto.setPayableDays(record.getPayableDays());
        dto.setStructuredGrossSalary(record.getStructuredGrossSalary());
        dto.setBasicSalary(record.getBasicSalary());
        dto.setHra(record.getHra());
        dto.setDa(record.getDa());
        dto.setConveyanceAllowance(record.getConveyanceAllowance());
        dto.setMedicalAllowance(record.getMedicalAllowance());
        dto.setSpecialAllowance(record.getSpecialAllowance());
        dto.setOtherAllowances(record.getOtherAllowances());
        dto.setTotalAllowances(record.getTotalAllowances());
        dto.setGrossSalary(record.getGrossSalary());
        dto.setLopDeduction(record.getLopDeduction());
        dto.setPfDeduction(record.getPfDeduction());
        dto.setProfessionalTax(record.getProfessionalTax());
        dto.setOtherDeductions(record.getOtherDeductions());
        dto.setTotalDeductions(record.getTotalDeductions());
        dto.setNetSalary(record.getNetSalary());
        dto.setStatus(record.getStatus());
        dto.setPaymentDate(record.getPaymentDate());
        dto.setPaymentReference(record.getPaymentReference());
        dto.setGeneratedBy(record.getGeneratedBy());
        dto.setApprovedBy(record.getApprovedBy());
        dto.setApprovedAt(record.getApprovedAt());
        dto.setPaidBy(record.getPaidBy());
        dto.setRemarks(record.getRemarks());
        dto.setCreatedAt(record.getCreatedAt());
        return dto;
    }

    private BigDecimal defaultZero(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }
}
