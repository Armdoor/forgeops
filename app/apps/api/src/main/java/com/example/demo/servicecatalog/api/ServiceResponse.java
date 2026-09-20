package com.example.demo.servicecatalog.api;

import java.time.Instant;
import java.util.UUID;
public record ServiceResponse(
    UUID id,
    String name,
    String slug,
    String description,
    String environment,
    String status,
    Instant createdAt,
    Instant updatedAt
) {
    
}
