package com.lecture.payment.kafka;

import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentKafkaProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topic.payment-completed}")
    private String paymentCompletedTopic;

    /**
     * payment.completed 이벤트 발행
     * → Purchase Service가 수신하여 구매 활성화
     */
    public void publishPaymentCompleted(PaymentCompletedEvent event) {
        log.info("[Kafka Producer] payment.completed 발행 - paymentId: {}, userId: {}, apiId: {}",
                event.getPaymentId(), event.getUserId(), event.getApiId());

        kafkaTemplate.send(paymentCompletedTopic, String.valueOf(event.getUserId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("[Kafka Producer] payment.completed 발행 실패: {}", ex.getMessage());
                    } else {
                        log.info("[Kafka Producer] payment.completed 발행 성공 - offset: {}",
                                result.getRecordMetadata().offset());
                    }
                });
    }

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PaymentCompletedEvent {
        private Long paymentId;
        private Long userId;
        private Long apiId;
        private String status;
    }
}
