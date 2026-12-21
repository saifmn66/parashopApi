package com.example.customer_service.service;

import com.example.customer_service.dto.OrderResponseDto;
import com.example.customer_service.dto.PlaceOrderRequestDto;
import com.example.customer_service.entity.OrderStatus;

import java.util.List;

public interface OrderService {

    OrderResponseDto placeOrderFromBasket(Long userId, PlaceOrderRequestDto requestDto);

    OrderResponseDto getOrderById(Long id);

    OrderResponseDto getOrderByNumber(String orderNumber);

    List<OrderResponseDto> getAllOrders();

    List<OrderResponseDto> getOrdersByUserId(Long userId);

    List<OrderResponseDto> getOrdersByStatus(OrderStatus status);

    OrderResponseDto updateOrderStatus(Long id, OrderStatus status);

    OrderResponseDto cancelOrder(Long id);

    void deleteOrder(Long id);
}
