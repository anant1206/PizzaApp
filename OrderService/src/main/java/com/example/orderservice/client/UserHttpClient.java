package com.example.orderservice.client;

import com.example.orderservice.dto.UserDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

/**
 * Plain REST over HTTP client for UserService.
 *
 * No Eureka, no Feign — calls the URL configured in application.properties.
 * The URL can be overridden per-environment via the USER_SERVICE_URL env var.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UserHttpClient {

    private final RestTemplate restTemplate;

    // Reads from application.properties; overridable by env var USER_SERVICE_URL
    @Value("${user-service.base-url}")
    private String userServiceBaseUrl;

    /**
     * Fetch a user by ID from UserService.
     *
     * @return UserDTO if found, null if UserService returns 404 or is unreachable.
     */
    public UserDTO getUserById(Long id) {
        String url = userServiceBaseUrl + "/api/users/" + id;
        log.info("REST GET {}", url);
        try {
            return restTemplate.getForObject(url, UserDTO.class);
        } catch (HttpClientErrorException.NotFound e) {
            log.warn("UserService returned 404 for userId={}", id);
            return null;
        } catch (ResourceAccessException e) {
            log.error("UserService is unreachable at {}: {}", url, e.getMessage());
            return null;
        }
    }
}
