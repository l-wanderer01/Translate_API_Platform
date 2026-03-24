package com.lecture.course.service;

import com.lecture.course.dto.CourseDto;
import com.lecture.course.entity.ApiProduct;
import com.lecture.course.repository.CourseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private CourseService courseService;

    @Test
    void createCourse_shouldPersistAndReturnResponse() {
        CourseDto.CreateRequest request = CourseDto.CreateRequest.builder()
                .title("번역 API")
                .description("한영 번역 API")
                .category(ApiProduct.Category.TRANSLATION)
                .price(BigDecimal.valueOf(2500))
                .build();

        ApiProduct saved = ApiProduct.builder()
                .id(7L)
                .title(request.getTitle())
                .description(request.getDescription())
                .category(request.getCategory())
                .price(request.getPrice())
                .ownerId(3L)
                .build();

        when(courseRepository.save(any(ApiProduct.class))).thenReturn(saved);

        CourseDto.CourseResponse result = courseService.createCourse(request, 3L);

        assertThat(result.getId()).isEqualTo(7L);
        assertThat(result.getTitle()).isEqualTo("번역 API");
        assertThat(result.getOwnerId()).isEqualTo(3L);
        assertThat(result.getPurchaseCount()).isEqualTo(0);

        ArgumentCaptor<ApiProduct> captor = ArgumentCaptor.forClass(ApiProduct.class);
        verify(courseRepository).save(captor.capture());
        assertThat(captor.getValue().getOwnerId()).isEqualTo(3L);
        assertThat(captor.getValue().getCategory()).isEqualTo(ApiProduct.Category.TRANSLATION);
    }

    @Test
    void getCourse_whenMissing_shouldThrowIllegalArgumentException() {
        Long targetId = 999L;
        when(courseRepository.findById(targetId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseService.getCourse(targetId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("API를 찾을 수 없습니다: " + targetId);
    }
}
