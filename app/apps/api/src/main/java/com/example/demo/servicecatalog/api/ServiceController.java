package com.example.demo.servicecatalog.api;

import com.example.demo.servicecatalog.application.ServiceApplicationService;
import com.example.demo.security.JwtPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/services")
public class ServiceController {

    private final ServiceApplicationService serviceApplicationService;

    public ServiceController(ServiceApplicationService serviceApplicationService) {
        this.serviceApplicationService = serviceApplicationService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'ENGINEER')")
    public ResponseEntity<ServiceResponse> create(
            @Valid @RequestBody CreateServiceRequest request,
            @AuthenticationPrincipal JwtPrincipal principal
    ) {
        ServiceResponse response = serviceApplicationService.create(
                request,
                principal.organizationId()
        );

        return ResponseEntity
                .created(URI.create("/api/services/" + response.id()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<ServiceResponse>> findAll(
            @AuthenticationPrincipal JwtPrincipal principal
    ) {
        return ResponseEntity.ok(serviceApplicationService.findAll(
                principal.organizationId()
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ServiceResponse> findById(
            @PathVariable UUID id,
            @AuthenticationPrincipal JwtPrincipal principal
    ) {
        return ResponseEntity.ok(serviceApplicationService.findById(
                id,
                principal.organizationId()
        ));
    }
}