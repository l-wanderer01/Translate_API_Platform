package com.lecture.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * JWT 토큰의 클레임 정보를 하위 서비스로 전달하는 글로벌 필터
 * - X-User-Id, X-User-Email, X-User-Role 헤더 추가
 * - 각 서비스는 이 헤더를 통해 인증된 사용자 정보 사용
 */
@Slf4j
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_USER_EMAIL = "X-User-Email";
    private static final String HEADER_USER_ROLE = "X-User-Role";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return ReactiveSecurityContextHolder.getContext()
            .flatMap(context -> {
                if (context.getAuthentication() instanceof JwtAuthenticationToken jwtAuth) {
                    Jwt jwt = jwtAuth.getToken();

                    String userId = resolveUserId(jwt);
                    String email = resolveEmail(jwt);
                    String role = resolveRole(jwt);

                    log.debug("JWT Filter - userId: {}, email: {}, role: {}", userId, email, role);

                    ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                        .headers(headers -> {
                            headers.remove(HEADER_USER_ID);
                            headers.remove(HEADER_USER_EMAIL);
                            headers.remove(HEADER_USER_ROLE);

                            headers.add(HEADER_USER_ID, userId != null ? userId : "");
                            headers.add(HEADER_USER_EMAIL, email != null ? email : "");
                            headers.add(HEADER_USER_ROLE, role != null ? role : "");
                        })
                        .build();

                    return chain.filter(exchange.mutate().request(mutatedRequest).build());
                }
                return chain.filter(exchange);
            })
            .switchIfEmpty(chain.filter(exchange));
    }

    @Override
    public int getOrder() {
        return -1; // 높은 우선순위
    }

    private String resolveUserId(Jwt jwt) {
        String sub = jwt.getSubject();
        if (sub != null && !sub.isBlank()) {
            return sub;
        }
        String userId = jwt.getClaimAsString("user_id");
        return (userId != null && !userId.isBlank()) ? userId : "";
    }

    private String resolveEmail(Jwt jwt) {
        String email = jwt.getClaimAsString("email");
        if (email != null && !email.isBlank()) {
            return email;
        }
        String preferred = jwt.getClaimAsString("preferred_username");
        return (preferred != null && !preferred.isBlank()) ? preferred : "";
    }

    private String resolveRole(Jwt jwt) {
        String role = jwt.getClaimAsString("role");
        if (role != null && !role.isBlank()) {
            return role;
        }

        Object authorities = jwt.getClaims().get("authorities");
        if (authorities instanceof String authority && !authority.isBlank()) {
            return authority;
        }
        if (authorities instanceof Iterable<?> authorityList) {
            return authorityList.iterator().hasNext()
                    ? String.valueOf(authorityList.iterator().next())
                    : "";
        }

        Object roles = jwt.getClaims().get("roles");
        if (roles instanceof String roleValue && !roleValue.isBlank()) {
            return roleValue;
        }
        if (roles instanceof Iterable<?> roleList) {
            return roleList.iterator().hasNext()
                    ? String.valueOf(roleList.iterator().next())
                    : "";
        }

        return "";
    }
}
