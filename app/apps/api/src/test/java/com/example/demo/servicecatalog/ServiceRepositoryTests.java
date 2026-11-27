package com.example.demo.servicecatalog;

import com.example.demo.servicecatalog.persistence.ServiceEntity;
import com.example.demo.servicecatalog.persistence.ServiceRepository;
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

    private UUID savedId;

    @AfterEach
    void cleanUp() {
        if (savedId != null) {
            serviceRepository.deleteById(savedId);
        }
    }

    @Test
    void persistsAndReadsService() {
        ServiceEntity entity = new ServiceEntity(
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
