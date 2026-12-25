package com.workpulse.security;

import com.workpulse.subscription.dto.request.ReviewSubscriptionPaymentRequest;
import com.workpulse.subscription.dto.request.SubmitSubscriptionPaymentRequest;
import com.workpulse.subscription.service.impl.SubscriptionPaymentServiceImpl;
import com.workpulse.subscription.service.impl.SubscriptionServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SubscriptionServiceAccessTest {

    @Test
    void organizationPaymentOperationsShouldRequireAdministratorRole() throws Exception {
        assertRole(SubscriptionPaymentServiceImpl.class, "submit",
                new Class<?>[]{SubmitSubscriptionPaymentRequest.class}, "hasRole('ADMIN')");
        assertRole(SubscriptionPaymentServiceImpl.class, "findMine",
                new Class<?>[]{}, "hasRole('ADMIN')");
        assertRole(SubscriptionServiceImpl.class, "getCurrent",
                new Class<?>[]{}, "hasRole('ADMIN')");
        assertRole(SubscriptionServiceImpl.class, "scheduleCancellation",
                new Class<?>[]{}, "hasRole('ADMIN')");
    }

    @Test
    void platformPaymentReviewOperationsShouldRequireSuperAdministratorRole() throws Exception {
        assertRole(SubscriptionPaymentServiceImpl.class, "findPending",
                new Class<?>[]{}, "hasRole('SUPER_ADMIN')");
        assertRole(SubscriptionPaymentServiceImpl.class, "approve",
                new Class<?>[]{UUID.class, ReviewSubscriptionPaymentRequest.class}, "hasRole('SUPER_ADMIN')");
        assertRole(SubscriptionPaymentServiceImpl.class, "reject",
                new Class<?>[]{UUID.class, String.class}, "hasRole('SUPER_ADMIN')");
    }

    private void assertRole(Class<?> serviceClass, String methodName, Class<?>[] parameterTypes, String expected)
            throws Exception {
        PreAuthorize authorization = serviceClass.getMethod(methodName, parameterTypes)
                .getAnnotation(PreAuthorize.class);
        assertEquals(expected, authorization.value(), serviceClass.getSimpleName() + "." + methodName);
    }
}
