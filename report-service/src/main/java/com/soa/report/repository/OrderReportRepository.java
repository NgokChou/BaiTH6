package com.soa.report.repository;

import com.soa.report.entity.OrderReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrderReportRepository extends JpaRepository<OrderReport, Long> {

    Optional<OrderReport> findByOrderId(Long orderId);

    boolean existsByOrderId(Long orderId);
}
