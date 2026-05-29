package com.wy.agent.core.safety;

public class SafetyDecision {
    private final RiskLevel riskLevel;
    private final boolean allowed;
    private final boolean confirmationRequired;
    private final String reason;

    public SafetyDecision(RiskLevel riskLevel, boolean allowed,
                          boolean confirmationRequired, String reason) {
        this.riskLevel = riskLevel;
        this.allowed = allowed;
        this.confirmationRequired = confirmationRequired;
        this.reason = reason;
    }

    public RiskLevel getRiskLevel() { return riskLevel; }
    public boolean isAllowed() { return allowed; }
    public boolean isConfirmationRequired() { return confirmationRequired; }
    public String getReason() { return reason; }
}
