package com.workpulse.security.filter;

import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.auth.security.CustomUserDetailsService;
import com.workpulse.common.security.TenantContext;
import com.workpulse.common.security.TenantInfo;
import com.workpulse.organization.entity.Organization;
import com.workpulse.security.jwt.JwtService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private JwtService jwtService;
    private CustomUserDetailsService userDetailsService;
    private UserRepository userRepository;
    private TestableJwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        jwtService = mock(JwtService.class);
        userDetailsService = mock(CustomUserDetailsService.class);
        userRepository = mock(UserRepository.class);
        filter = new TestableJwtAuthenticationFilter(jwtService, userDetailsService, userRepository);
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }

    @Test
    void authenticatesOnlyWhenTokenClaimsMatchEnabledDatabaseUser() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        String email = "admin@workpulse.test";
        User user = createUser(userId, organizationId, true);
        var userDetails = org.springframework.security.core.userdetails.User
                .withUsername(email).password("encoded").authorities("ROLE_ADMIN").build();

        when(jwtService.extractUsername("valid-token")).thenReturn(email);
        when(jwtService.isTokenValid("valid-token", email)).thenReturn(true);
        when(jwtService.extractUserId("valid-token")).thenReturn(userId);
        when(jwtService.extractOrganizationId("valid-token")).thenReturn(organizationId);
        when(jwtService.extractRole("valid-token")).thenReturn(UserRole.MANAGER);
        when(jwtService.extractTokenVersion("valid-token")).thenReturn(0);
        when(userRepository.findByEmail(email)).thenReturn(java.util.Optional.of(user));
        when(userDetailsService.loadUserByUser(any(User.class))).thenReturn(userDetails);

        MockHttpServletRequest request = request();
        MockHttpServletResponse response = new MockHttpServletResponse();
        Authentication[] authenticationDuringRequest = new Authentication[1];
        TenantInfo[] tenantDuringRequest = new TenantInfo[1];
        FilterChain chain = (servletRequest, servletResponse) -> {
            authenticationDuringRequest[0] = SecurityContextHolder.getContext().getAuthentication();
            tenantDuringRequest[0] = TenantContext.getCurrentUser();
        };

        filter.apply(request, response, chain);

        assertNotNull(authenticationDuringRequest[0]);
        assertEquals(email, authenticationDuringRequest[0].getName());
        assertNotNull(tenantDuringRequest[0]);
        assertEquals(userId, tenantDuringRequest[0].userId());
        assertEquals(organizationId, tenantDuringRequest[0].organizationId());
        assertNull(TenantContext.getCurrentUser());
        verify(userDetailsService).loadUserByUser(user);
        verify(userRepository, times(1)).findByEmail(email);
    }

    @Test
    void clearsStaleTenantContextWhenRequestHasNoBearerToken() throws Exception {
        TenantContext.setCurrentUser(new TenantInfo(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UserRole.MANAGER,
                "manager@workpulse.test"
        ));
        MockHttpServletRequest request = new MockHttpServletRequest();

        filter.apply(request, new MockHttpServletResponse(),
                (servletRequest, servletResponse) ->
                        assertNull(TenantContext.getCurrentUser()));

        assertNull(TenantContext.getCurrentUser());
        verifyNoInteractions(jwtService, userRepository, userDetailsService);
    }

    @Test
    void rejectsTokenAfterItsVersionHasBeenRevoked() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        String email = "admin@workpulse.test";
        User user = createUser(userId, organizationId, true);

        when(jwtService.extractUsername("revoked-token")).thenReturn(email);
        when(jwtService.isTokenValid("revoked-token", email)).thenReturn(true);
        when(jwtService.extractUserId("revoked-token")).thenReturn(userId);
        when(jwtService.extractOrganizationId("revoked-token")).thenReturn(organizationId);
        when(jwtService.extractRole("revoked-token")).thenReturn(UserRole.MANAGER);
        when(jwtService.extractTokenVersion("revoked-token")).thenReturn(0);
        when(user.getTokenVersion()).thenReturn(1);
        when(userRepository.findByEmail(email)).thenReturn(java.util.Optional.of(user));

        Authentication[] authenticationDuringRequest = new Authentication[1];
        filter.apply(request("Bearer revoked-token"), new MockHttpServletResponse(),
                (servletRequest, servletResponse) ->
                        authenticationDuringRequest[0] = SecurityContextHolder.getContext().getAuthentication());

        assertNull(authenticationDuringRequest[0]);
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void rejectsTokenWhenOrganizationClaimDoesNotMatchDatabaseUser() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        String email = "admin@workpulse.test";
        User user = createUser(userId, organizationId, true);

        when(jwtService.extractUsername("stale-token")).thenReturn(email);
        when(jwtService.isTokenValid("stale-token", email)).thenReturn(true);
        when(jwtService.extractUserId("stale-token")).thenReturn(userId);
        when(jwtService.extractOrganizationId("stale-token")).thenReturn(UUID.randomUUID());
        when(jwtService.extractRole("stale-token")).thenReturn(UserRole.MANAGER);
        when(jwtService.extractTokenVersion("stale-token")).thenReturn(0);
        when(userRepository.findByEmail(email)).thenReturn(java.util.Optional.of(user));

        Authentication[] authenticationDuringRequest = new Authentication[1];
        filter.apply(request("Bearer stale-token"), new MockHttpServletResponse(),
                (servletRequest, servletResponse) ->
                        authenticationDuringRequest[0] = SecurityContextHolder.getContext().getAuthentication());

        assertNull(authenticationDuringRequest[0]);
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void rejectsDisabledDatabaseUser() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        String email = "admin@workpulse.test";
        User user = createUser(userId, organizationId, false);

        when(jwtService.extractUsername("disabled-token")).thenReturn(email);
        when(userRepository.findByEmail(email)).thenReturn(java.util.Optional.of(user));

        Authentication[] authenticationDuringRequest = new Authentication[1];
        filter.apply(request("Bearer disabled-token"), new MockHttpServletResponse(),
                (servletRequest, servletResponse) ->
                        authenticationDuringRequest[0] = SecurityContextHolder.getContext().getAuthentication());

        assertNull(authenticationDuringRequest[0]);
        verify(jwtService, never()).isTokenValid(anyString(), anyString());
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void doesNotInvokeFilterChainAgainWhenDownstreamThrowsIllegalArgumentException() {
        when(jwtService.extractUsername("empty-token")).thenReturn(null);
        TenantContext.setCurrentUser(new TenantInfo(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UserRole.MANAGER,
                "manager@workpulse.test"
        ));
        AtomicInteger invocations = new AtomicInteger();
        FilterChain chain = (servletRequest, servletResponse) -> {
            invocations.incrementAndGet();
            throw new IllegalArgumentException("Downstream failure");
        };

        assertThrows(IllegalArgumentException.class, () -> filter.apply(
                request("Bearer empty-token"), new MockHttpServletResponse(), chain
        ));
        assertEquals(1, invocations.get());
        assertNull(TenantContext.getCurrentUser());
    }

    private User createUser(UUID userId, UUID organizationId, boolean enabled) {
        Organization organization = mock(Organization.class);
        when(organization.getId()).thenReturn(organizationId);
        User user = mock(User.class);
        when(user.getId()).thenReturn(userId);
        when(user.getEmail()).thenReturn("admin@workpulse.test");
        when(user.getRole()).thenReturn(UserRole.MANAGER);
        when(user.getEnabled()).thenReturn(enabled);
        when(user.getOrganization()).thenReturn(organization);
        when(user.getTokenVersion()).thenReturn(0);
        return user;
    }

    private MockHttpServletRequest request() {
        return request("Bearer valid-token");
    }

    private MockHttpServletRequest request(String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", authorization);
        return request;
    }

    private static class TestableJwtAuthenticationFilter extends JwtAuthenticationFilter {
        private TestableJwtAuthenticationFilter(JwtService jwtService, CustomUserDetailsService userDetailsService, UserRepository userRepository) {
            super(jwtService, userDetailsService, userRepository);
        }

        private void apply(MockHttpServletRequest request, MockHttpServletResponse response, FilterChain chain) throws Exception {
            doFilterInternal(request, response, chain);
        }
    }
}
