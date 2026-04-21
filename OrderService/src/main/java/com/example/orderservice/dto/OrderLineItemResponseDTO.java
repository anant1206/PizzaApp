package com.example.orderservice.dto;

import com.example.orderservice.model.PizzaItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderLineItemResponseDTO {
    private Long id;
    private PizzaItem pizza;
    private String pizzaDisplayName;
    private int quantity;
    private double unitPrice;
    private double subtotal;
}
