package com.example.orderservice.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PizzaItem {

    MARGHERITA("Margherita", 9.99),
    PEPPERONI("Pepperoni", 11.99),
    FOUR_CHEESE("Four Cheese", 12.99),
    VEGGIE_SUPREME("Veggie Supreme", 10.99),
    BBQ_CHICKEN("BBQ Chicken", 13.49),
    HAWAIIAN("Hawaiian", 11.49),
    MEAT_LOVERS("Meat Lovers", 14.99),
    DIAVOLA("Diavola", 12.49);

    private final String displayName;
    private final double price;
}
