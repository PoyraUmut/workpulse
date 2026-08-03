package com.workpulse.organization.service.impl;

import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.organization.dto.request.CreateOrganizationRequest;
import com.workpulse.organization.dto.request.UpdateOrganizationRequest;
import com.workpulse.organization.dto.response.OrganizationResponse;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.enums.OrganizationStatus;
import com.workpulse.organization.repository.OrganizationRepository;
import com.workpulse.organization.service.impl.OrganizationServiceImpl;
import com.workpulse.organizationSettings.service.OrganizationSettingsInitializationService;
import com.workpulse.role.service.RoleInitializationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganizationServiceImplTest {

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private RoleInitializationService roleInitializationService;

    @Mock
    private OrganizationSettingsInitializationService organizationSettingsInitializationService;

    @InjectMocks
    private OrganizationServiceImpl organizationService;

    @Test
    void create_shouldSaveOrganizationInitializeDefaultsAndReturnResponse_whenEmailIsAvailable() {

        // Arrange
        CreateOrganizationRequest request = createRequest();
        ArgumentCaptor<Organization> organizationCaptor = ArgumentCaptor.forClass(Organization.class);
        when(organizationRepository.existsByEmail(request.email())).thenReturn(false);
        when(organizationRepository.save(any(Organization.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        OrganizationResponse response = organizationService.create(request);

        // Assert
        verify(organizationRepository).existsByEmail(request.email());
        verify(organizationRepository).save(organizationCaptor.capture());
        Organization savedOrganization = organizationCaptor.getValue();
        verify(organizationSettingsInitializationService).initializeDefaultSettings(savedOrganization);
        verify(roleInitializationService).initializeDefaultRoles(savedOrganization);
        verifyNoMoreInteractions(
                organizationRepository,
                organizationSettingsInitializationService,
                roleInitializationService
        );

        assertEquals(request.name(), savedOrganization.getName());
        assertEquals(request.email(), savedOrganization.getEmail());
        assertEquals(request.phone(), savedOrganization.getPhone());
        assertEquals(request.timezone(), savedOrganization.getTimezone());
        assertEquals(request.currency(), savedOrganization.getCurrency());
        assertEquals(OrganizationStatus.ACTIVE, savedOrganization.getStatus());
        assertEquals(request.name(), response.name());
        assertEquals(request.email(), response.email());
        assertEquals(OrganizationStatus.ACTIVE, response.status());
    }

    @Test
    void create_shouldThrowBusinessException_whenEmailAlreadyExists() {

        // Arrange
        CreateOrganizationRequest request = createRequest();
        when(organizationRepository.existsByEmail(request.email())).thenReturn(true);

        // Act
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> organizationService.create(request)
        );

        // Assert
        assertEquals("Organization email already exists.", exception.getMessage());
        verify(organizationRepository).existsByEmail(request.email());
        verifyNoMoreInteractions(organizationRepository);
        verifyNoInteractions(organizationSettingsInitializationService, roleInitializationService);
    }

    @Test
    void findAll_shouldReturnMappedOrganizationPage() {

        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Organization organization = organization();
        Page<Organization> organizationPage = new PageImpl<>(List.of(organization), pageable, 1);
        when(organizationRepository.findAll(pageable)).thenReturn(organizationPage);

        // Act
        Page<OrganizationResponse> responsePage = organizationService.findAll(pageable);

        // Assert
        assertEquals(1, responsePage.getTotalElements());
        assertEquals(organization.getName(), responsePage.getContent().getFirst().name());
        assertEquals(organization.getEmail(), responsePage.getContent().getFirst().email());
        verify(organizationRepository).findAll(pageable);
        verifyNoMoreInteractions(organizationRepository);
        verifyNoInteractions(organizationSettingsInitializationService, roleInitializationService);
    }

    @Test
    void findById_shouldReturnMappedOrganization_whenOrganizationExists() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        Organization organization = organization();
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));

        // Act
        OrganizationResponse response = organizationService.findById(organizationId);

        // Assert
        assertEquals(organization.getName(), response.name());
        assertEquals(organization.getEmail(), response.email());
        verify(organizationRepository).findById(organizationId);
        verifyNoMoreInteractions(organizationRepository);
        verifyNoInteractions(organizationSettingsInitializationService, roleInitializationService);
    }

    @Test
    void findById_shouldThrowResourceNotFoundException_whenOrganizationDoesNotExist() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.empty());

        // Act
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> organizationService.findById(organizationId)
        );

        // Assert
        assertEquals("Organization not found.", exception.getMessage());
        verify(organizationRepository).findById(organizationId);
        verifyNoMoreInteractions(organizationRepository);
        verifyNoInteractions(organizationSettingsInitializationService, roleInitializationService);
    }

    @Test
    void update_shouldUpdateSaveAndReturnResponse_whenEmailIsAvailable() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        Organization organization = organization();
        UpdateOrganizationRequest request = updateRequest();
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));
        when(organizationRepository.existsByEmailAndIdNot(request.email(), organizationId)).thenReturn(false);
        when(organizationRepository.save(organization)).thenReturn(organization);

        // Act
        OrganizationResponse response = organizationService.update(organizationId, request);

        // Assert
        assertEquals(request.name(), organization.getName());
        assertEquals(request.email(), organization.getEmail());
        assertEquals(request.phone(), organization.getPhone());
        assertEquals(request.timezone(), organization.getTimezone());
        assertEquals(request.currency(), organization.getCurrency());
        assertEquals(request.name(), response.name());
        assertEquals(request.email(), response.email());
        verify(organizationRepository).findById(organizationId);
        verify(organizationRepository).existsByEmailAndIdNot(request.email(), organizationId);
        verify(organizationRepository).save(organization);
        verifyNoMoreInteractions(organizationRepository);
        verifyNoInteractions(organizationSettingsInitializationService, roleInitializationService);
    }

    @Test
    void update_shouldThrowBusinessException_whenAnotherOrganizationUsesEmail() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        Organization organization = organization();
        UpdateOrganizationRequest request = updateRequest();
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));
        when(organizationRepository.existsByEmailAndIdNot(request.email(), organizationId)).thenReturn(true);

        // Act
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> organizationService.update(organizationId, request)
        );

        // Assert
        assertEquals("Organization email already exists.", exception.getMessage());
        verify(organizationRepository).findById(organizationId);
        verify(organizationRepository).existsByEmailAndIdNot(request.email(), organizationId);
        verify(organizationRepository, never()).save(any(Organization.class));
        verifyNoMoreInteractions(organizationRepository);
        verifyNoInteractions(organizationSettingsInitializationService, roleInitializationService);
    }

    @Test
    void update_shouldThrowResourceNotFoundException_whenOrganizationDoesNotExist() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        UpdateOrganizationRequest request = updateRequest();
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.empty());

        // Act
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> organizationService.update(organizationId, request)
        );

        // Assert
        assertEquals("Organization not found.", exception.getMessage());
        verify(organizationRepository).findById(organizationId);
        verifyNoMoreInteractions(organizationRepository);
        verifyNoInteractions(organizationSettingsInitializationService, roleInitializationService);
    }

    @Test
    void delete_shouldDeleteOrganization_whenOrganizationExists() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        Organization organization = organization();
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));

        // Act
        organizationService.delete(organizationId);

        // Assert
        verify(organizationRepository).findById(organizationId);
        verify(organizationRepository).delete(organization);
        verifyNoMoreInteractions(organizationRepository);
        verifyNoInteractions(organizationSettingsInitializationService, roleInitializationService);
    }

    @Test
    void delete_shouldThrowResourceNotFoundException_whenOrganizationDoesNotExist() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.empty());

        // Act
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> organizationService.delete(organizationId)
        );

        // Assert
        assertEquals("Organization not found.", exception.getMessage());
        verify(organizationRepository).findById(organizationId);
        verifyNoMoreInteractions(organizationRepository);
        verifyNoInteractions(organizationSettingsInitializationService, roleInitializationService);
    }

    private CreateOrganizationRequest createRequest() {
        return new CreateOrganizationRequest(
                "WorkPulse",
                "contact@workpulse.com",
                "+905551112233",
                "Europe/Istanbul",
                "TRY"
        );
    }

    private UpdateOrganizationRequest updateRequest() {
        return new UpdateOrganizationRequest(
                "Updated WorkPulse",
                "updated@workpulse.com",
                "+905554445566",
                "Europe/London",
                "GBP"
        );
    }

    private Organization organization() {
        Organization organization = new Organization();
        organization.setName("WorkPulse");
        organization.setEmail("contact@workpulse.com");
        organization.setPhone("+905551112233");
        organization.setTimezone("Europe/Istanbul");
        organization.setCurrency("TRY");
        organization.setStatus(OrganizationStatus.ACTIVE);
        return organization;
    }
}
