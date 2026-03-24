package com.lecture.enrollment.kafka;

import com.lecture.enrollment.service.ApiPurchaseService;
import com.lecture.enrollment.service.PaymentServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PurchaseKafkaConsumer {

    private final ApiPurchaseService apiPurchaseService;

        /**
         * payment.completed 이벤트 수신
         * -> payment.completed 이벤트의 status(COMPLETED/FAILED/CANCELLED)별 처리
         * -> 완료 시 purchase.completed 이벤트 발행
         */
    @KafkaListener(
        topics = "${kafka.topic.payment-completed}",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void handlePaymentCompleted(KafkaEvent.PaymentCompletedEvent event) {
        log.info("[Kafka Consumer] payment.completed 수신 - userId: {}, apiId: {}",
                event.getUserId(), event.getApiId());

        try {
            String status = event.getStatus();
            if (PaymentServiceClient.PAYMENT_STATUS_COMPLETED.equalsIgnoreCase(status)) {
                apiPurchaseService.activatePurchase(event.getUserId(), event.getApiId());
                log.info("[Kafka Consumer] 구매 활성화 완료 - userId: {}, apiId: {}",
                        event.getUserId(), event.getApiId());
            } else {
                apiPurchaseService.cancelPurchase(event.getUserId(), event.getApiId(), status);
                log.info("[Kafka Consumer] 구매 실패/취소 처리 - userId: {}, apiId: {}, status: {}",
                        event.getUserId(), event.getApiId(), status);
            }
        } catch (Exception e) {
            log.error("[Kafka Consumer] 구매 상태 동기화 실패 - userId: {}, apiId: {}, error: {}",
                    event.getUserId(), event.getApiId(), e.getMessage());
        }
    }
}
