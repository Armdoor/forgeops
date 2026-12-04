package com.example.demo.security;

import com.example.demo.tenancy.MembershipEntity;
import com.example.demo.tenancy.MembershipRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final MembershipRepository membershipRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            MembershipRepository membershipRepository
    ) {
        this.jwtService = jwtService;
        this.membershipRepository = membershipRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");

        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7);

            try {
                Claims claims = jwtService.parseAndVerify(token);
                UUID userId = UUID.fromString(claims.getSubject());
                UUID organizationId = UUID.fromString(claims.get("organizationId", String.class));
                String email = claims.get("email", String.class);

                MembershipEntity membership = membershipRepository
                        .findByUser_IdAndOrganization_Id(userId, organizationId)
                        .orElse(null);

                if (membership != null) {
                    String role = membership.getRole().name();
                    JwtPrincipal principal = new JwtPrincipal(
                            userId,
                            organizationId,
                            email,
                            role
                    );

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    principal,
                                    null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + role))
                            );

                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (JwtException | IllegalArgumentException ignored) {
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}
