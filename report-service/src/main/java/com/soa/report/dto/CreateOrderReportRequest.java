package com.soa.report.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class CreateOrderReportRequest {

    @JsonProperty("order_id")
    private Long orderId;

    private List<CreateProductReportRequest> items;

    public CreateOrderReportRequest() {
    }

    public CreateOrderReportRequest(Long orderId) {
        this.orderId = orderId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public List<CreateProductReportRequest> getItems() {
        return items;
    }

    public void setItems(List<CreateProductReportRequest> items) {
        this.items = items;
    }
}
