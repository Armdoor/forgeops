package com.example.demo.servicecatalog.api;

import com.example.demo.servicecatalog.application.ServiceApplicationService;
import jakarta.validation.Valid;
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
    public ResponseEntity<ServiceResponse> create(
            @Valid @RequestBody CreateServiceRequest request
    ) {
        ServiceResponse response = serviceApplicationService.create(request);

        return ResponseEntity
                .created(URI.create("/api/services/" + response.id()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<ServiceResponse>> findAll() {
        return ResponseEntity.ok(serviceApplicationService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ServiceResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(serviceApplicationService.findById(id));
    }
}