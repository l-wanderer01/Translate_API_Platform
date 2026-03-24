package com.lecture.course.service;

import com.lecture.course.dto.CourseDto;
import com.lecture.course.entity.ApiProduct;
import com.lecture.course.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;

    /**
     * API 등록 (공급자만 가능 - SecurityConfig에서 role 검증)
     */
    @Transactional
    public CourseDto.CourseResponse createCourse(CourseDto.CreateRequest request, Long instructorId) {
        ApiProduct apiProduct = ApiProduct.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .category(request.getCategory())
                .price(request.getPrice())
                .ownerId(instructorId)
                .build();

        return CourseDto.CourseResponse.from(courseRepository.save(apiProduct));
    }

    /**
     * API 단건 조회
     */
    public CourseDto.CourseResponse getCourse(Long id) {
        ApiProduct apiProduct = findCourseById(id);
        return CourseDto.CourseResponse.from(apiProduct);
    }

    /**
     * 전체 활성 API 목록 조회
     */
    public List<CourseDto.CourseResponse> getAllCourses() {
        return courseRepository.findByStatus(ApiProduct.Status.ACTIVE).stream()
                .map(CourseDto.CourseResponse::from)
                .collect(Collectors.toList());
    }

    /**
     * 카테고리별 API 조회
     */
    public List<CourseDto.CourseResponse> getCoursesByCategory(ApiProduct.Category category) {
        return courseRepository.findByCategoryAndStatus(category, ApiProduct.Status.ACTIVE).stream()
                .map(CourseDto.CourseResponse::from)
                .collect(Collectors.toList());
    }

    /**
     * API 존재 여부 확인 (Enrollment Service → Course Service REST 호출용)
     */
    public boolean existsCourse(Long id) {
        return courseRepository.existsById(id);
    }

    /**
     * API 구매 건수 증가 (Purchase Service 구매 활성화 시 호출)
     */
    @Transactional
    public void increasePurchaseCount(Long apiId) {
        ApiProduct apiProduct = findCourseById(apiId);
        apiProduct.increasePurchaseCount();
    }

    private ApiProduct findCourseById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("API를 찾을 수 없습니다: " + id));
    }
}
