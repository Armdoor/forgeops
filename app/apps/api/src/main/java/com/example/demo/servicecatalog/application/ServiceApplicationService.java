package com.example.demo.servicecatalog.application;

import com.example.demo.servicecatalog.api.CreateServiceRequest;
import com.example.demo.servicecatalog.api.ServiceResponse;
import com.example.demo.servicecatalog.domain.ServiceMapper;
import com.example.demo.servicecatalog.persistence.ServiceEntity;
import com.example.demo.servicecatalog.persistence.ServiceRepository;
import com.example.demo.tenancy.OrganizationEntity;
import com.example.demo.tenancy.OrganizationRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ServiceApplicationService {

    private final ServiceRepository serviceRepository;
    private final OrganizationRepository organizationRepository;

    public ServiceApplicationService(
            ServiceRepository serviceRepository,
            OrganizationRepository organizationRepository
    ) {
        this.serviceRepository = serviceRepository;
        this.organizationRepository = organizationRepository;
    }

    public ServiceResponse create(CreateServiceRequest request, UUID organizationId) {
        OrganizationEntity organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ServiceNotFoundException(organizationId));

        ServiceEntity entity = ServiceMapper.toEntity(request, organization);
        return ServiceMapper.toResponse(serviceRepository.save(entity));
    }

    public List<ServiceResponse> findAll(UUID organizationId) {
        return serviceRepository.findByOrganization_Id(organizationId)
                .stream()
                .map(ServiceMapper::toResponse)
                .toList();
    }

    public ServiceResponse findById(UUID id, UUID organizationId) {
        ServiceEntity entity = serviceRepository.findByIdAndOrganization_Id(id, organizationId)
                .orElseThrow(() -> new ServiceNotFoundException(id));

        return ServiceMapper.toResponse(entity);
    }
}