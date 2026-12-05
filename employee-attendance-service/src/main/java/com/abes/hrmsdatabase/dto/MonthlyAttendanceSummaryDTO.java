package com.abes.hrmsdatabase.dto;

public class MonthlyAttendanceSummaryDTO {

    private Integer employeeId;
    private String employeeName;
    private String department;
    private String payrollMonth;
    private int totalWorkingDays;
    private double presentDays;
    private int fullPresentDays;
    private int halfDays;
    private int paidLeaveDays;
    private int unpaidLeaveDays;
    private int explicitAbsentDays;
    private int unrecordedWorkingDays;
    private double totalAbsentDays;
    private double totalWorkHours;
    private int recordedEntriesCount;
    private boolean attendanceRecordsMissing;

    public Integer getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Integer employeeId) {
        this.employeeId = employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getPayrollMonth() {
        return payrollMonth;
    }

    public void setPayrollMonth(String payrollMonth) {
        this.payrollMonth = payrollMonth;
    }

    public int getTotalWorkingDays() {
        return totalWorkingDays;
    }

    public void setTotalWorkingDays(int totalWorkingDays) {
        this.totalWorkingDays = totalWorkingDays;
    }

    public double getPresentDays() {
        return presentDays;
    }

    public void setPresentDays(double presentDays) {
        this.presentDays = presentDays;
    }

    public int getFullPresentDays() {
        return fullPresentDays;
    }

    public void setFullPresentDays(int fullPresentDays) {
        this.fullPresentDays = fullPresentDays;
    }

    public int getHalfDays() {
        return halfDays;
    }

    public void setHalfDays(int halfDays) {
        this.halfDays = halfDays;
    }

    public int getPaidLeaveDays() {
        return paidLeaveDays;
    }

    public void setPaidLeaveDays(int paidLeaveDays) {
        this.paidLeaveDays = paidLeaveDays;
    }

    public int getUnpaidLeaveDays() {
        return unpaidLeaveDays;
    }

    public void setUnpaidLeaveDays(int unpaidLeaveDays) {
        this.unpaidLeaveDays = unpaidLeaveDays;
    }

    public int getExplicitAbsentDays() {
        return explicitAbsentDays;
    }

    public void setExplicitAbsentDays(int explicitAbsentDays) {
        this.explicitAbsentDays = explicitAbsentDays;
    }

    public int getUnrecordedWorkingDays() {
        return unrecordedWorkingDays;
    }

    public void setUnrecordedWorkingDays(int unrecordedWorkingDays) {
        this.unrecordedWorkingDays = unrecordedWorkingDays;
    }

    public double getTotalAbsentDays() {
        return totalAbsentDays;
    }

    public void setTotalAbsentDays(double totalAbsentDays) {
        this.totalAbsentDays = totalAbsentDays;
    }

    public double getTotalWorkHours() {
        return totalWorkHours;
    }

    public void setTotalWorkHours(double totalWorkHours) {
        this.totalWorkHours = totalWorkHours;
    }

    public int getRecordedEntriesCount() {
        return recordedEntriesCount;
    }

    public void setRecordedEntriesCount(int recordedEntriesCount) {
        this.recordedEntriesCount = recordedEntriesCount;
    }

    public boolean isAttendanceRecordsMissing() {
        return attendanceRecordsMissing;
    }

    public void setAttendanceRecordsMissing(boolean attendanceRecordsMissing) {
        this.attendanceRecordsMissing = attendanceRecordsMissing;
    }
}
