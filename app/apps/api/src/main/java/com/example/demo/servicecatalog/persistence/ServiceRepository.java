package com.example.demo.servicecatalog.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServiceRepository extends JpaRepository<ServiceEntity, UUID> {
    List<ServiceEntity> findByOrganization_Id(UUID organizationId);

    Optional<ServiceEntity> findByIdAndOrganization_Id(UUID id, UUID organizationId);
}