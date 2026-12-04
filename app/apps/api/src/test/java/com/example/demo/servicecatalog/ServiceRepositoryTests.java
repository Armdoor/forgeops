package com.example.demo.servicecatalog;

import com.example.demo.servicecatalog.persistence.ServiceEntity;
import com.example.demo.servicecatalog.persistence.ServiceRepository;
import com.example.demo.tenancy.OrganizationEntity;
import com.example.demo.tenancy.OrganizationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ServiceRepositoryTests {

    @Autowired
    private ServiceRepository serviceRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    private UUID savedId;

    @AfterEach
    void cleanUp() {
        if (savedId != null) {
            serviceRepository.deleteById(savedId);
        }
    }

    @Test
    void persistsAndReadsService() {
        OrganizationEntity organization = organizationRepository
                .findBySlugIgnoreCase("development")
                .orElseThrow();

        ServiceEntity entity = new ServiceEntity(
                organization,
                "Test Checkout",
                "test-checkout-" + UUID.randomUUID(),
                "Repository test",
                "development",
                "active"
        );

        ServiceEntity saved = serviceRepository.saveAndFlush(entity);
        savedId = saved.getId();

        assertThat(saved.getId()).isNotNull();
        assertThat(serviceRepository.findById(savedId)).isPresent();
    }
}
