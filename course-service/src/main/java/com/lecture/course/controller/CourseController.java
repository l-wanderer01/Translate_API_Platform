package com.lecture.course.controller;

import com.lecture.course.dto.CourseDto;
import com.lecture.course.entity.ApiProduct;
import com.lecture.course.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/apis")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    /**
     * POST /apis - API 상품 등록 (공급자/등록자만)
     * Gateway에서 전달한 X-User-Id 헤더로 등록자 ID 추출
     */
    @PostMapping
    public ResponseEntity<CourseDto.ApiResponse<CourseDto.CourseResponse>> createCourse(
            @Valid @RequestBody CourseDto.CreateRequest request,
            @RequestHeader("X-User-Id") Long instructorId) {

        CourseDto.CourseResponse response = courseService.createCourse(request, instructorId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CourseDto.ApiResponse.success(response));
    }

    /**
     * GET /apis - 전체 API 상품 목록
     */
    @GetMapping
    public ResponseEntity<CourseDto.ApiResponse<List<CourseDto.CourseResponse>>> getAllCourses() {
        return ResponseEntity.ok(CourseDto.ApiResponse.success(courseService.getAllCourses()));
    }

    /**
     * GET /apis/{id} - API 상품 상세
     */
    @GetMapping("/{id}")
    public ResponseEntity<CourseDto.ApiResponse<CourseDto.CourseResponse>> getCourse(
            @PathVariable Long id) {
        return ResponseEntity.ok(CourseDto.ApiResponse.success(courseService.getCourse(id)));
    }

    /**
     * GET /apis/category/{category} - 카테고리별 API 목록
     */
    @GetMapping("/category/{category}")
    public ResponseEntity<CourseDto.ApiResponse<List<CourseDto.CourseResponse>>> getCoursesByCategory(
            @PathVariable ApiProduct.Category category) {
        return ResponseEntity.ok(
                CourseDto.ApiResponse.success(courseService.getCoursesByCategory(category)));
    }

    /**
     * GET /apis/internal/exists/{id} - API 존재 여부 (Purchase Service 호출)
     */
    @GetMapping("/internal/exists/{id}")
    public ResponseEntity<Boolean> existsCourse(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.existsCourse(id));
    }

    /**
     * POST /apis/internal/{id}/purchase-count - 구매 건수 증가 (Purchase Service 호출)
     */
    @PostMapping("/internal/{id}/purchase-count")
    public ResponseEntity<Void> increasePurchaseCount(@PathVariable Long id) {
        courseService.increasePurchaseCount(id);
        return ResponseEntity.ok().build();
    }

}
