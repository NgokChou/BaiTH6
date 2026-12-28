package com.soa.report.service;

import com.soa.report.client.OrderServiceClient;
import com.soa.report.client.ProductServiceClient;
import com.soa.report.dto.*;
import com.soa.report.entity.OrderReport;
import com.soa.report.entity.ProductReport;
import com.soa.report.repository.OrderReportRepository;
import com.soa.report.repository.ProductReportRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProductReportService {

    private final ProductReportRepository productReportRepository;
    private final OrderReportRepository orderReportRepository;
    private final ProductServiceClient productServiceClient;
    private final OrderServiceClient orderServiceClient;

    public ProductReportService(
            ProductReportRepository productReportRepository,
            OrderReportRepository orderReportRepository,
            ProductServiceClient productServiceClient,
            OrderServiceClient orderServiceClient) {
        this.productReportRepository = productReportRepository;
        this.orderReportRepository = orderReportRepository;
        this.productServiceClient = productServiceClient;
        this.orderServiceClient = orderServiceClient;
    }

    @Transactional(readOnly = true)
    public List<ProductReportResponse> getAllProductReports() {
        List<ProductReport> reports = productReportRepository.findAll();
        if (reports.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, ProductResponseDto> productMap = fetchProductsMap();
        return reports.stream()
                .map(r -> ProductReportResponse.fromEntity(r, productMap.get(r.getProductId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductReportResponse getProductReportById(Long id) {
        ProductReport report = findEntityById(id);
        return ProductReportResponse.fromEntity(report, fetchProduct(report.getProductId()));
    }

    public ProductReportResponse createProductReport(CreateProductReportRequest request) {
        Long productId = request != null ? request.getProductId() : null;
        Long orderReportId = request != null ? request.getOrderReportId() : null;

        if (request != null && request.getTotalSold() != null && request.getRevenue() != null) {
            OrderReport orderReport = null;
            ProductReport pr = null;

            if (orderReportId != null) {
                orderReport = orderReportRepository.findById(orderReportId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy báo cáo đơn hàng ID: " + orderReportId));
                if (productId != null && orderReport.getProductReports() != null) {
                    Long lookupProductId = productId;
                    pr = orderReport.getProductReports().stream()
                            .filter(x -> Objects.equals(x.getProductId(), lookupProductId))
                            .findFirst()
                            .orElse(null);
                }
            }

            if (pr == null) {
                pr = new ProductReport();
                pr.setProductId(productId != null ? productId : 0L);
                if (orderReport != null) {
                    pr.setOrderReport(orderReport);
                    orderReport.getProductReports().add(pr);
                }
            }

            pr.setTotalSold(request.getTotalSold());
            pr.setRevenue(request.getRevenue());
            pr.setCost(request.getCost() != null ? request.getCost() : BigDecimal.ZERO);
            pr.calculateProfit();

            ProductReport saved = productReportRepository.save(pr);

            if (orderReport != null && orderReport.getProductReports() != null && !orderReport.getProductReports().isEmpty()) {
                BigDecimal sumRev = BigDecimal.ZERO;
                BigDecimal sumCost = BigDecimal.ZERO;
                for (ProductReport item : orderReport.getProductReports()) {
                    if (item.getRevenue() != null) sumRev = sumRev.add(item.getRevenue());
                    if (item.getCost() != null) sumCost = sumCost.add(item.getCost());
                }
                orderReport.setTotalRevenue(sumRev);
                orderReport.setTotalCost(sumCost);
                orderReport.calculateProfit();
                orderReportRepository.save(orderReport);
            }

            return ProductReportResponse.fromEntity(saved, fetchProduct(saved.getProductId()));
        }

        if (productId == null) {
            List<ProductResponseDto> products = productServiceClient.getAllProducts();
            if (products.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không có sản phẩm để tạo báo cáo");
            }
            productId = products.get(0).getId();
        }

        ProductResponseDto product = productServiceClient.getProductById(productId);
        if (product == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm ID: " + productId);
        }

        OrderReport orderReport = null;
        if (orderReportId != null) {
            orderReport = orderReportRepository.findById(orderReportId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy báo cáo đơn hàng ID: " + orderReportId));
        }

        int totalSold = 0;
        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;

        for (OrderResponseDto order : orderServiceClient.getAllOrders()) {
            if (!"completed".equalsIgnoreCase(order.getStatus())) continue;
            if (orderReport != null && !Objects.equals(order.getId(), orderReport.getOrderId())) continue;
            if (order.getItems() == null) continue;

            for (OrderItemResponseDto item : order.getItems()) {
                if (!Objects.equals(item.getProductId(), productId)) continue;
                int qty = item.getQuantity() != null ? item.getQuantity() : 0;
                BigDecimal price = item.getUnitPrice() != null ? item.getUnitPrice() : product.getPrice();
                BigDecimal rev = item.getTotalPrice() != null ? item.getTotalPrice() : price.multiply(BigDecimal.valueOf(qty));
                totalSold += qty;
                totalRevenue = totalRevenue.add(rev);
                totalCost = totalCost.add(rev);
            }
        }

        ProductReport pr = new ProductReport();
        pr.setOrderReport(orderReport);
        pr.setProductId(productId);
        pr.setTotalSold(totalSold);
        pr.setRevenue(totalRevenue);
        pr.setCost(totalCost);
        pr.calculateProfit();

        return ProductReportResponse.fromEntity(productReportRepository.save(pr), product);
    }

    public void deleteProductReport(Long id) {
        productReportRepository.delete(findEntityById(id));
    }

    private ProductReport findEntityById(Long id) {
        return productReportRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy báo cáo sản phẩm ID: " + id));
    }

    private Map<Long, ProductResponseDto> fetchProductsMap() {
        try {
            return productServiceClient.getAllProducts().stream()
                    .collect(Collectors.toMap(ProductResponseDto::getId, p -> p, (a, b) -> a));
        } catch (Exception ignored) {
            return Collections.emptyMap();
        }
    }

    private ProductResponseDto fetchProduct(Long productId) {
        try {
            return productServiceClient.getProductById(productId);
        } catch (Exception ignored) {
            return null;
        }
    }
}
