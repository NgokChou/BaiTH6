package com.soa.report.controller;

import com.soa.report.dto.CreateProductReportRequest;
import com.soa.report.dto.ProductReportResponse;
import com.soa.report.service.ProductReportService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/reports/products")
public class ProductReportController {

    private final ProductReportService productReportService;

    public ProductReportController(ProductReportService productReportService) {
        this.productReportService = productReportService;
    }

    @GetMapping
    public List<ProductReportResponse> getAllProductReports() {
        return productReportService.getAllProductReports();
    }

    @GetMapping("/{id}")
    public ProductReportResponse getProductReportById(@PathVariable Long id) {
        return productReportService.getProductReportById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductReportResponse createProductReport(
            @RequestBody(required = false) CreateProductReportRequest request) {
        return productReportService.createProductReport(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProductReport(@PathVariable Long id) {
        productReportService.deleteProductReport(id);
    }
}
