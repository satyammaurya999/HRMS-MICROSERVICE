package com.example.hrmsapigateway.controller;

import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/gateway")
public class GatewayStatusController {

    private final DiscoveryClient discoveryClient;

    public GatewayStatusController(DiscoveryClient discoveryClient) {
        this.discoveryClient = discoveryClient;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("service", "api-gateway");
        body.put("timestamp", Instant.now().toString());
        body.put("registeredServices", discoveryClient.getServices());
        body.put("routes", List.of(
                Map.of("path", "/api/employees/**", "target", "lb://EMPLOYEE-ATTENDANCE-SERVICE"),
                Map.of("path", "/api/attendance/**", "target", "lb://EMPLOYEE-ATTENDANCE-SERVICE"),
                Map.of("path", "/v1/user/**", "target", "lb://EMPLOYEE-ATTENDANCE-SERVICE"),
                Map.of("path", "/api/payroll/**", "target", "lb://PAYROLL-SERVICE"),
                Map.of("path", "/employee-service/swagger-ui/index.html", "target", "lb://EMPLOYEE-ATTENDANCE-SERVICE"),
                Map.of("path", "/payroll-service/swagger-ui/index.html", "target", "lb://PAYROLL-SERVICE")
        ));
        return ResponseEntity.ok(body);
    }
}
