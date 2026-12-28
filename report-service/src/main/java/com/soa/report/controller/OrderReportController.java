package com.soa.report.controller;

import com.soa.report.dto.CreateOrderReportRequest;
import com.soa.report.dto.OrderReportResponse;
import com.soa.report.service.OrderReportService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/reports/orders")
public class OrderReportController {

    private final OrderReportService orderReportService;

    public OrderReportController(OrderReportService orderReportService) {
        this.orderReportService = orderReportService;
    }

    @GetMapping
    public List<OrderReportResponse> getAllOrderReports() {
        return orderReportService.getAllOrderReports();
    }

    @GetMapping("/{id}")
    public OrderReportResponse getOrderReportById(@PathVariable Long id) {
        return orderReportService.getOrderReportById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderReportResponse createOrderReport(
            @RequestBody(required = false) CreateOrderReportRequest request) {
        return orderReportService.createOrderReport(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOrderReport(@PathVariable Long id) {
        orderReportService.deleteOrderReport(id);
    }
}
