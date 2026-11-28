package com.urbanglide.ride.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "rides")
public class Ride {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String passengerUsername;
    private Long driverId;
    private Double fare;
    private Double originalFare;
    private Double discountApplied;
    private String status;

    public Ride() {}

    public Ride(String passengerUsername, Long driverId, Double fare, String status) {
        this.passengerUsername = passengerUsername;
        this.driverId = driverId;
        this.fare = fare;
        this.originalFare = fare;
        this.discountApplied = 0.0;
        this.status = status;
    }

    public Ride(String passengerUsername, Long driverId, Double originalFare, Double discountApplied, Double finalFare, String status) {
        this.passengerUsername = passengerUsername;
        this.driverId = driverId;
        this.originalFare = originalFare;
        this.discountApplied = discountApplied;
        this.fare = finalFare;
        this.status = status;
    }

    public Long getId() { return id; }
    public String getPassengerUsername() { return passengerUsername; }
    public Long getDriverId() { return driverId; }
    public void setDriverId(Long driverId) { this.driverId = driverId; }
    public Double getFare() { return fare; }
    public void setFare(Double fare) { this.fare = fare; }
    public Double getOriginalFare() { return originalFare; }
    public void setOriginalFare(Double originalFare) { this.originalFare = originalFare; }
    public Double getDiscountApplied() { return discountApplied; }
    public void setDiscountApplied(Double discountApplied) { this.discountApplied = discountApplied; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}