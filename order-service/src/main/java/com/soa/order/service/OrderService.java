package com.soa.order.service;

import com.soa.order.client.ProductServiceClient;
import com.soa.order.dto.*;
import com.soa.order.entity.Order;
import com.soa.order.entity.OrderItem;
import com.soa.order.repository.OrderItemRepository;
import com.soa.order.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class OrderService {

    private static final Set<String> VALID_STATUSES = Set.of("pending", "completed", "cancelled");

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductServiceClient productServiceClient;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ProductServiceClient productServiceClient) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productServiceClient = productServiceClient;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(OrderResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        return OrderResponse.fromEntity(findOrderOrThrow(id));
    }

    public OrderResponse createOrder(CreateOrderRequest request) {
        Order order = new Order();
        order.setCustomerName(request.getCustomerName().trim());
        order.setCustomerEmail(request.getCustomerEmail().trim());
        order.setStatus(normalizeStatus(request.getStatus(), "pending"));

        if (request.getItems() != null && !request.getItems().isEmpty()) {
            for (OrderItemRequest itemReq : request.getItems()) {
                OrderItem item = buildValidatedItem(itemReq);
                order.addItem(item);
            }
        }

        Order saved = orderRepository.save(order);
        return OrderResponse.fromEntity(saved);
    }

    public OrderResponse updateOrder(Long id, UpdateOrderRequest request) {
        Order order = findOrderOrThrow(id);
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            order.setStatus(normalizeStatus(request.getStatus(), order.getStatus()));
        }
        if (request.getCustomerName() != null && !request.getCustomerName().isBlank()) {
            order.setCustomerName(request.getCustomerName().trim());
        }
        if (request.getCustomerEmail() != null && !request.getCustomerEmail().isBlank()) {
            order.setCustomerEmail(request.getCustomerEmail().trim());
        }
        return OrderResponse.fromEntity(orderRepository.save(order));
    }

    public void deleteOrder(Long id) {
        Order order = findOrderOrThrow(id);
        orderRepository.delete(order);
    }

    @Transactional(readOnly = true)
    public List<OrderItemResponse> getAllOrderItems(Long orderId) {
        List<OrderItem> list = (orderId != null)
                ? orderItemRepository.findByOrderId(orderId)
                : orderItemRepository.findAll();
        return list.stream().map(OrderItemResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public OrderItemResponse getOrderItemById(Long id) {
        return OrderItemResponse.fromEntity(findOrderItemOrThrow(id));
    }

    public OrderItemResponse createOrderItem(OrderItemRequest request) {
        if (request.getOrderId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "order_id không được để trống");
        }
        Order order = findOrderOrThrow(request.getOrderId());
        OrderItem item = buildValidatedItem(request);
        item.setOrder(order);
        OrderItem savedItem = orderItemRepository.save(item);

        order.getItems().add(savedItem);
        order.recalculateTotalAmount();
        orderRepository.save(order);

        return OrderItemResponse.fromEntity(savedItem);
    }

    public OrderItemResponse updateOrderItem(Long id, OrderItemRequest request) {
        OrderItem existing = findOrderItemOrThrow(id);
        ProductDto product = productServiceClient.getProductById(request.getProductId());
        validateStock(product, request.getQuantity());

        existing.setProductId(product.getId());
        existing.setProductName(
                request.getProductName() != null && !request.getProductName().isBlank()
                        ? request.getProductName().trim()
                        : product.getName());
        existing.setQuantity(request.getQuantity());
        existing.setUnitPrice(request.getUnitPrice() != null ? request.getUnitPrice() : product.getPrice());
        existing.calculateTotalPrice();

        OrderItem saved = orderItemRepository.save(existing);
        Order order = existing.getOrder();
        order.recalculateTotalAmount();
        orderRepository.save(order);

        return OrderItemResponse.fromEntity(saved);
    }

    public void deleteOrderItem(Long id) {
        OrderItem item = findOrderItemOrThrow(id);
        Order order = item.getOrder();
        order.getItems().remove(item);
        orderItemRepository.delete(item);
        order.recalculateTotalAmount();
        orderRepository.save(order);
    }

    private OrderItem buildValidatedItem(OrderItemRequest itemReq) {
        ProductDto product = productServiceClient.getProductById(itemReq.getProductId());
        validateStock(product, itemReq.getQuantity());

        OrderItem item = new OrderItem();
        item.setProductId(product.getId());
        item.setProductName(
                itemReq.getProductName() != null && !itemReq.getProductName().isBlank()
                        ? itemReq.getProductName().trim()
                        : product.getName());
        item.setQuantity(itemReq.getQuantity());
        BigDecimal price = itemReq.getUnitPrice() != null ? itemReq.getUnitPrice() : product.getPrice();
        item.setUnitPrice(price != null ? price : BigDecimal.ZERO);
        item.calculateTotalPrice();
        return item;
    }

    private void validateStock(ProductDto product, Integer requestedQty) {
        if (product == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong Product Service");
        }
        int stock = product.getQuantity() != null ? product.getQuantity() : 0;
        if (requestedQty == null || requestedQty <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng đặt hàng phải lớn hơn 0");
        }
        if (stock < requestedQty) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Sản phẩm '" + product.getName() + "' không đủ tồn kho (hiện có: " + stock + ", yêu cầu: " + requestedQty + ")");
        }
    }

    private String normalizeStatus(String status, String fallback) {
        if (status == null || status.isBlank()) {
            return fallback;
        }
        String normalized = status.trim().toLowerCase();
        if (!VALID_STATUSES.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Trạng thái đơn hàng không hợp lệ. Chỉ chấp nhận: pending, completed, cancelled");
        }
        return normalized;
    }

    private Order findOrderOrThrow(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng có ID: " + id));
    }

    private OrderItem findOrderItemOrThrow(Long id) {
        return orderItemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy chi tiết đơn hàng có ID: " + id));
    }
}
