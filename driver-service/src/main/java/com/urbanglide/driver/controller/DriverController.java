package com.urbanglide.driver.controller;

import com.urbanglide.driver.entity.Driver;
import com.urbanglide.driver.repository.DriverRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/drivers")
public class DriverController {

    @Autowired
    private DriverRepository driverRepository;

    @PostConstruct
    public void init() {
        if (driverRepository.count() == 0) {
            driverRepository.save(new Driver("Johnathan Doe", "AVAILABLE", 16.5062, 80.6480));
            driverRepository.save(new Driver("Alice Walker", "AVAILABLE", 16.5100, 80.6500));
        }
    }

    // CREATE
    @PostMapping
    public ResponseEntity<?> createDriver(@RequestBody Driver request) {
        if (request.getName() == null || request.getName().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Driver name is required"));
        }

        String status = (request.getStatus() == null || request.getStatus().isBlank())
                ? "AVAILABLE"
                : request.getStatus().trim().toUpperCase();

        Driver driver = new Driver(
                request.getName().trim(),
                status,
                request.getLatitude(),
                request.getLongitude()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(driverRepository.save(driver));
    }

    // READ ALL
    @GetMapping
    public List<Driver> getAllDrivers() {
        return driverRepository.findAll();
    }

    // READ BY ID
    @GetMapping("/{id}")
    public ResponseEntity<Driver> getDriverById(@PathVariable Long id) {
        return driverRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/available")
    public List<Driver> getAvailableDrivers() {
        return driverRepository.findByStatus("AVAILABLE");
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<?> updateDriver(@PathVariable Long id, @RequestBody Driver request) {
        if (request.getName() != null && request.getName().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Driver name cannot be blank"));
        }

        return driverRepository.findById(id).map(driver -> {
            if (request.getName() != null) {
                driver.setName(request.getName().trim());
            }
            if (request.getStatus() != null && !request.getStatus().isBlank()) {
                driver.setStatus(request.getStatus().trim().toUpperCase());
            }
            if (request.getLatitude() != null) {
                driver.setLatitude(request.getLatitude());
            }
            if (request.getLongitude() != null) {
                driver.setLongitude(request.getLongitude());
            }
            return ResponseEntity.ok(driverRepository.save(driver));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Driver> updateStatus(@PathVariable Long id, @RequestParam String status) {
        return driverRepository.findById(id).map(driver -> {
            driver.setStatus(status);
            return ResponseEntity.ok(driverRepository.save(driver));
        }).orElse(ResponseEntity.notFound().build());
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDriver(@PathVariable Long id) {
        if (!driverRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        driverRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}