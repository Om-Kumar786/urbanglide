package com.urbanglide.ride.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "penalty_records")
public class PenaltyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long rideId;
    private String passengerUsername;
    private Long driverId;
    private String faultBy;
    private String reason;
    private Double driverPenalty;
    private Double customerPenalty;
    private Double customerDiscountGranted;
    private Double driverBonusGranted;
    private String evaluatedBy;
    private String note;
    private Instant createdAt;

    public PenaltyRecord() {}

    public PenaltyRecord(
            Long rideId,
            String passengerUsername,
            Long driverId,
            String faultBy,
            String reason,
            Double driverPenalty,
            Double customerPenalty,
            Double customerDiscountGranted,
            Double driverBonusGranted,
            String evaluatedBy,
            String note) {
        this.rideId = rideId;
        this.passengerUsername = passengerUsername;
        this.driverId = driverId;
        this.faultBy = faultBy;
        this.reason = reason;
        this.driverPenalty = driverPenalty;
        this.customerPenalty = customerPenalty;
        this.customerDiscountGranted = customerDiscountGranted;
        this.driverBonusGranted = driverBonusGranted;
        this.evaluatedBy = evaluatedBy;
        this.note = note;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getRideId() { return rideId; }
    public String getPassengerUsername() { return passengerUsername; }
    public Long getDriverId() { return driverId; }
    public String getFaultBy() { return faultBy; }
    public String getReason() { return reason; }
    public Double getDriverPenalty() { return driverPenalty; }
    public Double getCustomerPenalty() { return customerPenalty; }
    public Double getCustomerDiscountGranted() { return customerDiscountGranted; }
    public Double getDriverBonusGranted() { return driverBonusGranted; }
    public String getEvaluatedBy() { return evaluatedBy; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}
