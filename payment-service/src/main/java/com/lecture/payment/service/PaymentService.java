package com.lecture.payment.service;

import com.lecture.payment.dto.PaymentDto;
import com.lecture.payment.entity.Payment;
import com.lecture.payment.kafka.PaymentKafkaProducer;
import com.lecture.payment.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentKafkaProducer kafkaProducer;

    private static final String PAYMENT_STATUS_COMPLETED = "COMPLETED";
    private static final String PAYMENT_STATUS_FAILED = "FAILED";

    /**
     * Mock 결제 실패 비율 (0.0 ~ 1.0)
     * 기본값 0.0 -> 항상 성공
     */
    @Value("${payment.mock.force-fail-rate:0.0}")
    private double mockFailRate;

    /**
     * 내부 결제 요청 (Purchase Service → Payment Service REST 호출)
     * 실습 환경에서는 PG 연동 없이 Mock 로직으로 처리
     *
     * 처리 흐름:
     * 1. Payment 생성 (PENDING)
     * 2. PG 결제 처리 (실습: UUID 트랜잭션 ID 발급으로 대체)
     * 3. Payment 상태 → COMPLETED
     * 4. payment.completed 이벤트 발행 → Kafka
     */
    @Transactional
    public PaymentDto.InternalPaymentResult processInternalPayment(
            PaymentDto.InternalPaymentRequest request) {

        log.info("[PaymentService] 결제 요청 - userId: {}, apiId: {}, amount: {}",
                request.getUserId(), request.getApiId(), request.getAmount());

        // 1. Payment 생성 (PENDING)
        Payment payment = paymentRepository.save(
                Payment.builder()
                        .userId(request.getUserId())
                        .apiId(request.getApiId())
                        .amount(request.getAmount())
                        .build()
        );

        try {
            String mockedStatus = resolveMockPaymentStatus();

            // 2. PG 결제 처리 (실습: UUID로 대체 + Mock 정책 적용)
            String transactionId = UUID.randomUUID().toString();

            // 3. Mock 결과 분기 처리
            if (PAYMENT_STATUS_COMPLETED.equals(mockedStatus)) {
                payment.complete(transactionId);
                log.info("[PaymentService] 결제 완료 - paymentId: {}, transactionId: {}, userId: {}, apiId: {}, amount: {}",
                        payment.getId(), transactionId, request.getUserId(), request.getApiId(), request.getAmount());

                // 4. payment.completed 이벤트 발행
                kafkaProducer.publishPaymentCompleted(
                        PaymentKafkaProducer.PaymentCompletedEvent.builder()
                                .paymentId(payment.getId())
                                .userId(request.getUserId())
                                .apiId(request.getApiId())
                                .status(PAYMENT_STATUS_COMPLETED)
                                .build()
                );
            } else {
                payment.fail();
                log.warn("[PaymentService] 결제 실패 - paymentId: {}, userId: {}, apiId: {}, amount: {}",
                        payment.getId(), request.getUserId(), request.getApiId(), request.getAmount());
            }

            return PaymentDto.InternalPaymentResult.builder()
                    .paymentId(payment.getId())
                    .status(mockedStatus)
                    .build();

        } catch (Exception e) {
            // 결제 실패 처리
            payment.fail();
            log.error("[PaymentService] 결제 실패 - paymentId: {}, error: {}",
                    payment.getId(), e.getMessage());

            return PaymentDto.InternalPaymentResult.builder()
                    .paymentId(payment.getId())
                    .status("FAILED")
                    .build();
        }
    }

    /**
     * 결제 단건 조회
     */
    public PaymentDto.PaymentResponse getPayment(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("결제 정보를 찾을 수 없습니다: " + id));
        return PaymentDto.PaymentResponse.from(payment);
    }

    /**
     * 사용자 결제 내역 조회
     */
    public List<PaymentDto.PaymentResponse> getPaymentsByUser(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(PaymentDto.PaymentResponse::from)
                .collect(Collectors.toList());
    }

    private String resolveMockPaymentStatus() {
        double boundedFailRate = Math.max(0.0, Math.min(1.0, mockFailRate));
        double sampled = ThreadLocalRandom.current().nextDouble();
        String status = sampled < boundedFailRate ? PAYMENT_STATUS_FAILED : PAYMENT_STATUS_COMPLETED;
        log.info("[PaymentService] Mock 결제 정책 - failRate: {}, sampled: {}, resolved: {}",
                boundedFailRate, sampled, status);
        return status;
    }
}
