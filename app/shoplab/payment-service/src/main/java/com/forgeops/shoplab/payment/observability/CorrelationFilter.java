package com.forgeops.shoplab.payment.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class CorrelationFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(CorrelationFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String correlationId = request.getHeader("X-Correlation-ID");
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        MDC.put("correlationId", correlationId);
        MDC.put("serviceName", "shoplab-payment-service");
        MDC.put("environment", System.getenv().getOrDefault("ENVIRONMENT", "local"));
        MDC.put("route", request.getMethod() + " " + request.getRequestURI());
        response.setHeader("X-Correlation-ID", correlationId);

        try {
            chain.doFilter(request, response);
            log.info("request completed status={} correlationId={} route={}",
                    response.getStatus(), correlationId, request.getRequestURI());
        } finally {
            MDC.clear();
        }
    }
}
