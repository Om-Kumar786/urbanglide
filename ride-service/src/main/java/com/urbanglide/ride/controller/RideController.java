package com.urbanglide.ride.controller;

import com.urbanglide.ride.client.DriverClient;
import com.urbanglide.ride.client.PaymentClient;
import com.urbanglide.ride.client.PenaltySidecarClient;
import com.urbanglide.ride.entity.CustomerCredit;
import com.urbanglide.ride.entity.DriverBenefit;
import com.urbanglide.ride.entity.PenaltyRecord;
import com.urbanglide.ride.entity.Ride;
import com.urbanglide.ride.repository.CustomerCreditRepository;
import com.urbanglide.ride.repository.DriverBenefitRepository;
import com.urbanglide.ride.repository.PenaltyRecordRepository;
import com.urbanglide.ride.repository.RideRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/rides")
public class RideController {

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private CustomerCreditRepository customerCreditRepository;

    @Autowired
    private DriverBenefitRepository driverBenefitRepository;

    @Autowired
    private PenaltyRecordRepository penaltyRecordRepository;

    @Autowired
    private DriverClient driverClient;

    @Autowired
    private PaymentClient paymentClient;

    @Autowired
    private PenaltySidecarClient penaltySidecarClient;

    @GetMapping
    public List<Ride> getAllRides() {
        return rideRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Ride> getRideById(@PathVariable Long id) {
        return rideRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/book")
    @Transactional
    public ResponseEntity<?> bookRide(
            @RequestHeader(value = "X-Auth-User", defaultValue = "passenger") String user,
            @RequestBody Map<String, Object> req) {

        double originalFare = Double.parseDouble(req.getOrDefault("fare", 150.0).toString());
        if (originalFare < 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "Fare must be non-negative"));
        }

        List<Map<String, Object>> available = driverClient.getAvailableDrivers();
        if (available.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "No drivers currently available"));
        }

        Long assignedDriverId = Long.valueOf(available.get(0).get("id").toString());
        driverClient.updateStatus(assignedDriverId, "BUSY");

        Optional<CustomerCredit> unusedCredit =
                customerCreditRepository.findFirstByPassengerUsernameAndUsedFalseOrderByIdAsc(user);

        double discountApplied = 0.0;
        if (unusedCredit.isPresent()) {
            discountApplied = Math.min(originalFare, unusedCredit.get().getDiscountAmount());
        }
        double finalFare = Math.round(Math.max(0.0, originalFare - discountApplied) * 100.0) / 100.0;

        Ride ride = new Ride(user, assignedDriverId, originalFare, discountApplied, finalFare, "ACCEPTED");
        Ride savedRide = rideRepository.save(ride);

        if (unusedCredit.isPresent()) {
            CustomerCredit credit = unusedCredit.get();
            credit.setUsed(true);
            credit.setRideIdUsed(savedRide.getId());
            customerCreditRepository.save(credit);
        }

        return ResponseEntity.ok(savedRide);
    }

    @PostMapping("/{id}/complete")
    @Transactional
    public ResponseEntity<?> completeRide(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        return rideRepository.findById(id).map(ride -> {
            if (!"ACCEPTED".equals(ride.getStatus())) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "Only ACCEPTED rides can be completed",
                        "currentStatus", ride.getStatus()
                ));
            }

            ride.setStatus("COMPLETED");
            rideRepository.save(ride);

            driverClient.updateStatus(ride.getDriverId(), "AVAILABLE");

            String paymentSource = req.getOrDefault("paymentSource", "VISA-4242-SECRET").toString();
            Map<String, Object> paymentResult = paymentClient.processPayment(Map.of(
                    "rideId", ride.getId(),
                    "amount", ride.getFare(),
                    "paymentSource", paymentSource
            ));

            return ResponseEntity.ok(Map.of(
                    "message", "Trip completed and settled securely",
                    "ride", ride,
                    "payment", paymentResult
            ));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/cancel")
    @Transactional
    public ResponseEntity<?> cancelRide(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        Optional<Ride> rideOpt = rideRepository.findById(id);
        if (rideOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Ride ride = rideOpt.get();
        if (!"ACCEPTED".equals(ride.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Only ACCEPTED rides can be cancelled",
                    "currentStatus", ride.getStatus()
            ));
        }

        String faultBy = String.valueOf(req.getOrDefault("faultBy", "")).trim().toUpperCase();
        String defaultReason = "DRIVER".equals(faultBy) ? "DRIVER_CANCELLED" : "CUSTOMER_LATE_CANCEL";
        String reason = String.valueOf(req.getOrDefault("reason", defaultReason)).trim().toUpperCase();

        Map<String, Object> evaluation;
        try {
            evaluation = penaltySidecarClient.evaluatePenalty(Map.of(
                    "rideId", ride.getId(),
                    "passengerUsername", ride.getPassengerUsername(),
                    "driverId", ride.getDriverId(),
                    "fare", ride.getOriginalFare() != null ? ride.getOriginalFare() : ride.getFare(),
                    "faultBy", faultBy,
                    "reason", reason
            ));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }

        ride.setStatus("CANCELLED");
        rideRepository.save(ride);
        driverClient.updateStatus(ride.getDriverId(), "AVAILABLE");

        double driverPenalty = toDouble(evaluation.get("driverPenalty"));
        double customerPenalty = toDouble(evaluation.get("customerPenalty"));
        double customerDiscount = toDouble(evaluation.get("customerDiscount"));
        double driverBonus = toDouble(evaluation.get("driverBonus"));
        String evaluatedBy = String.valueOf(evaluation.getOrDefault("evaluatedBy", "PENALTY-SIDECAR"));
        String note = String.valueOf(evaluation.getOrDefault("note", ""));

        PenaltyRecord record = penaltyRecordRepository.save(new PenaltyRecord(
                ride.getId(),
                ride.getPassengerUsername(),
                ride.getDriverId(),
                faultBy,
                reason,
                driverPenalty,
                customerPenalty,
                customerDiscount,
                driverBonus,
                evaluatedBy,
                note
        ));

        if (customerDiscount > 0) {
            customerCreditRepository.save(new CustomerCredit(
                    ride.getPassengerUsername(),
                    customerDiscount,
                    ride.getId(),
                    reason
            ));
        }
        if (driverBonus > 0) {
            driverBenefitRepository.save(new DriverBenefit(
                    ride.getDriverId(),
                    driverBonus,
                    reason,
                    ride.getId()
            ));
        }

        return ResponseEntity.ok(Map.of(
                "message", "Ride cancelled and penalty/reward evaluated",
                "ride", ride,
                "penaltyRecord", record,
                "evaluation", evaluation
        ));
    }

    @GetMapping("/credits")
    public List<CustomerCredit> getCustomerCredits(
            @RequestHeader(value = "X-Auth-User", defaultValue = "passenger") String user) {
        return customerCreditRepository.findByPassengerUsernameOrderByIdDesc(user);
    }

    @GetMapping("/penalties")
    public List<PenaltyRecord> getAllPenalties() {
        return penaltyRecordRepository.findAll();
    }

    @GetMapping("/drivers/{driverId}/benefits")
    public List<DriverBenefit> getDriverBenefits(@PathVariable Long driverId) {
        return driverBenefitRepository.findByDriverIdOrderByIdDesc(driverId);
    }

    private double toDouble(Object value) {
        return value == null ? 0.0 : Double.parseDouble(value.toString());
    }
}