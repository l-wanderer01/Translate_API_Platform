package com.lecture.enrollment.dto;

import com.lecture.enrollment.entity.ApiPurchase;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

public class ApiPurchaseDto {

    // 구매 요청
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ApiPurchaseRequest {
        @NotNull(message = "API ID는 필수입니다")
        private Long apiId;
    }

    // 구매 응답
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ApiPurchaseResponse {
        private Long id;
        private Long userId;
        private Long apiId;
        private ApiPurchase.Status status;
        private LocalDateTime createdAt;

        public static ApiPurchaseResponse from(ApiPurchase apiPurchase) {
            return ApiPurchaseResponse.builder()
                    .id(apiPurchase.getId())
                    .userId(apiPurchase.getUserId())
                    .apiId(apiPurchase.getApiId())
                    .status(apiPurchase.getStatus())
                    .createdAt(apiPurchase.getCreatedAt())
                    .build();
        }
    }

    // 사용자 구매 이력 조회 응답
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ApiPurchaseHistoryResponse {
        private Long userId;
        private List<Long> activeApiIds;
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
