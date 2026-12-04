package com.example.demo.security;

import java.security.Principal;
import java.util.UUID;

public record JwtPrincipal(UUID userId, UUID organizationId, String email, String role)
        implements Principal {

    @Override
    public String getName() {
        return email;
    }
}
