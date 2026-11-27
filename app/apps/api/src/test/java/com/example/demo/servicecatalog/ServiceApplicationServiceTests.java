package com.example.demo.servicecatalog;

import com.example.demo.servicecatalog.api.CreateServiceRequest;
import com.example.demo.servicecatalog.api.ServiceResponse;
import com.example.demo.servicecatalog.application.ServiceApplicationService;
import com.example.demo.servicecatalog.application.ServiceNotFoundException;
import com.example.demo.servicecatalog.persistence.ServiceEntity;
import com.example.demo.servicecatalog.persistence.ServiceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceApplicationServiceTests {

    @Mock
    private ServiceRepository serviceRepository;

    private ServiceApplicationService service;

    @BeforeEach
    void setUp() {
        service = new ServiceApplicationService(serviceRepository);
    }

    @Test
    void createsAndMapsService() {
        CreateServiceRequest request = new CreateServiceRequest(
                "Payments API",
                "payments-api",
                "Handles payments",
                "production",
                "active"
        );
        ServiceEntity saved = new ServiceEntity(
                "Payments API",
                "payments-api",
                "Handles payments",
                "production",
                "active"
        );

        when(serviceRepository.save(any(ServiceEntity.class))).thenReturn(saved);

        ServiceResponse response = service.create(request);

        assertThat(response.name()).isEqualTo("Payments API");
        assertThat(response.slug()).isEqualTo("payments-api");
        verify(serviceRepository).save(any(ServiceEntity.class));
    }

    @Test
    void listsServices() {
        ServiceEntity entity = new ServiceEntity(
                "Checkout",
                "checkout",
                null,
                "staging",
                "active"
        );
        when(serviceRepository.findAll()).thenReturn(List.of(entity));

        List<ServiceResponse> responses = service.findAll();

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().name()).isEqualTo("Checkout");
    }

    @Test
    void throwsWhenServiceDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(serviceRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(id))
                .isInstanceOf(ServiceNotFoundException.class)
                .hasMessageContaining(id.toString());
    }
}
