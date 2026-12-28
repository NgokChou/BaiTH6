package com.soa.report.client;

import com.soa.report.dto.ProductResponseDto;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;

@Component
public class ProductServiceClient {

    private final RestClient restClient;
    private final String baseUrl;
    private final String defaultJwtToken;

    public ProductServiceClient(
            RestClient.Builder restClientBuilder,
            @Value("${product.service.url:http://localhost:8081}") String baseUrl,
            @Value("${product.service.jwt-token:}") String defaultJwtToken) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.defaultJwtToken = defaultJwtToken;
        this.restClient = restClientBuilder.baseUrl(this.baseUrl).build();
    }

    public ProductResponseDto getProductById(Long productId) {
        if (productId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID sản phẩm không được để trống");
        }
        try {
            return restClient.get()
                    .uri("/products/{id}", productId)
                    .headers(this::populateHeaders)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        if (response.getStatusCode().value() == 404) {
                            throw new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Không tìm thấy sản phẩm có ID: " + productId
                            );
                        } else if (response.getStatusCode().value() == 401) {
                            throw new ResponseStatusException(
                                    HttpStatus.UNAUTHORIZED,
                                    "Không thể xác thực với Product Service (401 Unauthorized)"
                            );
                        } else {
                            throw new ResponseStatusException(
                                    response.getStatusCode(),
                                    "Lỗi từ Product Service: " + response.getStatusText()
                            );
                        }
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_GATEWAY,
                                "Lỗi máy chủ Product Service: " + response.getStatusText()
                        );
                    })
                    .body(ProductResponseDto.class);
        } catch (ResponseStatusException rse) {
            throw rse;
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Không thể kết nối đến Product Service tại " + baseUrl + ": " + ex.getMessage()
            );
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Lỗi khi gọi Product Service: " + ex.getMessage()
            );
        }
    }

    public List<ProductResponseDto> getAllProducts() {
        try {
            List<ProductResponseDto> list = restClient.get()
                    .uri("/products")
                    .headers(this::populateHeaders)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        if (response.getStatusCode().value() == 401) {
                            throw new ResponseStatusException(
                                    HttpStatus.UNAUTHORIZED,
                                    "Không thể xác thực với Product Service (401 Unauthorized)"
                            );
                        }
                        throw new ResponseStatusException(
                                response.getStatusCode(),
                                "Lỗi từ Product Service: " + response.getStatusText()
                        );
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_GATEWAY,
                                "Lỗi máy chủ Product Service: " + response.getStatusText()
                        );
                    })
                    .body(new ParameterizedTypeReference<List<ProductResponseDto>>() {});
            return list != null ? list : Collections.emptyList();
        } catch (ResponseStatusException rse) {
            throw rse;
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Không thể kết nối đến Product Service tại " + baseUrl + ": " + ex.getMessage()
            );
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Lỗi khi gọi Product Service: " + ex.getMessage()
            );
        }
    }

    private void populateHeaders(HttpHeaders headers) {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authHeader != null && !authHeader.isBlank()) {
                headers.set(HttpHeaders.AUTHORIZATION, authHeader);
                return;
            }
        }
        if (defaultJwtToken != null && !defaultJwtToken.isBlank()) {
            headers.setBearerAuth(defaultJwtToken.replace("Bearer ", "").trim());
        }
    }

    public String getBaseUrl() {
        return baseUrl;
    }
}
