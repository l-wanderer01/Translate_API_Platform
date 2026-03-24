package com.lecture.enrollment.service;

import com.lecture.enrollment.dto.ApiPurchaseDto;
import com.lecture.enrollment.entity.ApiPurchase;
import com.lecture.enrollment.kafka.KafkaEvent;
import com.lecture.enrollment.kafka.PurchaseKafkaProducer;
import com.lecture.enrollment.repository.ApiPurchaseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ApiPurchaseService {

    private final ApiPurchaseRepository apiPurchaseRepository;
    private final CourseServiceClient courseServiceClient;
    private final PaymentServiceClient paymentServiceClient;
    private final PurchaseKafkaProducer kafkaProducer;

    /**
     * 구매 전체 흐름
     * 1. API 존재 확인 (Course Service REST)
     * 2. 중복 구매 확인
     * 3. ApiPurchase 생성 (PENDING)
     * 4. 결제 요청 (Payment Service REST)
     * 5. 결제 실패면 구매 상태를 CANCELLED로 전환
     * 6. 결제 완료 이벤트는 Kafka Consumer가 수신하여 ACTIVE 처리
     */
    @Transactional
    public ApiPurchaseDto.ApiPurchaseResponse purchase(Long userId, Long apiId) {
        if (!courseServiceClient.existsApi(apiId)) {
            throw new IllegalArgumentException("존재하지 않는 API입니다: " + apiId);
        }

        if (apiPurchaseRepository.existsByUserIdAndApiId(userId, apiId)) {
            throw new IllegalArgumentException("이미 구매한 API입니다");
        }

        ApiPurchase apiPurchase = apiPurchaseRepository.save(
                ApiPurchase.builder()
                        .userId(userId)
                        .apiId(apiId)
                        .build()
        );

        PaymentServiceClient.PaymentResult paymentResult =
                paymentServiceClient.requestPayment(userId, apiId, BigDecimal.valueOf(99000));

        if (paymentResult == null || !PaymentServiceClient.PAYMENT_STATUS_COMPLETED.equalsIgnoreCase(paymentResult.getStatus())) {
            apiPurchase.cancel();
            log.warn("[ApiPurchaseService] 결제 실패로 구매 상태 CANCELLED 전환 - purchaseId: {}, userId: {}, apiId: {}, paymentStatus: {}",
                    apiPurchase.getId(), userId, apiId,
                    paymentResult != null ? paymentResult.getStatus() : "UNKNOWN");
            return ApiPurchaseDto.ApiPurchaseResponse.from(apiPurchase);
        }

        log.info("[ApiPurchaseService] 구매 요청 생성 (결제 대기) - purchaseId: {}", apiPurchase.getId());
        return ApiPurchaseDto.ApiPurchaseResponse.from(apiPurchase);
    }

    /**
     * 구매 활성화 (Kafka: payment.completed 이벤트 수신 후 호출)
     * 1. 구매 상태 PENDING -> ACTIVE
     * 2. API 상품 판매 수 증가
     * 3. purchase.completed 이벤트 발행 (구매 상태 동기화용)
     */
    @Transactional
    public void activatePurchase(Long userId, Long apiId) {
        ApiPurchase apiPurchase = findPurchase(userId, apiId);
        if (apiPurchase.getStatus() != ApiPurchase.Status.PENDING) {
            log.warn("[ApiPurchaseService] 이미 처리된 구매 상태 - purchaseId: {}, status: {}",
                    apiPurchase.getId(), apiPurchase.getStatus());
            return;
        }

        apiPurchase.activate();

        courseServiceClient.increasePurchaseCount(apiId);

        kafkaProducer.publishPurchaseCompleted(
                KafkaEvent.PurchaseCompletedEvent.builder()
                        .purchaseId(apiPurchase.getId())
                        .userId(userId)
                        .apiId(apiId)
                        .build()
        );

        log.info("[ApiPurchaseService] 구매 활성화 완료 - purchaseId: {}", apiPurchase.getId());
    }

    /**
     * 구매 취소 처리 (Kafka: payment.completed 이벤트 수신 후 호출)
     * 1. 구매 상태 PENDING -> CANCELLED
     * 2. 실패/취소 상태 로그 기록
     */
    @Transactional
    public void cancelPurchase(Long userId, Long apiId, String paymentStatus) {
        ApiPurchase apiPurchase = findPurchase(userId, apiId);
        if (apiPurchase.getStatus() == ApiPurchase.Status.CANCELLED) {
            log.info("[ApiPurchaseService] 이미 구매가 취소됨 - userId: {}, apiId: {}", userId, apiId);
            return;
        }

        apiPurchase.cancel();
        log.info("[ApiPurchaseService] 결제 실패로 구매 취소 처리 - userId: {}, apiId: {}, paymentStatus: {}",
                userId, apiId, paymentStatus);
    }

    private ApiPurchase findPurchase(Long userId, Long apiId) {
        ApiPurchase apiPurchase = apiPurchaseRepository.findByUserIdAndApiId(userId, apiId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "구매 정보를 찾을 수 없습니다 - userId: " + userId + ", apiId: " + apiId));
        return apiPurchase;
    }

    /**
     * 사용자 구매 목록 조회
     */
    public List<ApiPurchaseDto.ApiPurchaseResponse> getPurchasesByUser(Long userId) {
        return apiPurchaseRepository.findByUserId(userId).stream()
                .map(ApiPurchaseDto.ApiPurchaseResponse::from)
                .collect(Collectors.toList());
    }

    /**
     * 구매 이력 조회 응답 생성 (ACTIVE API ID 목록)
     */
    public ApiPurchaseDto.ApiPurchaseHistoryResponse getPurchaseHistory(Long userId) {
        List<Long> activeApiIds = apiPurchaseRepository
                .findByUserIdAndStatus(userId, ApiPurchase.Status.ACTIVE)
                .stream()
                .map(ApiPurchase::getApiId)
                .collect(Collectors.toList());

        return ApiPurchaseDto.ApiPurchaseHistoryResponse.builder()
                .userId(userId)
                .activeApiIds(activeApiIds)
                .build();
    }
}
