package com.urbanglide.ride.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@FeignClient(name = "DRIVER-SERVICE")
public interface DriverClient {

    @GetMapping("/drivers/available")
    List<Map<String, Object>> getAvailableDrivers();

    @PutMapping("/drivers/{id}/status")
    Map<String, Object> updateStatus(@PathVariable("id") Long id, @RequestParam("status") String status);
}