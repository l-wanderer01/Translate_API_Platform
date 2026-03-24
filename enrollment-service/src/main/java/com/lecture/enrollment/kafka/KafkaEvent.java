package com.lecture.enrollment.kafka;

import lombok.*;

/**
 * Kafka 이벤트 메시지 DTO
 */
public class KafkaEvent {

    /**
     * Payment Service → Purchase Service
     * 결제 결과 이벤트 수신 (COMPLETED / FAILED / CANCELLED)
     */
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PaymentCompletedEvent {
        private Long paymentId;
        private Long userId;
        private Long apiId;
        private String status; // COMPLETED
    }

    /**
     * Purchase Service → 구매 상태 동기화 구독자
     * 구매 활성화 완료 이벤트 발행
     */
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PurchaseCompletedEvent {
        private Long purchaseId;
        private Long userId;
        private Long apiId;
    }
}
