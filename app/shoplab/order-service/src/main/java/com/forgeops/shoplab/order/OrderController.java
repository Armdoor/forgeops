package com.forgeops.shoplab.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
public class OrderController {
    private static final Logger log = LoggerFactory.getLogger(OrderController.class);
    private final RestClient restClient;
    private final Environment environment;
    private final AtomicBoolean unavailable = new AtomicBoolean(false);
    private final AtomicInteger latencyMillis = new AtomicInteger(0);

    public OrderController(
            @Value("${SHOPLAB_PAYMENT_URL:http://localhost:8083}") String paymentUrl,
            Environment environment
    ) {
        restClient = RestClient.create(paymentUrl);
        this.environment = environment;
    }

    @PostMapping("/orders")
    public ResponseEntity<?> createOrder(
            @RequestBody(required = false) Map<String, Object> request,
            @RequestHeader(name = "X-Correlation-ID", required = false) String correlationId
    )
            throws InterruptedException {
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        int latency = latencyMillis.get();
        if (latency > 0) {
            log.warn("order latency fault active: {} ms", latency);
            Thread.sleep(latency);
        }

        if (unavailable.get()) {
            log.error("order unavailable fault active");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("orderId", "unknown", "status", "FAILED", "reason", "Order service unavailable"));
        }

        String orderId = UUID.randomUUID().toString();
        Map<String, Object> paymentRequest = Map.of("orderId", orderId, "amount", 49.99);

        try {
            Map<String, Object> payment = restClient.post()
                    .uri("/payments")
                    .header("X-Correlation-ID", correlationId)
                    .body(paymentRequest)
                    .retrieve()
                    .body(Map.class);

            log.info("order={} created and payment completed", orderId);
            return ResponseEntity.ok(Map.of("orderId", orderId, "status", "CONFIRMED", "payment", payment));
        } catch (Exception exception) {
            log.error("order={} failed during payment: {}", orderId, exception.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("orderId", orderId, "status", "FAILED", "reason", exception.getMessage()));
        }
    }

    @PostMapping("/orders/control")
    public Map<String, Object> control(@RequestBody Map<String, Object> request) {
        if (!java.util.Arrays.asList(environment.getActiveProfiles()).contains("local")) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Fault controls are available only in the local profile"
            );
        }
        if (request.containsKey("unavailable")) {
            unavailable.set(Boolean.parseBoolean(request.get("unavailable").toString()));
        }
        if (request.containsKey("latencyMillis")) {
            latencyMillis.set(Integer.parseInt(request.get("latencyMillis").toString()));
        }

        log.warn("order fault controls updated: unavailable={}, latencyMillis={}",
                unavailable.get(), latencyMillis.get());

        return Map.of(
                "unavailable", unavailable.get(),
                "latencyMillis", latencyMillis.get()
        );
    }
}
