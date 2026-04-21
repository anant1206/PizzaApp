package com.example.orderservice.dto;

import com.example.orderservice.model.PizzaItem;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderLineItemDTO {

    @NotNull(message = "Pizza selection is required")
    private PizzaItem pizza;

    @Min(value = 1, message = "Quantity must be at least 1")
    private int quantity;
}
