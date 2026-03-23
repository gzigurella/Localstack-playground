package com.hr.analytics.employee.infrastructure.rest.dto;

import jakarta.validation.constraints.NotBlank;

public class TerminateEmployeeRequest {

    @NotBlank(message = "Reason is required")
    private String reason;

    private boolean eligibleForRehire = false;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public boolean isEligibleForRehire() {
        return eligibleForRehire;
    }

    public void setEligibleForRehire(boolean eligibleForRehire) {
        this.eligibleForRehire = eligibleForRehire;
    }
}
