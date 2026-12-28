package com.soa.report.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Entity
@Table(name = "product_reports")
public class ProductReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_report_id", nullable = true)
    private OrderReport orderReport;

    @NotNull(message = "ID sản phẩm không được để trống")
    @Column(name = "product_id", nullable = false)
    private Long productId;

    @NotNull(message = "Tổng số lượng bán không được để trống")
    @Column(name = "total_sold", nullable = false)
    private Integer totalSold = 0;

    @NotNull(message = "Doanh thu không được để trống")
    @Column(name = "revenue", nullable = false, precision = 14, scale = 2)
    private BigDecimal revenue = BigDecimal.ZERO;

    @NotNull(message = "Chi phí không được để trống")
    @Column(name = "cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal cost = BigDecimal.ZERO;

    @NotNull(message = "Lợi nhuận không được để trống")
    @Column(name = "profit", nullable = false, precision = 14, scale = 2)
    private BigDecimal profit = BigDecimal.ZERO;

    public ProductReport() {
    }

    public ProductReport(OrderReport orderReport, Long productId, Integer totalSold, BigDecimal revenue, BigDecimal cost) {
        this.orderReport = orderReport;
        this.productId = productId;
        this.totalSold = totalSold != null ? totalSold : 0;
        this.revenue = revenue != null ? revenue : BigDecimal.ZERO;
        this.cost = cost != null ? cost : BigDecimal.ZERO;
        this.profit = this.revenue.subtract(this.cost);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public OrderReport getOrderReport() {
        return orderReport;
    }

    public void setOrderReport(OrderReport orderReport) {
        this.orderReport = orderReport;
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
        calculateProfit();
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
        calculateProfit();
    }

    public BigDecimal getProfit() {
        return profit;
    }

    public void setProfit(BigDecimal profit) {
        this.profit = profit;
    }

    public void calculateProfit() {
        BigDecimal rev = this.revenue != null ? this.revenue : BigDecimal.ZERO;
        BigDecimal c = this.cost != null ? this.cost : BigDecimal.ZERO;
        this.profit = rev.subtract(c);
    }
}
