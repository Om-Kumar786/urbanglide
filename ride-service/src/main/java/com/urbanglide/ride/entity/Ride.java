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
    private String status;

    public Ride() {}

    public Ride(String passengerUsername, Long driverId, Double fare, String status) {
        this.passengerUsername = passengerUsername;
        this.driverId = driverId;
        this.fare = fare;
        this.status = status;
    }

    public Long getId() { return id; }
    public String getPassengerUsername() { return passengerUsername; }
    public Long getDriverId() { return driverId; }
    public void setDriverId(Long driverId) { this.driverId = driverId; }
    public Double getFare() { return fare; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}