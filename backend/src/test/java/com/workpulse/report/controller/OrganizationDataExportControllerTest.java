package com.workpulse.report.controller;

import com.workpulse.auth.enums.UserRole;
import com.workpulse.common.security.TenantContext;
import com.workpulse.common.security.TenantInfo;
import com.workpulse.report.service.OrganizationDataExportService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.ByteArrayOutputStream;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OrganizationDataExportControllerTest {

    @Mock
    private OrganizationDataExportService organizationDataExportService;

    @InjectMocks
    private OrganizationDataExportController controller;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void exportOrganizationPreservesTenantContextForAsyncStreamingAndClearsItAfterward() throws Exception {
        TenantInfo tenantInfo = new TenantInfo(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UserRole.ADMIN,
                "owner@workpulse.test"
        );
        TenantContext.setCurrentUser(tenantInfo);

        var response = controller.exportOrganization();
        StreamingResponseBody responseBody = response.getBody();

        assertNotNull(responseBody);
        assertEquals("application/zip", response.getHeaders().getContentType().toString());

        TenantContext.clear();
        doAnswer(invocation -> {
            assertEquals(tenantInfo, TenantContext.getCurrentUser());
            return null;
        }).when(organizationDataExportService).writeExport(any());

        responseBody.writeTo(new ByteArrayOutputStream());

        verify(organizationDataExportService).writeExport(any());
        assertNull(TenantContext.getCurrentUser());
    }
}
