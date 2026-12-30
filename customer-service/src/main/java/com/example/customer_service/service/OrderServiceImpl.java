package com.example.customer_service.service;

import com.example.customer_service.dto.OrderEvent;
import com.example.customer_service.dto.OrderItemEvent;
import com.example.customer_service.dto.OrderItemResponseDto;
import com.example.customer_service.dto.OrderResponseDto;
import com.example.customer_service.dto.PlaceOrderRequestDto;
import com.example.customer_service.entity.Basket;
import com.example.customer_service.entity.BasketItem;
import com.example.customer_service.entity.Order;
import com.example.customer_service.entity.OrderItem;
import com.example.customer_service.entity.OrderStatus;
import com.example.customer_service.entity.User;
import com.example.customer_service.exception.ResourceNotFoundException;
import com.example.customer_service.messaging.OutboxService;
import com.example.customer_service.repository.BasketRepository;
import com.example.customer_service.repository.OrderRepository;
import com.example.customer_service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final BasketRepository basketRepository;
    private final UserRepository userRepository;
    private final OutboxService outboxService;

    @Override
    public OrderResponseDto placeOrderFromBasket(Long userId, PlaceOrderRequestDto requestDto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        Basket basket = basketRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("Basket is empty for user: " + userId));

        if (basket.getItems().isEmpty()) {
            throw new IllegalStateException("Cannot place order with an empty basket");
        }

        String shippingAddress = (requestDto != null && requestDto.getShippingAddress() != null
                && !requestDto.getShippingAddress().isBlank())
                ? requestDto.getShippingAddress().trim()
                : user.getAddress();
        String shippingCity = (requestDto != null && requestDto.getShippingCity() != null
                && !requestDto.getShippingCity().isBlank())
                ? requestDto.getShippingCity().trim()
                : user.getCity();
        String shippingPostalCode = (requestDto != null && requestDto.getShippingPostalCode() != null
                && !requestDto.getShippingPostalCode().isBlank())
                ? requestDto.getShippingPostalCode().trim()
                : user.getPostalCode();
        String notes = requestDto != null ? requestDto.getNotes() : null;

        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .user(user)
                .status(OrderStatus.PENDING)
                .shippingAddress(shippingAddress)
                .shippingCity(shippingCity)
                .shippingPostalCode(shippingPostalCode)
                .notes(notes)
                .totalAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .build();

        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (BasketItem basketItem : basket.getItems()) {
            BigDecimal subtotal = basketItem.getUnitPrice()
                    .multiply(BigDecimal.valueOf(basketItem.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .productId(basketItem.getProductId())
                    .productName(basketItem.getProductName())
                    .unitPrice(basketItem.getUnitPrice())
                    .quantity(basketItem.getQuantity())
                    .subtotal(subtotal)
                    .build();
            order.getItems().add(orderItem);
            total = total.add(subtotal);
        }
        order.setTotalAmount(total);

        Order savedOrder = orderRepository.save(order);

        outboxService.enqueueOrderEvent(
                "order.created",
                buildOrderEvent("ORDER_CREATED", savedOrder, null, null)
        );

        basket.getItems().clear();
        basketRepository.save(basket);

        return toResponseDto(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponseDto getOrderById(Long id) {
        return toResponseDto(findOrderOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponseDto getOrderByNumber(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with number: " + orderNumber));
        return toResponseDto(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponseDto> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponseDto> getOrdersByUserId(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found with id: " + userId);
        }
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponseDto> getOrdersByStatus(OrderStatus status) {
        return orderRepository.findByStatusOrderByCreatedAtDesc(status).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    public OrderResponseDto updateOrderStatus(Long id, OrderStatus status) {
        Order order = findOrderOrThrow(id);
        OrderStatus previous = order.getStatus();
        order.setStatus(status);
        Order savedOrder = orderRepository.save(order);

        if (previous != status) {
            String eventType = (status == OrderStatus.PAYMENT_FAILED)
                    ? "PAYMENT_FAILED"
                    : "ORDER_STATUS_CHANGED";
            String routingKey = (status == OrderStatus.PAYMENT_FAILED)
                    ? "order.payment.failed"
                    : "order.status." + status.name().toLowerCase();
            outboxService.enqueueOrderEvent(
                    routingKey,
                    buildOrderEvent(eventType, savedOrder, previous.name(), null)
            );
        }

        return toResponseDto(savedOrder);
    }

    @Override
    public OrderResponseDto cancelOrder(Long id) {
        Order order = findOrderOrThrow(id);
        if (order.getStatus() == OrderStatus.SHIPPED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new IllegalStateException("Cannot cancel an order that has already been " + order.getStatus());
        }
        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.CANCELLED);
        Order savedOrder = orderRepository.save(order);

        if (previous != OrderStatus.CANCELLED) {
            outboxService.enqueueOrderEvent(
                    "order.cancelled",
                    buildOrderEvent("ORDER_STATUS_CHANGED", savedOrder, previous.name(), "Cancelled by request")
            );
        }

        return toResponseDto(savedOrder);
    }

    @Override
    public void deleteOrder(Long id) {
        Order order = findOrderOrThrow(id);
        orderRepository.delete(order);
    }

    private Order findOrderOrThrow(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
    }

    private String generateOrderNumber() {
        return "CMD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private OrderEvent buildOrderEvent(String eventType, Order order, String previousStatus, String reason) {
        List<OrderItemEvent> itemEvents = order.getItems().stream()
                .map(item -> OrderItemEvent.builder()
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .subtotal(item.getSubtotal())
                        .build())
                .toList();

        return OrderEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(eventType)
                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .userId(order.getUser().getId())
                .username(order.getUser().getUsername())
                .customerEmail(order.getUser().getEmail())
                .previousStatus(previousStatus)
                .status(order.getStatus().name())
                .totalAmount(order.getTotalAmount())
                .shippingAddress(order.getShippingAddress())
                .shippingCity(order.getShippingCity())
                .reason(reason)
                .items(itemEvents)
                .occurredAt(LocalDateTime.now())
                .build();
    }

    private OrderResponseDto toResponseDto(Order order) {
        List<OrderItemResponseDto> itemDtos = order.getItems().stream()
                .map(item -> OrderItemResponseDto.builder()
                        .id(item.getId())
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .unitPrice(item.getUnitPrice())
                        .quantity(item.getQuantity())
                        .subtotal(item.getSubtotal())
                        .build())
                .toList();

        return OrderResponseDto.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .userId(order.getUser().getId())
                .username(order.getUser().getUsername())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .shippingAddress(order.getShippingAddress())
                .shippingCity(order.getShippingCity())
                .shippingPostalCode(order.getShippingPostalCode())
                .notes(order.getNotes())
                .items(itemDtos)
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
