package com.soa.report.repository;

import com.soa.report.entity.ProductReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductReportRepository extends JpaRepository<ProductReport, Long> {

    List<ProductReport> findByProductId(Long productId);

    List<ProductReport> findByOrderReportId(Long orderReportId);
}
