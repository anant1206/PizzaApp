package com.example.orderservice.dto;

import com.example.orderservice.model.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponseDTO {

    private Long id;
    private Long userId;
    private String customerName;   // enriched from UserService
    private String deliveryAddress;
    private OrderStatus status;
    private List<OrderLineItemResponseDTO> items;
    private double totalPrice;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
