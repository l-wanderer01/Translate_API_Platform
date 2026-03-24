package com.lecture.payment.service;

import com.lecture.payment.dto.PaymentDto;
import com.lecture.payment.entity.Payment;
import com.lecture.payment.kafka.PaymentKafkaProducer;
import com.lecture.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentKafkaProducer kafkaProducer;

    @InjectMocks
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(paymentService, "mockFailRate", 0.0);
    }

    @Test
    void 내부결제요청시_결제성공_완료상태및_이벤트발행_확인() {
        // Given
        PaymentDto.InternalPaymentRequest request = PaymentDto.InternalPaymentRequest.builder()
                .userId(1L)
                .apiId(100L)
                .amount(BigDecimal.valueOf(99000))
                .build();

        Payment saved = Payment.builder()
                .id(10L)
                .userId(request.getUserId())
                .apiId(request.getApiId())
                .amount(request.getAmount())
                .build();

        when(paymentRepository.save(any(Payment.class))).thenReturn(saved);

        // When
        PaymentDto.InternalPaymentResult result = paymentService.processInternalPayment(request);

        // Then
        assertThat(result.getStatus()).isEqualTo("COMPLETED");
        assertThat(result.getPaymentId()).isEqualTo(10L);
        assertThat(saved.getStatus()).isEqualTo(Payment.Status.COMPLETED);
        assertThat(saved.getTransactionId()).isNotBlank();

        ArgumentCaptor<PaymentKafkaProducer.PaymentCompletedEvent> captor =
                ArgumentCaptor.forClass(PaymentKafkaProducer.PaymentCompletedEvent.class);
        verify(kafkaProducer).publishPaymentCompleted(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(1L);
        assertThat(captor.getValue().getApiId()).isEqualTo(100L);
        assertThat(captor.getValue().getStatus()).isEqualTo("COMPLETED");
    }

    @Test
    void 내부결제요청시_결제실패_이벤트발행없이_실패반환() {
        // Given
        ReflectionTestUtils.setField(paymentService, "mockFailRate", 1.0);

        PaymentDto.InternalPaymentRequest request = PaymentDto.InternalPaymentRequest.builder()
                .userId(1L)
                .apiId(100L)
                .amount(BigDecimal.valueOf(99000))
                .build();

        Payment saved = Payment.builder()
                .id(11L)
                .userId(request.getUserId())
                .apiId(request.getApiId())
                .amount(request.getAmount())
                .build();

        when(paymentRepository.save(any(Payment.class))).thenReturn(saved);

        // When
        PaymentDto.InternalPaymentResult result = paymentService.processInternalPayment(request);

        // Then
        assertThat(result.getStatus()).isEqualTo("FAILED");
        assertThat(result.getPaymentId()).isEqualTo(11L);
        assertThat(saved.getStatus()).isEqualTo(Payment.Status.FAILED);
        verify(kafkaProducer, never()).publishPaymentCompleted(any());
    }

}
