package com.example.demo.tenancy;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MembershipRepository extends JpaRepository<MembershipEntity, UUID> {
    Optional<MembershipEntity> findByUser_IdAndOrganization_Id(UUID userId, UUID organizationId);

    List<MembershipEntity> findByUser_Id(UUID userId);
}
