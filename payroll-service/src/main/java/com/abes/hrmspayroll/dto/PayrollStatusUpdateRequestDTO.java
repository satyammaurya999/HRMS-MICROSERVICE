package com.abes.hrmspayroll.dto;

import com.abes.hrmspayroll.entity.PayrollStatus;
import jakarta.validation.constraints.NotNull;

public class PayrollStatusUpdateRequestDTO {

    @NotNull(message = "Target payroll status is required")
    private PayrollStatus status;

    private String paymentReference;

    private String remarks;

    public PayrollStatus getStatus() { return status; }
    public void setStatus(PayrollStatus status) { this.status = status; }
    public String getPaymentReference() { return paymentReference; }
    public void setPaymentReference(String paymentReference) { this.paymentReference = paymentReference; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
