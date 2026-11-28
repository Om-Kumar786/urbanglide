package com.urbanglide.ride.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "driver_benefits")
public class DriverBenefit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long driverId;
    private Double bonusAmount;
    private String reason;
    private Long rideId;
    private Instant createdAt;

    public DriverBenefit() {}

    public DriverBenefit(Long driverId, Double bonusAmount, String reason, Long rideId) {
        this.driverId = driverId;
        this.bonusAmount = bonusAmount;
        this.reason = reason;
        this.rideId = rideId;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getDriverId() { return driverId; }
    public Double getBonusAmount() { return bonusAmount; }
    public String getReason() { return reason; }
    public Long getRideId() { return rideId; }
    public Instant getCreatedAt() { return createdAt; }
}
