package com.lecture.course.controller;

import com.lecture.course.config.SecurityConfig;
import com.lecture.course.dto.CourseDto;
import com.lecture.course.entity.ApiProduct;
import com.lecture.course.service.CourseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@WebMvcTest(CourseController.class)
@Import(SecurityConfig.class)
class CourseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CourseService courseService;

    @Test
    void 내부_api_존재_조회_엔드포인트는_정상_응답해야_한다() throws Exception {
        when(courseService.existsCourse(1L)).thenReturn(true);

        mockMvc.perform(get("/api/apis/internal/exists/1"))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));

        verify(courseService).existsCourse(1L);
    }

    @Test
    void 내부_구매_건수_증가_엔드포인트는_정상_응답해야_한다() throws Exception {
        mockMvc.perform(post("/api/apis/internal/1/purchase-count")
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(courseService).increasePurchaseCount(1L);
    }

    @Test
    void 공개_api_상세_응답_스키마는_변경되지_않아야_한다() throws Exception {
        CourseDto.CourseResponse response = CourseDto.CourseResponse.builder()
                .id(2L)
                .title("번역 API")
                .description("테스트")
                .category(ApiProduct.Category.TRANSLATION)
                .price(BigDecimal.valueOf(99000))
                .ownerId(3L)
                .purchaseCount(0)
                .status(ApiProduct.Status.ACTIVE)
                .build();
        when(courseService.getCourse(2L)).thenReturn(response);

        mockMvc.perform(get("/api/apis/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(2))
                .andExpect(jsonPath("$.data.title").value("번역 API"));

        verify(courseService).getCourse(2L);
    }
}
