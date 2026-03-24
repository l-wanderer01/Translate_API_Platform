package com.lecture.enrollment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Slf4j
@Component
@RequiredArgsConstructor
public class CourseServiceClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${service.course-service.url}")
    private String courseServiceUrl;

    /**
     * Course Service: API 존재 여부 확인 (동기 REST)
     */
    public boolean existsApi(Long apiId) {
        try {
            Boolean exists = webClientBuilder.build()
                    .get()
                    .uri(buildCourseUri("/api/apis/internal/exists/{id}", apiId))
                    .retrieve()
                    .bodyToMono(Boolean.class)
                    .block();
            return Boolean.TRUE.equals(exists);
        } catch (Exception e) {
            log.error("[CourseServiceClient] API 존재 확인 실패 - apiId: {}, error: {}",
                    apiId, e.getMessage());
            throw new RuntimeException("Course Service 연결 실패");
        }
    }

    /**
     * Course Service: 구매 수 증가 (구매 활성화 시 호출)
     */
    public void increasePurchaseCount(Long apiId) {
        try {
            webClientBuilder.build()
                    .post()
                    .uri(buildCourseUri("/api/apis/internal/{id}/purchase-count", apiId))
                    .retrieve()
                    .toBodilessEntity()
                    .block();
            log.info("[CourseServiceClient] 구매 건수 증가 완료 - apiId: {}", apiId);
        } catch (Exception e) {
            log.error("[CourseServiceClient] 구매 건수 증가 실패 - apiId: {}, error: {}",
                    apiId, e.getMessage());
        }
    }

    private URI buildCourseUri(String pathTemplate, Object... uriVariables) {
        return UriComponentsBuilder.fromUriString(courseServiceUrl)
                .path(pathTemplate)
                .buildAndExpand(uriVariables)
                .toUri();
    }
}
