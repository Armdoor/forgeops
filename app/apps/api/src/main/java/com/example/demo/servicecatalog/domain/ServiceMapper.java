package com.example.demo.servicecatalog.domain;

import com.example.demo.servicecatalog.api.CreateServiceRequest;
import com.example.demo.servicecatalog.api.ServiceResponse;
import com.example.demo.servicecatalog.persistence.ServiceEntity;
import com.example.demo.tenancy.OrganizationEntity;

public final class ServiceMapper {

    private ServiceMapper() {
    }

    public static ServiceEntity toEntity(
            CreateServiceRequest request,
            OrganizationEntity organization
    ) {
        return new ServiceEntity(
                organization,
                request.name(),
                request.slug(),
                request.description(),
                request.environment(),
                request.status()
        );
    }

    public static ServiceResponse toResponse(ServiceEntity entity) {
        return new ServiceResponse(
                entity.getId(),
                entity.getName(),
                entity.getSlug(),
                entity.getDescription(),
                entity.getEnvironment(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}