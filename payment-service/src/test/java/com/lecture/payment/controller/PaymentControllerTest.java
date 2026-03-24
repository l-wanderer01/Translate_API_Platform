package com.lecture.payment.controller;

import com.lecture.payment.config.SecurityConfig;
import com.lecture.payment.dto.PaymentDto;
import com.lecture.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@WebMvcTest(PaymentController.class)
@Import(SecurityConfig.class)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PaymentService paymentService;

    @Test
    void 내부_결제_요청_엔드포인트는_정상_응답해야_한다() throws Exception {
        PaymentDto.InternalPaymentResult result = PaymentDto.InternalPaymentResult.builder()
                .paymentId(10L)
                .status("COMPLETED")
                .build();

        when(paymentService.processInternalPayment(any(PaymentDto.InternalPaymentRequest.class)))
                .thenReturn(result);

        mockMvc.perform(post("/api/payments/internal/request")
                        .contentType("application/json")
                        .content("""
                                {"userId":1,"apiId":100,"amount":99000}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"paymentId\":10,\"status\":\"COMPLETED\"}"));
    }

    @Test
    void 사용자_결제_단건_조회는_정상_응답해야_한다() throws Exception {
        PaymentDto.PaymentResponse response = PaymentDto.PaymentResponse.builder()
                .paymentId(10L)
                .userId(1L)
                .apiId(100L)
                .amount(BigDecimal.valueOf(99000))
                .status(com.lecture.payment.entity.Payment.Status.COMPLETED)
                .build();
        when(paymentService.getPayment(10L)).thenReturn(response);

        mockMvc.perform(get("/api/payments/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentId").value(10))
                .andExpect(jsonPath("$.data.apiId").value(100))
                .andExpect(jsonPath("$.data.userId").value(1));

        verify(paymentService).getPayment(10L);
    }
}
