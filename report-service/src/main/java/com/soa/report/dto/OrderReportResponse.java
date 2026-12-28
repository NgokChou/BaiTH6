package com.soa.report.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.soa.report.entity.OrderReport;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OrderReportResponse {

    private Long id;

    @JsonProperty("order_id")
    private Long orderId;

    @JsonProperty("customer_name")
    private String customerName;

    @JsonProperty("order_status")
    private String orderStatus;

    @JsonProperty("total_revenue")
    private BigDecimal totalRevenue;

    @JsonProperty("total_cost")
    private BigDecimal totalCost;

    @JsonProperty("total_profit")
    private BigDecimal totalProfit;

    private List<ProductReportResponse> items = new ArrayList<>();

    public static OrderReportResponse fromEntity(
            OrderReport report,
            OrderResponseDto orderDto,
            Map<Long, ProductResponseDto> productMap) {
        if (report == null) return null;

        OrderReportResponse dto = new OrderReportResponse();
        dto.id = report.getId();
        dto.orderId = report.getOrderId();
        dto.totalRevenue = report.getTotalRevenue();
        dto.totalCost = report.getTotalCost();
        dto.totalProfit = report.getTotalProfit();

        if (orderDto != null) {
            dto.customerName = orderDto.getCustomerName();
            dto.orderStatus = orderDto.getStatus();
        }
        if (report.getProductReports() != null) {
            dto.items = report.getProductReports().stream()
                    .map(item -> ProductReportResponse.fromEntity(
                            item, productMap != null ? productMap.get(item.getProductId()) : null))
                    .toList();
        }
        return dto;
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public String getCustomerName() { return customerName; }
    public String getOrderStatus() { return orderStatus; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public BigDecimal getTotalCost() { return totalCost; }
    public BigDecimal getTotalProfit() { return totalProfit; }
    public List<ProductReportResponse> getItems() { return items; }
}
