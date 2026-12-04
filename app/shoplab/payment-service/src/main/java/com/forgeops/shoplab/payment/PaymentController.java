package com.forgeops.shoplab.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
public class PaymentController {
    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);
    private final AtomicBoolean unavailable = new AtomicBoolean(false);
    private final AtomicBoolean failWith500 = new AtomicBoolean(false);
    private final AtomicInteger latencyMillis = new AtomicInteger(0);
    private final AtomicInteger randomErrorPercent = new AtomicInteger(0);
    private final Random random = new Random();
    private final Environment environment;

    public PaymentController(Environment environment) {
        this.environment = environment;
    }

    @PostMapping("/payments")
    public ResponseEntity<?> pay(@RequestBody(required = false) Map<String, Object> request)
            throws InterruptedException {
        int latency = latencyMillis.get();
        if (latency > 0) {
            log.warn("payment latency fault active: {} ms", latency);
            Thread.sleep(latency);
        }

        if (unavailable.get()) {
            log.error("payment service unavailable fault active");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Payment service unavailable"));
        }

        int randomError = randomErrorPercent.get();
        if (randomError > 0 && random.nextInt(100) < randomError) {
            log.error("payment random error fault active: {} percent", randomError);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Random payment failure"));
        }

        if (failWith500.get()) {
            log.error("payment 500 fault active");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Forced payment failure"));
        }

        log.info("payment completed for order={}",
                request == null ? "unknown" : request.get("orderId"));
        return ResponseEntity.ok(Map.of(
                "status", "APPROVED",
                "orderId", request == null ? "unknown" : request.get("orderId")
        ));
    }

    @PostMapping("/payments/control")
    public Map<String, Object> control(@RequestBody Map<String, Object> request) {
        if (!java.util.Arrays.asList(environment.getActiveProfiles()).contains("local")) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Fault controls are available only in the local profile"
            );
        }
        if (request.containsKey("failWith500")) {
            failWith500.set(Boolean.parseBoolean(request.get("failWith500").toString()));
        }
        if (request.containsKey("unavailable")) {
            unavailable.set(Boolean.parseBoolean(request.get("unavailable").toString()));
        }
        if (request.containsKey("latencyMillis")) {
            latencyMillis.set(Integer.parseInt(request.get("latencyMillis").toString()));
        }
        if (request.containsKey("randomErrorPercent")) {
            randomErrorPercent.set(Integer.parseInt(request.get("randomErrorPercent").toString()));
        }

        log.warn("payment fault controls updated: failWith500={}, unavailable={}, latencyMillis={}, randomErrorPercent={}",
                failWith500.get(), unavailable.get(), latencyMillis.get(), randomErrorPercent.get());

        return Map.of(
                "failWith500", failWith500.get(),
                "unavailable", unavailable.get(),
                "latencyMillis", latencyMillis.get(),
                "randomErrorPercent", randomErrorPercent.get()
        );
    }
}
