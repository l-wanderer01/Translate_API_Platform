package com.lecture.enrollment.controller;

import com.lecture.enrollment.dto.ApiPurchaseDto;
import com.lecture.enrollment.service.ApiPurchaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/purchases")
@RequiredArgsConstructor
public class ApiPurchaseController {

    private final ApiPurchaseService apiPurchaseService;

    /**
     * POST /api/purchases - API 구매 신청
     * Gateway에서 X-User-Id 헤더로 사용자 ID 전달
     */
    @PostMapping
    public ResponseEntity<ApiPurchaseDto.ApiResponse<ApiPurchaseDto.ApiPurchaseResponse>> purchase(
            @Valid @RequestBody ApiPurchaseDto.ApiPurchaseRequest request,
            @RequestHeader("X-User-Id") Long userId) {

        ApiPurchaseDto.ApiPurchaseResponse response =
                apiPurchaseService.purchase(userId, request.getApiId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiPurchaseDto.ApiResponse.success(response));
    }

    /**
     * GET /api/purchases/user/{userId} - 사용자 구매 목록 조회
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiPurchaseDto.ApiResponse<List<ApiPurchaseDto.ApiPurchaseResponse>>> getPurchases(
            @PathVariable Long userId) {

        List<ApiPurchaseDto.ApiPurchaseResponse> response =
                apiPurchaseService.getPurchasesByUser(userId);
        return ResponseEntity.ok(ApiPurchaseDto.ApiResponse.success(response));
    }

    /**
     * GET /api/purchases/internal/history/{userId} - 사용자 구매 이력 조회
     */
    @GetMapping("/internal/history/{userId}")
    public ResponseEntity<ApiPurchaseDto.ApiPurchaseHistoryResponse> getPurchaseHistory(
            @PathVariable Long userId) {

        return ResponseEntity.ok(apiPurchaseService.getPurchaseHistory(userId));
    }
}
