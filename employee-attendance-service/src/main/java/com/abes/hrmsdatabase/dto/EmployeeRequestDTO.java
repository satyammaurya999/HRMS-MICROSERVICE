package com.abes.hrmsdatabase.dto;

import com.abes.hrmsdatabase.model.EmploymentStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class EmployeeRequestDTO {

    @Positive(message = "Employee ID must be a positive integer")
    private Integer id;

    @NotBlank(message = "Employee name is required")
    @Size(min = 2, max = 120, message = "Employee name must be between 2 and 120 characters")
    private String name;

    @NotBlank(message = "Department is required")
    @Size(max = 100, message = "Department must not exceed 100 characters")
    private String dept;

    @Size(max = 200, message = "Skills/tech stack must not exceed 200 characters")
    private String progStack;

    @Size(max = 100, message = "Designation must not exceed 100 characters")
    private String designation;

    @Email(message = "Please provide a valid email address")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    private String email;

    private LocalDate joiningDate;

    private EmploymentStatus employmentStatus;

    @DecimalMin(value = "0.00", message = "Base monthly salary cannot be negative")
    private BigDecimal baseMonthlySalary;

    @Size(max = 40, message = "Bank account number must not exceed 40 characters")
    private String bankAccountNumber;

    @Size(max = 20, message = "PAN number must not exceed 20 characters")
    private String panNumber;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDept() {
        return dept;
    }

    public void setDept(String dept) {
        this.dept = dept;
    }

    public String getProgStack() {
        return progStack;
    }

    public void setProgStack(String progStack) {
        this.progStack = progStack;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalDate getJoiningDate() {
        return joiningDate;
    }

    public void setJoiningDate(LocalDate joiningDate) {
        this.joiningDate = joiningDate;
    }

    public EmploymentStatus getEmploymentStatus() {
        return employmentStatus;
    }

    public void setEmploymentStatus(EmploymentStatus employmentStatus) {
        this.employmentStatus = employmentStatus;
    }

    public BigDecimal getBaseMonthlySalary() {
        return baseMonthlySalary;
    }

    public void setBaseMonthlySalary(BigDecimal baseMonthlySalary) {
        this.baseMonthlySalary = baseMonthlySalary;
    }

    public String getBankAccountNumber() {
        return bankAccountNumber;
    }

    public void setBankAccountNumber(String bankAccountNumber) {
        this.bankAccountNumber = bankAccountNumber;
    }

    public String getPanNumber() {
        return panNumber;
    }

    public void setPanNumber(String panNumber) {
        this.panNumber = panNumber;
    }
}
