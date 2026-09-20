package com.example.demo.servicecatalog.api;
import jakarta.validation.constraints.NotBlank;

public record CreateServiceRequest(
    @NotBlank String name,
    @NotBlank String slug,
    String description,
    String environment,
    String status

)
{}
