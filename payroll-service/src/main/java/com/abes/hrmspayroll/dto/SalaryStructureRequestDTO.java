package com.abes.hrmspayroll.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class SalaryStructureRequestDTO {

    @NotNull(message = "Employee ID is required")
    @Positive(message = "Employee ID must be positive")
    private Integer employeeId;

    @NotNull(message = "Basic salary is required")
    @DecimalMin(value = "0.01", message = "Basic salary must be greater than zero")
    private BigDecimal basicSalary;

    @DecimalMin(value = "0.00", message = "HRA cannot be negative")
    private BigDecimal hra = BigDecimal.ZERO;

    @DecimalMin(value = "0.00", message = "DA cannot be negative")
    private BigDecimal da = BigDecimal.ZERO;

    @DecimalMin(value = "0.00", message = "Conveyance allowance cannot be negative")
    private BigDecimal conveyanceAllowance = BigDecimal.ZERO;

    @DecimalMin(value = "0.00", message = "Medical allowance cannot be negative")
    private BigDecimal medicalAllowance = BigDecimal.ZERO;

    @DecimalMin(value = "0.00", message = "Special allowance cannot be negative")
    private BigDecimal specialAllowance = BigDecimal.ZERO;

    @DecimalMin(value = "0.00", message = "Other allowances cannot be negative")
    private BigDecimal otherAllowances = BigDecimal.ZERO;

    @DecimalMin(value = "0.00", message = "PF deduction cannot be negative")
    private BigDecimal pfDeduction = BigDecimal.ZERO;

    @DecimalMin(value = "0.00", message = "Professional tax cannot be negative")
    private BigDecimal professionalTax = BigDecimal.ZERO;

    @DecimalMin(value = "0.00", message = "Other deductions cannot be negative")
    private BigDecimal otherDeductions = BigDecimal.ZERO;

    @Min(value = 0, message = "Paid leave quota cannot be negative")
    @Max(value = 31, message = "Paid leave quota cannot exceed 31 days")
    private Integer paidLeaveQuotaPerMonth = 2;

    private LocalDate effectiveFrom;

    public Integer getEmployeeId() { return employeeId; }
    public void setEmployeeId(Integer employeeId) { this.employeeId = employeeId; }
    public BigDecimal getBasicSalary() { return basicSalary; }
    public void setBasicSalary(BigDecimal basicSalary) { this.basicSalary = basicSalary; }
    public BigDecimal getHra() { return hra; }
    public void setHra(BigDecimal hra) { this.hra = hra; }
    public BigDecimal getDa() { return da; }
    public void setDa(BigDecimal da) { this.da = da; }
    public BigDecimal getConveyanceAllowance() { return conveyanceAllowance; }
    public void setConveyanceAllowance(BigDecimal conveyanceAllowance) { this.conveyanceAllowance = conveyanceAllowance; }
    public BigDecimal getMedicalAllowance() { return medicalAllowance; }
    public void setMedicalAllowance(BigDecimal medicalAllowance) { this.medicalAllowance = medicalAllowance; }
    public BigDecimal getSpecialAllowance() { return specialAllowance; }
    public void setSpecialAllowance(BigDecimal specialAllowance) { this.specialAllowance = specialAllowance; }
    public BigDecimal getOtherAllowances() { return otherAllowances; }
    public void setOtherAllowances(BigDecimal otherAllowances) { this.otherAllowances = otherAllowances; }
    public BigDecimal getPfDeduction() { return pfDeduction; }
    public void setPfDeduction(BigDecimal pfDeduction) { this.pfDeduction = pfDeduction; }
    public BigDecimal getProfessionalTax() { return professionalTax; }
    public void setProfessionalTax(BigDecimal professionalTax) { this.professionalTax = professionalTax; }
    public BigDecimal getOtherDeductions() { return otherDeductions; }
    public void setOtherDeductions(BigDecimal otherDeductions) { this.otherDeductions = otherDeductions; }
    public Integer getPaidLeaveQuotaPerMonth() { return paidLeaveQuotaPerMonth; }
    public void setPaidLeaveQuotaPerMonth(Integer paidLeaveQuotaPerMonth) { this.paidLeaveQuotaPerMonth = paidLeaveQuotaPerMonth; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
}
