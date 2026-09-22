package com.urbanglide.ride.controller;

import com.urbanglide.ride.client.DriverClient;
import com.urbanglide.ride.client.PaymentClient;
import com.urbanglide.ride.entity.Ride;
import com.urbanglide.ride.repository.RideRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/rides")
public class RideController {

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private DriverClient driverClient;

    @Autowired
    private PaymentClient paymentClient;

    @PostMapping("/book")
    public ResponseEntity<?> bookRide(
            @RequestHeader(value = "X-Auth-User", defaultValue = "passenger") String user,
            @RequestBody Map<String, Object> req) {

        Double fare = Double.valueOf(req.getOrDefault("fare", 150.0).toString());

        List<Map<String, Object>> available = driverClient.getAvailableDrivers();
        if (available.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "No drivers currently available"));
        }

        Long assignedDriverId = Long.valueOf(available.get(0).get("id").toString());
        driverClient.updateStatus(assignedDriverId, "BUSY");

        Ride ride = new Ride(user, assignedDriverId, fare, "ACCEPTED");
        return ResponseEntity.ok(rideRepository.save(ride));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<?> completeRide(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        return rideRepository.findById(id).map(ride -> {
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
}