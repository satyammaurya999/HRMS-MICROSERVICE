package com.example.hrmsapigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class HrmsapigatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(HrmsapigatewayApplication.class, args);
    }
}
