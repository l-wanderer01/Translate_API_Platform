package com.lecture.gateway.config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.cors.reactive.CorsWebFilter;
import java.util.List;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Value("${app.security.mock-mode:true}")
    private boolean mockMode;

    private static final String[] PUBLIC_PATHS = {
            "/api/users/register",
            "/api/users/login",
            "/oauth2/**",
            "/login",
            "/login/**",
            "/logout",
            "/.well-known/**",
            "/userinfo",
            "/default-ui.css",
            "/favicon.ico",
            "/error",
            "/actuator/**",
            "/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html"
    };

    private static final String[] PUBLIC_API_PATHS = {
            "/api/apis",            // API 카탈로그 목록
            "/api/apis/*",          // API 카탈로그 상세
            "/api/apis/category/*",  // 카테고리별 공개 조회
    };

    private static final String[] INTERNAL_API_PATHS = {
            "/api/apis/internal/**",
            "/api/purchases/internal/**",
            "/api/payments/internal/**"
    };

    @Bean
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of(
                "http://localhost:3000",
                "http://localhost:8080",
                "null"
        ));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setExposedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsWebFilter(source);
    }

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        if (mockMode) {
            return http
                    .csrf(ServerHttpSecurity.CsrfSpec::disable)
                    .cors(cors -> {})
                    .authorizeExchange(exchanges -> exchanges
                            .pathMatchers(HttpMethod.OPTIONS).permitAll()
                            .pathMatchers(PUBLIC_PATHS).permitAll()
                            .pathMatchers(HttpMethod.GET, PUBLIC_API_PATHS).permitAll()
                            .anyExchange().permitAll()
                    )
                    .build();
        }

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> {})
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        .pathMatchers(PUBLIC_PATHS).permitAll()
                        .pathMatchers(HttpMethod.GET, PUBLIC_API_PATHS).permitAll()
                        .pathMatchers(INTERNAL_API_PATHS).denyAll()
                        .anyExchange().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> {})
                )
                .build();
    }
}
