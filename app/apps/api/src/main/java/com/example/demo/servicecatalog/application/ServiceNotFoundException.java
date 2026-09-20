package com.example.demo.servicecatalog.application;

import java.util.UUID;

public class ServiceNotFoundException extends RuntimeException {

    public ServiceNotFoundException(UUID id) {
        super("Service not found: " + id);
    }
}