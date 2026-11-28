package com.urbanglide.ride.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "customer_credits")
public class CustomerCredit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String passengerUsername;
    private Double discountAmount;
    private boolean used;
    private Long rideIdEarned;
    private Long rideIdUsed;
    private String reason;
    private Instant createdAt;

    public CustomerCredit() {}

    public CustomerCredit(String passengerUsername, Double discountAmount, Long rideIdEarned, String reason) {
        this.passengerUsername = passengerUsername;
        this.discountAmount = discountAmount;
        this.used = false;
        this.rideIdEarned = rideIdEarned;
        this.reason = reason;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getPassengerUsername() { return passengerUsername; }
    public Double getDiscountAmount() { return discountAmount; }
    public boolean isUsed() { return used; }
    public void setUsed(boolean used) { this.used = used; }
    public Long getRideIdEarned() { return rideIdEarned; }
    public Long getRideIdUsed() { return rideIdUsed; }
    public void setRideIdUsed(Long rideIdUsed) { this.rideIdUsed = rideIdUsed; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}
