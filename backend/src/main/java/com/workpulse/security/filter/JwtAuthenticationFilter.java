package com.workpulse.security.filter;

import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.auth.security.CustomUserDetailsService;
import com.workpulse.common.security.TenantContext;
import com.workpulse.common.security.TenantInfo;
import com.workpulse.security.jwt.JwtService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        TenantContext.clear();

        try {
            String authHeader = request.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                filterChain.doFilter(request, response);
                return;
            }

            try {
                String token = authHeader.substring(7);
                String email = jwtService.extractUsername(token);

                if (email != null
                        && SecurityContextHolder.getContext().getAuthentication() == null) {

                    User user = userRepository.findByEmail(email).orElse(null);

                    if (user != null
                            && Boolean.TRUE.equals(user.getEnabled())
                            && jwtService.isTokenValid(token, user.getEmail())) {

                        UUID tokenUserId = jwtService.extractUserId(token);
                        UUID tokenOrganizationId = jwtService.extractOrganizationId(token);
                        UserRole tokenRole = jwtService.extractRole(token);
                        int tokenVersion = jwtService.extractTokenVersion(token);

                        boolean claimsMatchCurrentUser =
                                user.getId().equals(tokenUserId)
                                        && user.getOrganization().getId().equals(tokenOrganizationId)
                                        && user.getRole() == tokenRole
                                        && user.getTokenVersion() == tokenVersion;

                        String purpose = jwtService.extractPurpose(token);
                        boolean setupToken = "MFA_SETUP".equals(purpose);
                        boolean setupEndpoint = request.getRequestURI().equals("/api/v1/auth/mfa/setup")
                                || request.getRequestURI().equals("/api/v1/auth/mfa/confirm");
                        boolean requiredMfaMissing = (Boolean.TRUE.equals(user.getOrganizationOwner())
                                || user.getRole().name().equals("ADMIN"))
                                && !Boolean.TRUE.equals(user.getMfaEnabled());
                        boolean tokenPurposeAllowed = setupToken
                                ? jwtService.isMfaSetupToken(token) && setupEndpoint
                                : purpose == null && !requiredMfaMissing;

                        if (claimsMatchCurrentUser && tokenPurposeAllowed) {
                            UserDetails userDetails = userDetailsService.loadUserByUser(user);

                            TenantInfo tenantInfo = new TenantInfo(
                                    user.getId(),
                                    user.getOrganization().getId(),
                                    user.getRole(),
                                    user.getEmail()
                            );

                            TenantContext.setCurrentUser(tenantInfo);

                            UsernamePasswordAuthenticationToken authentication =
                                    new UsernamePasswordAuthenticationToken(
                                            userDetails,
                                            null,
                                            userDetails.getAuthorities()
                                    );

                            authentication.setDetails(
                                    new WebAuthenticationDetailsSource().buildDetails(request)
                            );

                            SecurityContextHolder.getContext().setAuthentication(authentication);
                        }
                    }
                }
            } catch (JwtException | IllegalArgumentException ex) {
                log.warn("Invalid JWT token: {}", ex.getMessage());
            }

            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }
}
