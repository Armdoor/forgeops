package com.example.demo.servicecatalog;

import com.example.demo.servicecatalog.api.CreateServiceRequest;
import com.example.demo.servicecatalog.api.ServiceResponse;
import com.example.demo.servicecatalog.application.ServiceApplicationService;
import com.example.demo.servicecatalog.application.ServiceNotFoundException;
import com.example.demo.servicecatalog.persistence.ServiceEntity;
import com.example.demo.servicecatalog.persistence.ServiceRepository;
import com.example.demo.tenancy.OrganizationEntity;
import com.example.demo.tenancy.OrganizationRepository;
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

    @Mock
    private OrganizationRepository organizationRepository;

    private ServiceApplicationService service;

    @BeforeEach
    void setUp() {
        service = new ServiceApplicationService(serviceRepository, organizationRepository);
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
        UUID organizationId = UUID.randomUUID();
        OrganizationEntity organization = new OrganizationEntity(
                organizationId,
                "Payments Org",
                "payments-org"
        );
        ServiceEntity saved = new ServiceEntity(
                organization,
                "Payments API",
                "payments-api",
                "Handles payments",
                "production",
                "active"
        );

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(organization));
        when(serviceRepository.save(any(ServiceEntity.class))).thenReturn(saved);

        ServiceResponse response = service.create(request, organizationId);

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
        UUID organizationId = UUID.randomUUID();
        when(serviceRepository.findByOrganization_Id(organizationId))
                .thenReturn(List.of(entity));

        List<ServiceResponse> responses = service.findAll(organizationId);

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().name()).isEqualTo("Checkout");
    }

    @Test
    void throwsWhenServiceDoesNotExist() {
        UUID id = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        when(serviceRepository.findByIdAndOrganization_Id(id, organizationId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(id, organizationId))
                .isInstanceOf(ServiceNotFoundException.class)
                .hasMessageContaining(id.toString());
    }

    @Test
    void deniesLookupAcrossOrganizations() {
        UUID id = UUID.randomUUID();
        UUID organizationA = UUID.randomUUID();
        UUID organizationB = UUID.randomUUID();

        when(serviceRepository.findByIdAndOrganization_Id(id, organizationB))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(id, organizationB))
                .isInstanceOf(ServiceNotFoundException.class);

        verify(serviceRepository).findByIdAndOrganization_Id(id, organizationB);
        assertThat(organizationA).isNotEqualTo(organizationB);
    }
}
