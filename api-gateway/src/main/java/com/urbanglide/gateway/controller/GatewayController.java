package com.urbanglide.gateway.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

@RestController
@RequestMapping("/api/gateway")
public class GatewayController {

    @Autowired
    private DiscoveryClient discoveryClient;

    @GetMapping("/services")
    public ResponseEntity<?> getRegisteredServices() {
        List<String> serviceNames = discoveryClient.getServices();
        Map<String, Object> response = new LinkedHashMap<>();

        Map<String, List<Map<String, Object>>> servicesDetails = new LinkedHashMap<>();
        for (String name : serviceNames) {
            List<ServiceInstance> instances = discoveryClient.getInstances(name);
            List<Map<String, Object>> instanceList = new ArrayList<>();
            for (ServiceInstance instance : instances) {
                Map<String, Object> inst = new LinkedHashMap<>();
                inst.put("instanceId", instance.getInstanceId());
                inst.put("host", instance.getHost());
                inst.put("port", instance.getPort());
                inst.put("uri", instance.getUri().toString());
                inst.put("metadata", instance.getMetadata());
                instanceList.add(inst);
            }
            servicesDetails.put(name, instanceList);
        }

        response.put("status", "UP");
        response.put("totalServices", serviceNames.size());
        response.put("services", servicesDetails);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/routes")
    public ResponseEntity<?> getGatewayRoutes() {
        List<Map<String, Object>> routes = List.of(
            Map.of(
                "id", "auth-service",
                "path", "/auth/**",
                "target", "lb://AUTH-SERVICE",
                "authRequired", false,
                "description", "User login, authentication & JWT token generation"
            ),
            Map.of(
                "id", "driver-service",
                "path", "/drivers/**",
                "target", "lb://DRIVER-SERVICE",
                "authRequired", true,
                "description", "Driver location, status updates & available driver queries"
            ),
            Map.of(
                "id", "ride-service",
                "path", "/rides/**",
                "target", "lb://RIDE-SERVICE",
                "authRequired", true,
                "description", "Ride booking, dispatching, and completion workflow"
            ),
            Map.of(
                "id", "payment-service",
                "path", "/payments/**",
                "target", "lb://PAYMENT-SERVICE",
                "authRequired", true,
                "description", "AES-256 Envelope encrypted payment transaction processing"
            ),
            Map.of(
                "id", "eureka-server",
                "path", "/eureka/**",
                "target", "http://localhost:8761",
                "authRequired", false,
                "description", "Netflix Eureka discovery registry proxy"
            )
        );

        return ResponseEntity.ok(Map.of(
            "gateway", "UrbanGlide API Gateway",
            "port", 8080,
            "routes", routes,
            "discoveryLocatorEnabled", true
        ));
    }
}
