package com.warranty.contracts.domain;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class RepairCase {
    private UUID id;
    private boolean waitingForParts;
    public boolean isWaitingForParts() { return waitingForParts; }
    public void setWaitingForParts(boolean value) { waitingForParts = value; }
    private UUID claimId;
    private Claim claim;
    private UUID engineerId;
    private Engineer engineer;
    @Size(max = 2000)
    private String diagnosis;
    @Size(max = 2000)
    private String workPerformed;
    private RepairResult result;
    @DecimalMin(value = "0.0", message = "Стоимость не может быть отрицательной")
    private BigDecimal cost = BigDecimal.ZERO;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;

    public RepairCase() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getClaimId() { return claimId; }
    public void setClaimId(UUID claimId) { this.claimId = claimId; }
    public Claim getClaim() { return claim; }
    public void setClaim(Claim claim) {
        this.claim = claim;
        this.claimId = claim == null ? null : claim.getId();
    }
    public UUID getEngineerId() { return engineerId; }
    public void setEngineerId(UUID engineerId) { this.engineerId = engineerId; }
    public Engineer getEngineer() { return engineer; }
    public void setEngineer(Engineer engineer) {
        this.engineer = engineer;
        this.engineerId = engineer == null ? null : engineer.getId();
    }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public String getWorkPerformed() { return workPerformed; }
    public void setWorkPerformed(String workPerformed) { this.workPerformed = workPerformed; }
    public RepairResult getResult() { return result; }
    public void setResult(RepairResult result) { this.result = result; }
    public BigDecimal getCost() { return cost; }
    public void setCost(BigDecimal cost) { this.cost = cost; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getFinishedAt() { return finishedAt; }
    public void setFinishedAt(LocalDateTime finishedAt) { this.finishedAt = finishedAt; }
}
