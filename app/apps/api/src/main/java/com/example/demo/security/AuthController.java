package com.example.demo.security;

import com.example.demo.tenancy.MembershipEntity;
import com.example.demo.tenancy.MembershipRepository;
import com.example.demo.tenancy.OrganizationEntity;
import com.example.demo.tenancy.OrganizationRepository;
import com.example.demo.tenancy.UserEntity;
import com.example.demo.tenancy.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final MembershipRepository membershipRepository;
    private final JwtService jwtService;

    public AuthController(
            UserRepository userRepository,
            OrganizationRepository organizationRepository,
            MembershipRepository membershipRepository,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.membershipRepository = membershipRepository;
        this.jwtService = jwtService;
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String organizationSlug
    ) {
    }

    public record LoginResponse(
            String token,
            UUID userId,
            String email,
            UUID organizationId,
            String organizationSlug,
            String role
    ) {
    }

    public record OrganizationResponse(
            UUID id,
            String name,
            String slug,
            String role
    ) {
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        UserEntity user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid user or organization"
                ));

        OrganizationEntity organization = organizationRepository
                .findBySlugIgnoreCase(request.organizationSlug())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid user or organization"
                ));

        MembershipEntity membership = membershipRepository
                .findByUser_IdAndOrganization_Id(user.getId(), organization.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid user or organization"
                ));

        String role = membership.getRole().name();
        String token = jwtService.generateToken(
                user.getId(),
                organization.getId(),
                user.getEmail(),
                role
        );

        return ResponseEntity.ok(new LoginResponse(
                token,
                user.getId(),
                user.getEmail(),
                organization.getId(),
                organization.getSlug(),
                role
        ));
    }

    @GetMapping("/organizations")
    public List<OrganizationResponse> organizations(
            @AuthenticationPrincipal JwtPrincipal principal
    ) {
        return membershipRepository.findByUser_Id(principal.userId())
                .stream()
                .map(membership -> new OrganizationResponse(
                        membership.getOrganization().getId(),
                        membership.getOrganization().getName(),
                        membership.getOrganization().getSlug(),
                        membership.getRole().name()
                ))
                .toList();
    }
}
