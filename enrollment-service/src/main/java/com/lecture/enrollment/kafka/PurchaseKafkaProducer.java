package com.lecture.enrollment.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PurchaseKafkaProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topic.purchase-completed}")
    private String purchaseCompletedTopic;

    /**
     * purchase.completed 이벤트 발행
     * → 구매 이력/통계 집계를 위한 구독 서비스에서 수신
     */
    public void publishPurchaseCompleted(KafkaEvent.PurchaseCompletedEvent event) {
        log.info("[Kafka Producer] purchase.completed 발행 - purchaseId: {}, userId: {}, apiId: {}",
                event.getPurchaseId(), event.getUserId(), event.getApiId());

        kafkaTemplate.send(purchaseCompletedTopic, String.valueOf(event.getUserId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("[Kafka Producer] purchase.completed 발행 실패: {}", ex.getMessage());
                    } else {
                        log.info("[Kafka Producer] purchase.completed 발행 성공 - offset: {}",
                                result.getRecordMetadata().offset());
                    }
                });
    }
}
