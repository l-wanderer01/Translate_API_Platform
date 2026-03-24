package com.lecture.enrollment.repository;

import com.lecture.enrollment.entity.ApiPurchase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApiPurchaseRepository extends JpaRepository<ApiPurchase, Long> {

    List<ApiPurchase> findByUserId(Long userId);

    List<ApiPurchase> findByUserIdAndStatus(Long userId, ApiPurchase.Status status);

    Optional<ApiPurchase> findByUserIdAndApiId(Long userId, Long apiId);

    boolean existsByUserIdAndApiId(Long userId, Long apiId);

    List<ApiPurchase> findByUserIdAndStatusIn(Long userId, List<ApiPurchase.Status> statuses);
}
