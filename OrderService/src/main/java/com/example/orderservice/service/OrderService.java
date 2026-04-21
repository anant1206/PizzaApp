package com.example.orderservice.service;

import com.example.orderservice.client.UserHttpClient;
import com.example.orderservice.dto.*;
import com.example.orderservice.model.Order;
import com.example.orderservice.model.OrderLineItem;
import com.example.orderservice.model.OrderStatus;
import com.example.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserHttpClient userHttpClient;   // plain HTTP — was UserClient (Feign)

    public List<OrderResponseDTO> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public OrderResponseDTO getOrderById(Long id) {
        Order order = findOrThrow(id);
        return toResponse(order);
    }

    public List<OrderResponseDTO> getOrdersByUser(Long userId) {
        return orderRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public OrderResponseDTO placeOrder(OrderRequestDTO request) {
        // Validate user exists via plain HTTP GET to UserService
        UserDTO user = userHttpClient.getUserById(request.getUserId());
        if (user == null) {
            throw new NoSuchElementException("User not found with id: " + request.getUserId());
        }

        Order order = Order.builder()
                .userId(request.getUserId())
                .deliveryAddress(request.getDeliveryAddress())
                .status(OrderStatus.PLACED)
                .build();

        List<OrderLineItem> lineItems = request.getItems().stream()
                .map(itemDTO -> OrderLineItem.builder()
                        .pizza(itemDTO.getPizza())
                        .quantity(itemDTO.getQuantity())
                        .unitPrice(itemDTO.getPizza().getPrice())
                        .order(order)
                        .build())
                .collect(Collectors.toList());

        order.setItems(lineItems);
        Order saved = orderRepository.save(order);
        log.info("Placed order id={} for userId={}", saved.getId(), saved.getUserId());
        return toResponse(saved, user);
    }

    @Transactional
    public OrderResponseDTO updateStatus(Long id, OrderStatus newStatus) {
        Order order = findOrThrow(id);
        validateStatusTransition(order.getStatus(), newStatus);
        order.setStatus(newStatus);
        Order saved = orderRepository.save(order);
        log.info("Updated order id={} status: {} -> {}", id, order.getStatus(), newStatus);
        return toResponse(saved);
    }

    @Transactional
    public void cancelOrder(Long id) {
        Order order = findOrThrow(id);
        if (order.getStatus() == OrderStatus.DELIVERED) {
            throw new IllegalStateException("Cannot cancel a delivered order.");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalStateException("Order is already cancelled.");
        }
        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);
        log.info("Cancelled order id={}", id);
    }

    // --- Helpers ---

    private Order findOrThrow(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Order not found with id: " + id));
    }

    private void validateStatusTransition(OrderStatus current, OrderStatus next) {
        if (next.ordinal() <= current.ordinal() && next != OrderStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Invalid transition from " + current + " to " + next);
        }
    }

    private OrderResponseDTO toResponse(Order order) {
        UserDTO user = null;
        try {
            user = userHttpClient.getUserById(order.getUserId());
        } catch (Exception e) {
            log.warn("Could not fetch user {} for order {}", order.getUserId(), order.getId());
        }
        return toResponse(order, user);
    }

    private OrderResponseDTO toResponse(Order order, UserDTO user) {
        List<OrderLineItemResponseDTO> itemDTOs = order.getItems().stream()
                .map(item -> OrderLineItemResponseDTO.builder()
                        .id(item.getId())
                        .pizza(item.getPizza())
                        .pizzaDisplayName(item.getPizza().getDisplayName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .subtotal(item.getSubtotal())
                        .build())
                .collect(Collectors.toList());

        return OrderResponseDTO.builder()
                .id(order.getId())
                .userId(order.getUserId())
                .customerName(user != null ? user.getName() : "Unknown")
                .deliveryAddress(order.getDeliveryAddress())
                .status(order.getStatus())
                .items(itemDTOs)
                .totalPrice(order.getTotalPrice())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
