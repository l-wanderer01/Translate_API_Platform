package com.lecture.course.dto;

import com.lecture.course.entity.ApiProduct;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CourseDto {

    // API 등록 요청
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateRequest {

        @NotBlank(message = "API 이름은 필수입니다")
        private String title;

        private String description;

        @NotNull(message = "카테고리는 필수입니다")
        private ApiProduct.Category category;

        @NotNull(message = "가격은 필수입니다")
        @PositiveOrZero(message = "가격은 0 이상이어야 합니다")
        private BigDecimal price;
    }

    // API 응답
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CourseResponse {
        private Long id;
        private String title;
        private String description;
        private ApiProduct.Category category;
        private BigDecimal price;
        private Long ownerId;
        private Integer purchaseCount;
        private ApiProduct.Status status;
        private LocalDateTime createdAt;

        public static CourseResponse from(ApiProduct apiProduct) {
            return CourseResponse.builder()
                    .id(apiProduct.getId())
                    .title(apiProduct.getTitle())
                    .description(apiProduct.getDescription())
                    .category(apiProduct.getCategory())
                    .price(apiProduct.getPrice())
                    .ownerId(apiProduct.getOwnerId())
                    .purchaseCount(apiProduct.getPurchaseCount())
                    .status(apiProduct.getStatus())
                    .createdAt(apiProduct.getCreatedAt())
                    .build();
        }
    }

    // 공통 API 응답 래퍼
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ApiResponse<T> {
        private boolean success;
        private String message;
        private T data;

        public static <T> ApiResponse<T> success(T data) {
            return ApiResponse.<T>builder()
                    .success(true)
                    .message("성공")
                    .data(data)
                    .build();
        }

        public static <T> ApiResponse<T> error(String message) {
            return ApiResponse.<T>builder()
                    .success(false)
                    .message(message)
                    .build();
        }
    }

}
