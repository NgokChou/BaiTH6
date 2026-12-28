package com.soa.order.client;

import com.soa.order.dto.ProductDto;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ProductServiceClient {

    private final RestClient restClient;
    private final String baseUrl;

    public ProductServiceClient(
            RestClient.Builder builder,
            @Value("${product.service.url:http://localhost:8081}") String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.restClient = builder.baseUrl(this.baseUrl).build();
    }

    public ProductDto getProductById(Long productId) {
        try {
            return restClient.get()
                    .uri("/products/{id}", productId)
                    .headers(this::forwardAuthHeader)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                        if (res.getStatusCode().value() == 404) {
                            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                                    "Không tìm thấy sản phẩm ID " + productId + " trong Product Service");
                        }
                        if (res.getStatusCode().value() == 401) {
                            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                                    "Không thể xác thực với Product Service");
                        }
                        throw new ResponseStatusException(res.getStatusCode(),
                                "Lỗi từ Product Service: " + res.getStatusText());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                                "Lỗi máy chủ Product Service");
                    })
                    .body(ProductDto.class);
        } catch (ResponseStatusException rse) {
            throw rse;
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Không thể kết nối Product Service tại " + baseUrl);
        }
    }

    private void forwardAuthHeader(HttpHeaders headers) {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest request = attrs.getRequest();
            String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (auth != null && !auth.isBlank()) {
                headers.set(HttpHeaders.AUTHORIZATION, auth);
            }
        }
    }
}
