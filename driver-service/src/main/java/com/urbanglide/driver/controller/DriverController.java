package com.urbanglide.driver.controller;

import com.urbanglide.driver.entity.Driver;
import com.urbanglide.driver.repository.DriverRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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

    @GetMapping("/available")
    public List<Driver> getAvailableDrivers() {
        return driverRepository.findByStatus("AVAILABLE");
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Driver> updateStatus(@PathVariable Long id, @RequestParam String status) {
        return driverRepository.findById(id).map(driver -> {
            driver.setStatus(status);
            return ResponseEntity.ok(driverRepository.save(driver));
        }).orElse(ResponseEntity.notFound().build());
    }
}