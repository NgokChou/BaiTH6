package com.soa.report.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders_reports")
public class OrderReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "ID đơn hàng không được để trống")
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @NotNull(message = "Tổng doanh thu không được để trống")
    @Column(name = "total_revenue", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalRevenue = BigDecimal.ZERO;

    @NotNull(message = "Tổng chi phí không được để trống")
    @Column(name = "total_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalCost = BigDecimal.ZERO;

    @NotNull(message = "Tổng lợi nhuận không được để trống")
    @Column(name = "total_profit", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalProfit = BigDecimal.ZERO;

    @OneToMany(mappedBy = "orderReport", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductReport> productReports = new ArrayList<>();

    public OrderReport() {
    }

    public OrderReport(Long orderId, BigDecimal totalRevenue, BigDecimal totalCost) {
        this.orderId = orderId;
        this.totalRevenue = totalRevenue != null ? totalRevenue : BigDecimal.ZERO;
        this.totalCost = totalCost != null ? totalCost : BigDecimal.ZERO;
        this.totalProfit = this.totalRevenue.subtract(this.totalCost);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(BigDecimal totalRevenue) {
        this.totalRevenue = totalRevenue;
        calculateProfit();
    }

    public BigDecimal getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(BigDecimal totalCost) {
        this.totalCost = totalCost;
        calculateProfit();
    }

    public BigDecimal getTotalProfit() {
        return totalProfit;
    }

    public void setTotalProfit(BigDecimal totalProfit) {
        this.totalProfit = totalProfit;
    }

    public List<ProductReport> getProductReports() {
        return productReports;
    }

    public void setProductReports(List<ProductReport> productReports) {
        this.productReports = productReports;
    }

    public void addProductReport(ProductReport productReport) {
        productReports.add(productReport);
        productReport.setOrderReport(this);
    }

    public void removeProductReport(ProductReport productReport) {
        productReports.remove(productReport);
        productReport.setOrderReport(null);
    }

    public void calculateProfit() {
        BigDecimal rev = this.totalRevenue != null ? this.totalRevenue : BigDecimal.ZERO;
        BigDecimal cost = this.totalCost != null ? this.totalCost : BigDecimal.ZERO;
        this.totalProfit = rev.subtract(cost);
    }
}
