package com.lecture.enrollment.controller;

import com.lecture.enrollment.config.SecurityConfig;
import com.lecture.enrollment.config.GlobalExceptionHandler;
import com.lecture.enrollment.dto.ApiPurchaseDto;
import com.lecture.enrollment.entity.ApiPurchase;
import com.lecture.enrollment.service.ApiPurchaseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@WebMvcTest(ApiPurchaseController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class ApiPurchaseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ApiPurchaseService apiPurchaseService;

    @Test
    void 내부_구매_이력_조회_엔드포인트는_정상_응답해야_한다() throws Exception {
        ApiPurchaseDto.ApiPurchaseHistoryResponse response =
                ApiPurchaseDto.ApiPurchaseHistoryResponse.builder()
                        .userId(1L)
                        .activeApiIds(List.of(100L, 200L))
                        .build();
        when(apiPurchaseService.getPurchaseHistory(1L)).thenReturn(response);

        mockMvc.perform(get("/api/purchases/internal/history/1"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"userId\":1,\"activeApiIds\":[100,200]}"));
    }

    @Test
    void 구매_생성_엔드포인트가_유효_요청을_받으면_생성됨() throws Exception {
        ApiPurchaseDto.ApiPurchaseResponse response = ApiPurchaseDto.ApiPurchaseResponse.builder()
                .id(10L)
                .userId(1L)
                .apiId(100L)
                .status(ApiPurchase.Status.PENDING)
                .build();
        when(apiPurchaseService.purchase(1L, 100L)).thenReturn(response);

        mockMvc.perform(post("/api/purchases")
                        .header("X-User-Id", 1)
                        .contentType("application/json")
                        .content("{\"apiId\":100}"))
                .andExpect(status().isCreated());

        verify(apiPurchaseService).purchase(1L, 100L);
    }

    @Test
    void 결제_실패면_구매_응답이_CANCELLED로_표시되어야_한다() throws Exception {
        ApiPurchaseDto.ApiPurchaseResponse response = ApiPurchaseDto.ApiPurchaseResponse.builder()
                .id(11L)
                .userId(1L)
                .apiId(100L)
                .status(ApiPurchase.Status.CANCELLED)
                .build();
        when(apiPurchaseService.purchase(1L, 100L)).thenReturn(response);

        mockMvc.perform(post("/api/purchases")
                        .header("X-User-Id", 1)
                        .contentType("application/json")
                        .content("{\"apiId\":100}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    @Test
    void 이미_구매한_API면_400_응답이_반환되어야_한다() throws Exception {
        when(apiPurchaseService.purchase(any(Long.class), any(Long.class)))
                .thenThrow(new IllegalArgumentException("이미 구매한 API입니다"));

        mockMvc.perform(post("/api/purchases")
                        .header("X-User-Id", 1)
                        .contentType("application/json")
                        .content("{\"apiId\":100}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("이미 구매한 API입니다"));
    }

    @Test
    void 존재하지_않는_API면_400_응답이_반환되어야_한다() throws Exception {
        when(apiPurchaseService.purchase(any(Long.class), any(Long.class)))
                .thenThrow(new IllegalArgumentException("존재하지 않는 API입니다: 100"));

        mockMvc.perform(post("/api/purchases")
                        .header("X-User-Id", 1)
                        .contentType("application/json")
                        .content("{\"apiId\":100}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("존재하지 않는 API입니다: 100"));
    }
}
