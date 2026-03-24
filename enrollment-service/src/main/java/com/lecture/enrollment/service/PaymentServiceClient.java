package com.lecture.enrollment.service;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentServiceClient {

    public static final String PAYMENT_STATUS_COMPLETED = "COMPLETED";
    public static final String PAYMENT_STATUS_FAILED = "FAILED";
    public static final String PAYMENT_STATUS_CANCELLED = "CANCELLED";

    private final WebClient.Builder webClientBuilder;

    @Value("${service.payment-service.url}")
    private String paymentServiceUrl;

    /**
     * Payment Service: 결제 요청 (동기 REST)
     */
    public PaymentResult requestPayment(Long userId, Long apiId, BigDecimal amount) {
        try {
            PaymentRequest request = new PaymentRequest(userId, apiId, amount);

            PaymentResult result = webClientBuilder.build()
                    .post()
                    .uri(buildPaymentUri("/api/payments/internal/request"))
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(PaymentResult.class)
                    .block();

            log.info("[PaymentServiceClient] 결제 요청 완료 - userId: {}, apiId: {}, result: {}",
                    userId, apiId, result != null ? result.getStatus() : "null");
            return result;
        } catch (Exception e) {
            log.error("[PaymentServiceClient] 결제 요청 실패 - userId: {}, apiId: {}, error: {}",
                    userId, apiId, e.getMessage());
            throw new RuntimeException("Payment Service 연결 실패");
        }
    }

    private URI buildPaymentUri(String pathTemplate, Object... uriVariables) {
        return UriComponentsBuilder.fromUriString(paymentServiceUrl)
                .path(pathTemplate)
                .buildAndExpand(uriVariables)
                .toUri();
    }

    @Getter
    @NoArgsConstructor
    static class PaymentRequest {
        private Long userId;
        private Long apiId;
        private BigDecimal amount;

        PaymentRequest(Long userId, Long apiId, BigDecimal amount) {
            this.userId = userId;
            this.apiId = apiId;
            this.amount = amount;
        }
    }

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentResult {
        private Long paymentId;
        private String status; // COMPLETED / FAILED
    }
}
