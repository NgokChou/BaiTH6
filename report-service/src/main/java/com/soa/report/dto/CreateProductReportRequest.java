package com.soa.report.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

public class CreateProductReportRequest {

    @JsonProperty("order_report_id")
    private Long orderReportId;

    @JsonProperty("product_id")
    private Long productId;

    @JsonProperty("total_sold")
    private Integer totalSold;

    private BigDecimal revenue;
    private BigDecimal cost;

    public CreateProductReportRequest() {
    }

    public CreateProductReportRequest(Long productId) {
        this.productId = productId;
    }

    public CreateProductReportRequest(Long orderReportId, Long productId) {
        this.orderReportId = orderReportId;
        this.productId = productId;
    }

    public Long getOrderReportId() {
        return orderReportId;
    }

    public void setOrderReportId(Long orderReportId) {
        this.orderReportId = orderReportId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Integer getTotalSold() {
        return totalSold;
    }

    public void setTotalSold(Integer totalSold) {
        this.totalSold = totalSold;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public void setRevenue(BigDecimal revenue) {
        this.revenue = revenue;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
    }
}
