package com.soa.order.controller;

import com.soa.order.dto.OrderItemRequest;
import com.soa.order.dto.OrderItemResponse;
import com.soa.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/order_items")
public class OrderItemController {

    private final OrderService orderService;

    public OrderItemController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public List<OrderItemResponse> getAllOrderItems(
            @RequestParam(value = "order_id", required = false) Long orderId) {
        return orderService.getAllOrderItems(orderId);
    }

    @GetMapping("/{id}")
    public OrderItemResponse getOrderItemById(@PathVariable Long id) {
        return orderService.getOrderItemById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderItemResponse createOrderItem(@Valid @RequestBody OrderItemRequest request) {
        return orderService.createOrderItem(request);
    }

    @PutMapping("/{id}")
    public OrderItemResponse updateOrderItem(
            @PathVariable Long id,
            @Valid @RequestBody OrderItemRequest request) {
        return orderService.updateOrderItem(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOrderItem(@PathVariable Long id) {
        orderService.deleteOrderItem(id);
    }
}
