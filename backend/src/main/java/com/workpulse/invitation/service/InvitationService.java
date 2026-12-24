package com.workpulse.invitation.service;

import com.workpulse.employee.entity.Employee;
import com.workpulse.organization.entity.Organization;
import com.workpulse.invitation.entity.InvitationToken;

import java.util.UUID;

public interface InvitationService {

    InvitationToken createInvitation(Employee employee, Organization organization);

    void sendInvitation(InvitationToken invitationToken, Employee employee, Organization organization, String rawToken);

    void activate(String token, String password);

    void resendInvitation(UUID employeeId);
}
