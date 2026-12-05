package com.abes.hrmspayroll.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ExternalEmployeeDTO {
    private Integer id;
    private String name;
    private String dept;
    private String progStack;
    private String designation;
    private String email;
    private LocalDate joiningDate;
    private String employmentStatus;
    private BigDecimal baseMonthlySalary;
    private String bankAccountNumber;
    private String panNumber;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDept() { return dept; }
    public void setDept(String dept) { this.dept = dept; }
    public String getProgStack() { return progStack; }
    public void setProgStack(String progStack) { this.progStack = progStack; }
    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public LocalDate getJoiningDate() { return joiningDate; }
    public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }
    public String getEmploymentStatus() { return employmentStatus; }
    public void setEmploymentStatus(String employmentStatus) { this.employmentStatus = employmentStatus; }
    public BigDecimal getBaseMonthlySalary() { return baseMonthlySalary; }
    public void setBaseMonthlySalary(BigDecimal baseMonthlySalary) { this.baseMonthlySalary = baseMonthlySalary; }
    public String getBankAccountNumber() { return bankAccountNumber; }
    public void setBankAccountNumber(String bankAccountNumber) { this.bankAccountNumber = bankAccountNumber; }
    public String getPanNumber() { return panNumber; }
    public void setPanNumber(String panNumber) { this.panNumber = panNumber; }
}
