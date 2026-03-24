package com.lecture.course.repository;

import com.lecture.course.entity.ApiProduct;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseRepository extends JpaRepository<ApiProduct, Long> {

    // 카테고리별 API 조회
    List<ApiProduct> findByCategoryAndStatus(ApiProduct.Category category, ApiProduct.Status status);

    // 등록자(공급자)별 API 조회
    List<ApiProduct> findByOwnerId(Long ownerId);

    // 활성 API 전체 조회
    List<ApiProduct> findByStatus(ApiProduct.Status status);

}
