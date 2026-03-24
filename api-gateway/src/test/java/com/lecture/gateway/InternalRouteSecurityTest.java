package com.lecture.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;

import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class InternalRouteSecurityTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void internal_apis_endpoint_is_not_public() {
        var exchange = webTestClient.get()
                .uri("/api/apis/internal/1")
                .exchange();

        HttpStatus status = exchange.returnResult(String.class).getStatus();
        assertThat(status).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void internal_purchases_endpoint_is_not_public() {
        var exchange = webTestClient.get()
                .uri("/api/purchases/internal/history/1")
                .exchange();

        HttpStatus status = exchange.returnResult(String.class).getStatus();
        assertThat(status).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void internal_payments_endpoint_is_not_public() {
        var exchange = webTestClient.post()
                .uri("/api/payments/internal/request")
                .exchange();

        HttpStatus status = exchange.returnResult(String.class).getStatus();
        assertThat(status).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }
}
