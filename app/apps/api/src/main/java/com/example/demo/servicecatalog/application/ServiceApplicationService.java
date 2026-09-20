package com.example.demo.servicecatalog.application;

import com.example.demo.servicecatalog.api.CreateServiceRequest;
import com.example.demo.servicecatalog.api.ServiceResponse;
import com.example.demo.servicecatalog.domain.ServiceMapper;
import com.example.demo.servicecatalog.persistence.ServiceEntity;
import com.example.demo.servicecatalog.persistence.ServiceRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ServiceApplicationService {

    private final ServiceRepository serviceRepository;

    public ServiceApplicationService(ServiceRepository serviceRepository) {
        this.serviceRepository = serviceRepository;
    }

    public ServiceResponse create(CreateServiceRequest request) {
        ServiceEntity entity = ServiceMapper.toEntity(request);
        return ServiceMapper.toResponse(serviceRepository.save(entity));
    }

    public List<ServiceResponse> findAll() {
        return serviceRepository.findAll()
                .stream()
                .map(ServiceMapper::toResponse)
                .toList();
    }

    public ServiceResponse findById(UUID id) {
        ServiceEntity entity = serviceRepository.findById(id)
                .orElseThrow(() -> new ServiceNotFoundException(id));

        return ServiceMapper.toResponse(entity);
    }
}