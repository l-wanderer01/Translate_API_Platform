package com.lecture.enrollment.service;

import com.lecture.enrollment.dto.ApiPurchaseDto;
import com.lecture.enrollment.entity.ApiPurchase;
import com.lecture.enrollment.kafka.PurchaseKafkaProducer;
import com.lecture.enrollment.kafka.KafkaEvent;
import com.lecture.enrollment.repository.ApiPurchaseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApiPurchaseServiceTest {

    @Mock
    private ApiPurchaseRepository apiPurchaseRepository;

    @Mock
    private CourseServiceClient courseServiceClient;

    @Mock
    private PaymentServiceClient paymentServiceClient;

    @Mock
    private PurchaseKafkaProducer kafkaProducer;

    @InjectMocks
    private ApiPurchaseService apiPurchaseService;

    @BeforeEach
    void setUp() {
        reset(apiPurchaseRepository, courseServiceClient, paymentServiceClient, kafkaProducer);
    }

    @Test
    void 구매_요청시_기존_API_존재하고_중복이_아니면_저장_결제요청_성공() {
        // Given
        Long userId = 1L;
        Long apiId = 100L;
        ApiPurchase saved = ApiPurchase.builder()
                .id(10L)
                .userId(userId)
                .apiId(apiId)
                .build();

        when(courseServiceClient.existsApi(apiId)).thenReturn(true);
        when(apiPurchaseRepository.existsByUserIdAndApiId(userId, apiId)).thenReturn(false);
        when(apiPurchaseRepository.save(any(ApiPurchase.class))).thenReturn(saved);
        when(paymentServiceClient.requestPayment(anyLong(), anyLong(), any(BigDecimal.class)))
                .thenReturn(new PaymentServiceClient.PaymentResult(null, PaymentServiceClient.PAYMENT_STATUS_COMPLETED));

        // When
        ApiPurchaseDto.ApiPurchaseResponse response = apiPurchaseService.purchase(userId, apiId);

        // Then
        assertThat(response)
                .extracting(ApiPurchaseDto.ApiPurchaseResponse::getId,
                        ApiPurchaseDto.ApiPurchaseResponse::getUserId,
                        ApiPurchaseDto.ApiPurchaseResponse::getApiId)
                .containsExactly(10L, userId, apiId);
        verify(apiPurchaseRepository).existsByUserIdAndApiId(userId, apiId);
        verify(apiPurchaseRepository).save(any(ApiPurchase.class));
        verify(paymentServiceClient).requestPayment(userId, apiId, BigDecimal.valueOf(99000));
        assertThat(response.getStatus()).isEqualTo(ApiPurchase.Status.PENDING);
    }

    @Test
    void 구매_요청시_결제실패면_즉시_Cancelled_반환() {
        // Given
        Long userId = 1L;
        Long apiId = 100L;
        ApiPurchase saved = ApiPurchase.builder()
                .id(10L)
                .userId(userId)
                .apiId(apiId)
                .build();

        when(courseServiceClient.existsApi(apiId)).thenReturn(true);
        when(apiPurchaseRepository.existsByUserIdAndApiId(userId, apiId)).thenReturn(false);
        when(apiPurchaseRepository.save(any(ApiPurchase.class))).thenReturn(saved);
        when(paymentServiceClient.requestPayment(anyLong(), anyLong(), any(BigDecimal.class)))
                .thenReturn(new PaymentServiceClient.PaymentResult(null, PaymentServiceClient.PAYMENT_STATUS_FAILED));

        // When
        ApiPurchaseDto.ApiPurchaseResponse response = apiPurchaseService.purchase(userId, apiId);

        // Then
        assertThat(response.getStatus()).isEqualTo(ApiPurchase.Status.CANCELLED);
        verify(kafkaProducer, never()).publishPurchaseCompleted(any());
    }

    @Test
    void 구매_요청시_API_미존재면_예외() {
        Long userId = 1L;
        Long apiId = 100L;
        when(courseServiceClient.existsApi(apiId)).thenReturn(false);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> apiPurchaseService.purchase(userId, apiId));

        assertEquals("존재하지 않는 API입니다: " + apiId, ex.getMessage());
        verify(apiPurchaseRepository, never()).existsByUserIdAndApiId(anyLong(), anyLong());
        verify(apiPurchaseRepository, never()).save(any(ApiPurchase.class));
        verify(paymentServiceClient, never()).requestPayment(anyLong(), anyLong(), any(BigDecimal.class));
    }

    @Test
    void 구매_요청시_이미_구매한_API면_예외() {
        Long userId = 1L;
        Long apiId = 100L;
        when(courseServiceClient.existsApi(apiId)).thenReturn(true);
        when(apiPurchaseRepository.existsByUserIdAndApiId(userId, apiId)).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> apiPurchaseService.purchase(userId, apiId));

        assertEquals("이미 구매한 API입니다", ex.getMessage());
        verify(apiPurchaseRepository, never()).save(any(ApiPurchase.class));
        verify(paymentServiceClient, never()).requestPayment(anyLong(), anyLong(), any(BigDecimal.class));
    }

    @Test
    void 결제완료_이벤트_수신시_구매_활성화() {
        Long userId = 1L;
        Long apiId = 100L;
        ApiPurchase pending = ApiPurchase.builder()
                .id(10L)
                .userId(userId)
                .apiId(apiId)
                .build();

        when(apiPurchaseRepository.findByUserIdAndApiId(userId, apiId)).thenReturn(Optional.of(pending));

        apiPurchaseService.activatePurchase(userId, apiId);

        assertEquals(ApiPurchase.Status.ACTIVE, pending.getStatus());
        verify(courseServiceClient).increasePurchaseCount(apiId);
        verify(kafkaProducer).publishPurchaseCompleted(any(KafkaEvent.PurchaseCompletedEvent.class));

        ArgumentCaptor<KafkaEvent.PurchaseCompletedEvent> captor =
                ArgumentCaptor.forClass(KafkaEvent.PurchaseCompletedEvent.class);
        verify(kafkaProducer).publishPurchaseCompleted(captor.capture());
        assertEquals(10L, captor.getValue().getPurchaseId());
        assertEquals(userId, captor.getValue().getUserId());
        assertEquals(apiId, captor.getValue().getApiId());
    }

    @Test
    void 등록된_API_구매_요청부터_결제완료_구매활성화_흐름_검증() {
        Long userId = 2L;
        Long apiId = 200L;

        when(courseServiceClient.existsApi(apiId)).thenReturn(true);
        when(apiPurchaseRepository.existsByUserIdAndApiId(userId, apiId)).thenReturn(false);

        ApiPurchase saved = ApiPurchase.builder()
                .id(20L)
                .userId(userId)
                .apiId(apiId)
                .build();
        when(apiPurchaseRepository.save(any(ApiPurchase.class))).thenReturn(saved);
        when(paymentServiceClient.requestPayment(anyLong(), anyLong(), any(BigDecimal.class)))
                .thenReturn(new PaymentServiceClient.PaymentResult(null, PaymentServiceClient.PAYMENT_STATUS_COMPLETED));

        ApiPurchaseDto.ApiPurchaseResponse created = apiPurchaseService.purchase(userId, apiId);
        assertThat(created.getStatus()).isEqualTo(ApiPurchase.Status.PENDING);
        assertThat(created.getId()).isEqualTo(20L);

        when(apiPurchaseRepository.findByUserIdAndApiId(userId, apiId)).thenReturn(Optional.of(saved));
        apiPurchaseService.activatePurchase(userId, apiId);

        assertThat(saved.getStatus()).isEqualTo(ApiPurchase.Status.ACTIVE);
        verify(courseServiceClient).increasePurchaseCount(apiId);
        verify(kafkaProducer).publishPurchaseCompleted(any());
    }
}
