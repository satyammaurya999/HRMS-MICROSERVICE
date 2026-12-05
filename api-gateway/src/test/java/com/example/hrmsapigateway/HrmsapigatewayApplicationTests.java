package com.example.hrmsapigateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "server.port=0",
        "eureka.client.enabled=false"
})
class HrmsapigatewayApplicationTests {

    @Test
    void contextLoads() {
    }
}
