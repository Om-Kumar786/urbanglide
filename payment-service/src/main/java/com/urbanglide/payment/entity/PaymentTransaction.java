package com.urbanglide.payment.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "payments")
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long rideId;
    private Double amount;
    private String status;

    @Column(length = 1000)
    private String encryptedPaymentSource;

    public PaymentTransaction() {}

    public PaymentTransaction(Long rideId, Double amount, String status, String encryptedPaymentSource) {
        this.rideId = rideId;
        this.amount = amount;
        this.status = status;
        this.encryptedPaymentSource = encryptedPaymentSource;
    }

    public Long getId() { return id; }
    public Long getRideId() { return rideId; }
    public Double getAmount() { return amount; }
    public String getStatus() { return status; }
    public String getEncryptedPaymentSource() { return encryptedPaymentSource; }
}