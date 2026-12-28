package com.soa.report.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.soa.report.entity.ProductReport;

import java.math.BigDecimal;

public class ProductReportResponse {

    private Long id;

    @JsonProperty("order_report_id")
    private Long orderReportId;

    @JsonProperty("product_id")
    private Long productId;

    @JsonProperty("product_name")
    private String productName;

    @JsonProperty("inventory_quantity")
    private Integer inventoryQuantity;

    @JsonProperty("total_sold")
    private Integer totalSold;

    private BigDecimal revenue;
    private BigDecimal cost;
    private BigDecimal profit;

    public static ProductReportResponse fromEntity(ProductReport report, ProductResponseDto productDto) {
        if (report == null) return null;

        ProductReportResponse dto = new ProductReportResponse();
        dto.id = report.getId();
        dto.orderReportId = report.getOrderReport() != null ? report.getOrderReport().getId() : null;
        dto.productId = report.getProductId();
        dto.totalSold = report.getTotalSold();
        dto.revenue = report.getRevenue();
        dto.cost = report.getCost();
        dto.profit = report.getProfit();

        if (productDto != null) {
            dto.productName = productDto.getName();
            dto.inventoryQuantity = productDto.getQuantity();
        }
        return dto;
    }

    public Long getId() { return id; }
    public Long getOrderReportId() { return orderReportId; }
    public Long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public Integer getInventoryQuantity() { return inventoryQuantity; }
    public Integer getTotalSold() { return totalSold; }
    public BigDecimal getRevenue() { return revenue; }
    public BigDecimal getCost() { return cost; }
    public BigDecimal getProfit() { return profit; }
}
