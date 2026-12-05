package com.forgeops.shoplab.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.UUID;

@RestController
public class CheckoutController {
    private static final Logger log = LoggerFactory.getLogger(CheckoutController.class);
    private final RestClient restClient;

    public CheckoutController(
            @Value("${SHOPLAB_ORDER_URL:http://localhost:8082}") String orderUrl
    ) {
        restClient = RestClient.create(orderUrl);
    }

    @PostMapping("/checkout")
    public ResponseEntity<?> checkout(
            @RequestBody(required = false) Map<String, Object> request,
            @RequestHeader(name = "X-Correlation-ID", required = false) String correlationId
    ) {
        try {
            if (correlationId == null || correlationId.isBlank()) {
                correlationId = UUID.randomUUID().toString();
            }

            Map<String, Object> body = request == null ? Map.of() : request;
            Map<String, Object> result = restClient.post()
                    .uri("/orders")
                    .header("X-Correlation-ID", correlationId)
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            log.info("shoplab checkout succeeded");
            return ResponseEntity.ok(result);
        } catch (Exception exception) {
            log.error("shoplab checkout failed: {}", exception.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("error", "Checkout failed", "reason", exception.getMessage()));
        }
    }
}
