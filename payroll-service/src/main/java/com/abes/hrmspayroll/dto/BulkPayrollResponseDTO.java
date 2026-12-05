package com.abes.hrmspayroll.dto;

import java.util.List;
import java.util.Map;

public class BulkPayrollResponseDTO {
    private String payrollMonth;
    private int totalEligibleEmployees;
    private int generatedCount;
    private int skippedExistingCount;
    private int failedCount;
    private List<PayrollRecordResponseDTO> generatedRecords;
    private List<Map<String, Object>> skippedOrFailedDetails;

    public String getPayrollMonth() { return payrollMonth; }
    public void setPayrollMonth(String payrollMonth) { this.payrollMonth = payrollMonth; }
    public int getTotalEligibleEmployees() { return totalEligibleEmployees; }
    public void setTotalEligibleEmployees(int totalEligibleEmployees) { this.totalEligibleEmployees = totalEligibleEmployees; }
    public int getGeneratedCount() { return generatedCount; }
    public void setGeneratedCount(int generatedCount) { this.generatedCount = generatedCount; }
    public int getSkippedExistingCount() { return skippedExistingCount; }
    public void setSkippedExistingCount(int skippedExistingCount) { this.skippedExistingCount = skippedExistingCount; }
    public int getFailedCount() { return failedCount; }
    public void setFailedCount(int failedCount) { this.failedCount = failedCount; }
    public List<PayrollRecordResponseDTO> getGeneratedRecords() { return generatedRecords; }
    public void setGeneratedRecords(List<PayrollRecordResponseDTO> generatedRecords) { this.generatedRecords = generatedRecords; }
    public List<Map<String, Object>> getSkippedOrFailedDetails() { return skippedOrFailedDetails; }
    public void setSkippedOrFailedDetails(List<Map<String, Object>> skippedOrFailedDetails) { this.skippedOrFailedDetails = skippedOrFailedDetails; }
}
