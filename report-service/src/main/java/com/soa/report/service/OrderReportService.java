package com.soa.report.service;

import com.soa.report.client.OrderServiceClient;
import com.soa.report.client.ProductServiceClient;
import com.soa.report.dto.*;
import com.soa.report.entity.OrderReport;
import com.soa.report.entity.ProductReport;
import com.soa.report.repository.OrderReportRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class OrderReportService {

    private final OrderReportRepository orderReportRepository;
    private final OrderServiceClient orderServiceClient;
    private final ProductServiceClient productServiceClient;

    public OrderReportService(
            OrderReportRepository orderReportRepository,
            OrderServiceClient orderServiceClient,
            ProductServiceClient productServiceClient) {
        this.orderReportRepository = orderReportRepository;
        this.orderServiceClient = orderServiceClient;
        this.productServiceClient = productServiceClient;
    }

    @Transactional(readOnly = true)
    public List<OrderReportResponse> getAllOrderReports() {
        List<OrderReport> reports = orderReportRepository.findAll();
        if (reports.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, OrderResponseDto> orderMap = fetchOrdersMap();
        Map<Long, ProductResponseDto> productMap = fetchProductsMap();

        return reports.stream()
                .map(r -> OrderReportResponse.fromEntity(r, orderMap.get(r.getOrderId()), productMap))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderReportResponse getOrderReportById(Long id) {
        OrderReport report = findEntityById(id);
        OrderResponseDto orderDto = null;
        try {
            orderDto = orderServiceClient.getOrderById(report.getOrderId());
        } catch (Exception ignored) {
        }
        return OrderReportResponse.fromEntity(report, orderDto, fetchProductsMap());
    }

    public OrderReportResponse createOrderReport(CreateOrderReportRequest request) {
        Long targetOrderId = (request != null) ? request.getOrderId() : null;

        if (targetOrderId == null) {
            List<OrderResponseDto> completedOrders = orderServiceClient.getAllOrders().stream()
                    .filter(o -> "completed".equalsIgnoreCase(o.getStatus()))
                    .toList();
            if (completedOrders.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không có đơn hàng nào đã hoàn thành");
            }
            OrderReport lastSaved = null;
            for (OrderResponseDto order : completedOrders) {
                lastSaved = saveReportForOrder(order, Collections.emptyMap());
            }
            return OrderReportResponse.fromEntity(
                    lastSaved,
                    orderServiceClient.getOrderById(lastSaved.getOrderId()),
                    fetchProductsMap());
        }

        OrderResponseDto orderDto = orderServiceClient.getOrderById(targetOrderId);
        if (orderDto == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng ID: " + targetOrderId);
        }
        if (!"completed".equalsIgnoreCase(orderDto.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Chỉ tạo báo cáo cho đơn hàng có trạng thái completed");
        }

        Map<Long, BigDecimal> customCostByProduct = new HashMap<>();
        if (request.getItems() != null) {
            for (CreateProductReportRequest item : request.getItems()) {
                if (item.getProductId() != null && item.getCost() != null) {
                    customCostByProduct.put(item.getProductId(), item.getCost());
                }
            }
        }

        OrderReport saved = saveReportForOrder(orderDto, customCostByProduct);
        return OrderReportResponse.fromEntity(saved, orderDto, fetchProductsMap());
    }

    public void deleteOrderReport(Long id) {
        orderReportRepository.delete(findEntityById(id));
    }

    private OrderReport saveReportForOrder(OrderResponseDto orderDto, Map<Long, BigDecimal> customCostByProduct) {
        OrderReport report = orderReportRepository.findByOrderId(orderDto.getId())
                .orElse(new OrderReport());
        report.setOrderId(orderDto.getId());
        if (report.getProductReports() != null) {
            report.getProductReports().clear();
        }

        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;

        if (orderDto.getItems() != null) {
            for (OrderItemResponseDto item : orderDto.getItems()) {
                int qty = item.getQuantity() != null ? item.getQuantity() : 0;
                BigDecimal itemRevenue = item.getTotalPrice() != null
                        ? item.getTotalPrice()
                        : (item.getUnitPrice() != null
                            ? item.getUnitPrice().multiply(BigDecimal.valueOf(qty))
                            : BigDecimal.ZERO);

                BigDecimal itemCost = customCostByProduct.containsKey(item.getProductId())
                        ? customCostByProduct.get(item.getProductId())
                        : itemRevenue;

                totalRevenue = totalRevenue.add(itemRevenue);
                totalCost = totalCost.add(itemCost);

                ProductReport pr = new ProductReport();
                pr.setProductId(item.getProductId());
                pr.setTotalSold(qty);
                pr.setRevenue(itemRevenue);
                pr.setCost(itemCost);
                pr.calculateProfit();
                report.addProductReport(pr);
            }
        }

        report.setTotalRevenue(totalRevenue);
        report.setTotalCost(totalCost);
        report.calculateProfit();
        return orderReportRepository.save(report);
    }

    private OrderReport findEntityById(Long id) {
        return orderReportRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy báo cáo đơn hàng ID: " + id));
    }

    private Map<Long, OrderResponseDto> fetchOrdersMap() {
        try {
            return orderServiceClient.getAllOrders().stream()
                    .collect(Collectors.toMap(OrderResponseDto::getId, o -> o, (a, b) -> a));
        } catch (Exception ignored) {
            return Collections.emptyMap();
        }
    }

    private Map<Long, ProductResponseDto> fetchProductsMap() {
        try {
            return productServiceClient.getAllProducts().stream()
                    .collect(Collectors.toMap(ProductResponseDto::getId, p -> p, (a, b) -> a));
        } catch (Exception ignored) {
            return Collections.emptyMap();
        }
    }
}
