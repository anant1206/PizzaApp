package com.example.userservice;

import com.example.userservice.dto.UserDTO;
import com.example.userservice.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class UserServiceApplicationTests {

    @Autowired
    private UserService userService;

    @Test
    void contextLoads() {
    }

    @Test
    void createAndFetchUser() {
        UserDTO dto = UserDTO.builder()
                .name("Mario Rossi")
                .email("mario@pizza.com")
                .phone("555-1234")
                .address("Via Roma 1")
                .build();

        UserDTO created = userService.createUser(dto);
        assertThat(created.getId()).isNotNull();

        UserDTO fetched = userService.getUserById(created.getId());
        assertThat(fetched.getEmail()).isEqualTo("mario@pizza.com");
    }
}
