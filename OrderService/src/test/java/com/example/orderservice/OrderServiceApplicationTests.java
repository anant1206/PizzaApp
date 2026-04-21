package com.example.orderservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
        // Disable Eureka registration during tests
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
class OrderServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
