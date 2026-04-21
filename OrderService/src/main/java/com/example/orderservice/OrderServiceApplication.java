package com.example.orderservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }

    /**
     * Expose a RestTemplate bean so it can be injected anywhere.
     * No Eureka or Feign needed — it calls UserService by plain URL.
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
