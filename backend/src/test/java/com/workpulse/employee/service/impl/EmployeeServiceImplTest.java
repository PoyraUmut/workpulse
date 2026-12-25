package com.workpulse.employee.service.impl;

import com.workpulse.audit.enums.*;
import com.workpulse.branch.entity.Branch;
import com.workpulse.branch.enums.BranchStatus;
import com.workpulse.branch.repository.BranchRepository;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.auth.service.RefreshTokenService;
import com.workpulse.common.exception.*;
import com.workpulse.common.security.TenantService;
import com.workpulse.department.entity.Department;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.employee.dto.request.*;
import com.workpulse.employee.dto.response.EmployeeResponse;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.entity.EmployeeEmploymentPeriod;
import com.workpulse.employee.entity.EmployeeAssignmentHistory;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.employee.repository.EmployeeEmploymentPeriodRepository;
import com.workpulse.employee.repository.EmployeeAssignmentHistoryRepository;
import com.workpulse.organization.entity.Organization;
import com.workpulse.invitation.service.InvitationService;
import com.workpulse.payroll.repository.EmployeeSalaryHistoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {
 @Mock TenantService tenantService; @Mock BranchRepository branchRepository; @Mock EmployeeRepository employeeRepository; @Mock EmployeeEmploymentPeriodRepository employmentPeriodRepository; @Mock EmployeeAssignmentHistoryRepository assignmentHistoryRepository; @Mock DepartmentRepository departmentRepository; @Mock AuditLogService auditLogService; @Mock InvitationService invitationService; @Mock UserRepository userRepository; @Mock EmployeeSalaryHistoryRepository salaryHistoryRepository; @Mock RefreshTokenService refreshTokenService; @InjectMocks EmployeeServiceImpl employeeService;
 @Test void create_shouldSaveAuditAndReturnResponse_whenRequestIsValid() {
  // Arrange
  UUID orgId=UUID.randomUUID(), depId=UUID.randomUUID(), branchId=UUID.randomUUID(), empId=UUID.randomUUID(); CreateEmployeeRequest r=createRequest(depId,branchId); Organization org=mock(Organization.class); Department dep=mock(Department.class); Branch branch=mock(Branch.class); Employee saved=employee(empId,org,dep,branch,r.firstName(),r.lastName(),r.email()); when(org.getId()).thenReturn(orgId); when(dep.getId()).thenReturn(depId); when(dep.getStatus()).thenReturn(com.workpulse.department.enums.DepartmentStatus.ACTIVE); when(branch.getId()).thenReturn(branchId); when(branch.getStatus()).thenReturn(BranchStatus.ACTIVE); when(branchRepository.findByIdAndOrganizationId(branchId,orgId)).thenReturn(Optional.of(branch)); when(tenantService.getCurrentOrganization()).thenReturn(org); when(tenantService.getUserId()).thenReturn(UUID.randomUUID()); when(employeeRepository.existsByEmail(r.email())).thenReturn(false); when(departmentRepository.findByIdAndOrganizationId(depId,orgId)).thenReturn(Optional.of(dep)); when(employeeRepository.save(any(Employee.class))).thenReturn(saved);
  // Act
  EmployeeResponse response=employeeService.create(r);
  // Assert
  assertEquals(empId,response.id()); assertEquals(r.email(),response.email()); verify(employeeRepository).existsByEmail(r.email()); verify(tenantService).getCurrentOrganization(); verify(tenantService).getUserId(); verify(departmentRepository).findByIdAndOrganizationId(depId,orgId); verify(branchRepository).findByIdAndOrganizationId(branchId,orgId); verify(employeeRepository).save(any(Employee.class)); verify(employmentPeriodRepository).save(argThat(period -> r.hireDate().equals(period.getStartDate()) && Boolean.TRUE.equals(period.getCurrent()))); verify(invitationService).createInvitation(saved,org); verify(auditLogService).log(AuditModule.EMPLOYEE,AuditAction.CREATE,empId,"Employee created: Ada Lovelace"); verifyNoMoreInteractions(employeeRepository,departmentRepository,branchRepository,tenantService,auditLogService,invitationService);
 }
 @Test void create_shouldThrowBusinessException_whenEmailExists() { CreateEmployeeRequest r=createRequest(UUID.randomUUID(),UUID.randomUUID()); when(employeeRepository.existsByEmail(r.email())).thenReturn(true); BusinessException e=assertThrows(BusinessException.class,()->employeeService.create(r)); assertEquals("Employee email already exists.",e.getMessage()); verify(employeeRepository).existsByEmail(r.email()); verifyNoMoreInteractions(employeeRepository); verifyNoInteractions(tenantService,departmentRepository,auditLogService); }
 @Test void create_shouldThrowResourceNotFoundException_whenDepartmentMissing() { UUID depId=UUID.randomUUID(),orgId=UUID.randomUUID(); CreateEmployeeRequest r=createRequest(depId,UUID.randomUUID()); Organization org=mock(Organization.class); when(org.getId()).thenReturn(orgId); when(employeeRepository.existsByEmail(r.email())).thenReturn(false); when(tenantService.getCurrentOrganization()).thenReturn(org); when(departmentRepository.findByIdAndOrganizationId(depId,orgId)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->employeeService.create(r)); verifyNoInteractions(auditLogService); }
 @Test void findAll_shouldReturnCurrentOrganizationEmployees() { UUID orgId=UUID.randomUUID(); Pageable p=PageRequest.of(0,10); Organization org=mock(Organization.class); Department dep=mock(Department.class); Branch branch=mock(Branch.class); Employee e=employee(UUID.randomUUID(),org,dep,branch,"Ada","Lovelace","ada@test.com"); when(org.getId()).thenReturn(orgId); when(dep.getId()).thenReturn(UUID.randomUUID()); when(branch.getId()).thenReturn(UUID.randomUUID()); when(tenantService.getOrganizationId()).thenReturn(orgId); when(employeeRepository.findAllByOrganizationId(orgId,p)).thenReturn(new PageImpl<>(List.of(e),p,1)); Page<EmployeeResponse> result=employeeService.findAll(p); assertEquals(1,result.getTotalElements()); verify(employeeRepository).findAllByOrganizationId(orgId,p); verifyNoInteractions(auditLogService,departmentRepository); }
 @Test void findById_shouldReturnEmployee_whenFound() { UUID orgId=UUID.randomUUID(),id=UUID.randomUUID(); Organization org=mock(Organization.class); Department dep=mock(Department.class); Branch branch=mock(Branch.class); Employee e=employee(id,org,dep,branch,"Ada","Lovelace","ada@test.com"); when(org.getId()).thenReturn(orgId); when(dep.getId()).thenReturn(UUID.randomUUID()); when(branch.getId()).thenReturn(UUID.randomUUID()); when(tenantService.getOrganizationId()).thenReturn(orgId); when(employeeRepository.findByIdAndOrganizationId(id,orgId)).thenReturn(Optional.of(e)); assertEquals(id,employeeService.findById(id).id()); verify(employeeRepository).findByIdAndOrganizationId(id,orgId); verifyNoInteractions(auditLogService,departmentRepository); }
 @Test void findById_shouldThrowResourceNotFoundException_whenMissing() { UUID orgId=UUID.randomUUID(),id=UUID.randomUUID(); when(tenantService.getOrganizationId()).thenReturn(orgId); when(employeeRepository.findByIdAndOrganizationId(id,orgId)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->employeeService.findById(id)); verifyNoInteractions(auditLogService,departmentRepository); }
 @Test void update_shouldThrowBusinessException_whenEmailExists() { UUID orgId=UUID.randomUUID(),id=UUID.randomUUID(); UpdateEmployeeRequest r=updateRequest(); Employee e=mock(Employee.class); when(tenantService.getOrganizationId()).thenReturn(orgId); when(employeeRepository.findByIdAndOrganizationId(id,orgId)).thenReturn(Optional.of(e)); when(e.getEmail()).thenReturn(r.email()); when(employeeRepository.existsByEmailAndIdNot(r.email(),id)).thenReturn(true); assertThrows(BusinessException.class,()->employeeService.update(id,r)); verify(employeeRepository,never()).save(any()); verifyNoInteractions(auditLogService,departmentRepository); }
 @Test void update_shouldThrowResourceNotFoundException_whenMissing() { UUID orgId=UUID.randomUUID(),id=UUID.randomUUID(); when(tenantService.getOrganizationId()).thenReturn(orgId); when(employeeRepository.findByIdAndOrganizationId(id,orgId)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->employeeService.update(id,updateRequest())); verifyNoInteractions(auditLogService,departmentRepository); }
 @Test void update_shouldRejectInactiveEmployees() {
  UUID orgId=UUID.randomUUID(),employeeId=UUID.randomUUID();
  Employee employee=mock(Employee.class);
  when(tenantService.getOrganizationId()).thenReturn(orgId);
  when(employeeRepository.findByIdAndOrganizationId(employeeId,orgId)).thenReturn(Optional.of(employee));
  when(employee.getStatus()).thenReturn(EmployeeStatus.INACTIVE);
  BusinessException exception=assertThrows(BusinessException.class,()->employeeService.update(employeeId,updateRequest()));
  assertEquals("Inactive employees can only be changed through the rehire workflow.",exception.getMessage());
  verify(employeeRepository,never()).save(any(Employee.class));
 }
 @Test void update_shouldRejectHireDateChanges_whenEmployeeIsAlreadyCreated() {
  UUID orgId=UUID.randomUUID(),employeeId=UUID.randomUUID();
  UpdateEmployeeRequest request=updateRequest();
  Employee employee=mock(Employee.class);
  when(tenantService.getOrganizationId()).thenReturn(orgId);
  when(employeeRepository.findByIdAndOrganizationId(employeeId,orgId)).thenReturn(Optional.of(employee));
  when(employee.getEmail()).thenReturn(request.email());
  when(employee.getHireDate()).thenReturn(LocalDate.of(2024,1,1));
  BusinessException exception=assertThrows(BusinessException.class,()->employeeService.update(employeeId,request));
  assertEquals("Hire date can only be changed through the rehire workflow.",exception.getMessage());
  verify(employeeRepository,never()).save(any(Employee.class));
 }
 @Test void offboard_shouldMarkEmployeeInactiveAndDisableLinkedUser() {
  UUID orgId=UUID.randomUUID(), id=UUID.randomUUID();
  Employee employee=mock(Employee.class);
  Organization organization=mock(Organization.class);
  EmployeeEmploymentPeriod period=mock(EmployeeEmploymentPeriod.class);
  EmployeeAssignmentHistory assignment=mock(EmployeeAssignmentHistory.class);
  User user=mock(User.class);
  when(employee.getId()).thenReturn(id);
  when(employee.getOrganization()).thenReturn(organization);
  when(organization.getTimezone()).thenReturn("Europe/Istanbul");
  when(employee.getStatus()).thenReturn(EmployeeStatus.ACTIVE);
  when(employee.getFirstName()).thenReturn("Ada");
  when(employee.getLastName()).thenReturn("Lovelace");
  when(tenantService.getOrganizationId()).thenReturn(orgId);
  when(employeeRepository.findByIdAndOrganizationId(id,orgId)).thenReturn(Optional.of(employee));
  when(user.getEnabled()).thenReturn(true);
  when(user.getTokenVersion()).thenReturn(4);
  when(period.getStartDate()).thenReturn(LocalDate.of(2025,1,1));
  when(employmentPeriodRepository.findFirstByEmployee_IdAndOrganization_IdAndCurrentTrue(id,orgId)).thenReturn(Optional.of(period));
  when(assignment.getEffectiveFrom()).thenReturn(LocalDate.of(2025,1,1));
  when(assignment.getLegacySnapshot()).thenReturn(false);
  when(assignmentHistoryRepository.findFirstByEmployee_IdAndOrganization_IdAndCurrentTrue(id,orgId)).thenReturn(Optional.of(assignment));
  when(userRepository.findByEmployee_Id(id)).thenReturn(Optional.of(user));
  LocalDate terminationDate=LocalDate.of(2026,10,31);
  employeeService.offboard(id,new OffboardEmployeeRequest(terminationDate,"  Resignation  "));
  verify(employee).setStatus(EmployeeStatus.INACTIVE);
  verify(employeeRepository).save(employee);
  verify(period).setEndDate(terminationDate);
  verify(period).setTerminationReason("Resignation");
  verify(period).setCurrent(false);
  verify(employmentPeriodRepository).save(period);
  verify(assignment).setEffectiveTo(terminationDate);
  verify(assignment).setCurrent(false);
  verify(assignmentHistoryRepository).save(assignment);
  verify(user).setEnabled(false);
  verify(user).setTokenVersion(5);
  verify(refreshTokenService).revokeAll(user);
  verify(userRepository).save(user);
  verify(auditLogService).log(AuditModule.EMPLOYEE,AuditAction.UPDATE,id,"Employee offboarded: Ada Lovelace");
 }
 @Test void delete_shouldDeleteAndAudit_whenFound() { UUID orgId=UUID.randomUUID(),id=UUID.randomUUID(); Employee e=mock(Employee.class); when(e.getId()).thenReturn(id); when(e.getFirstName()).thenReturn("Ada"); when(e.getLastName()).thenReturn("Lovelace"); when(tenantService.getOrganizationId()).thenReturn(orgId); when(employeeRepository.findByIdAndOrganizationId(id,orgId)).thenReturn(Optional.of(e)); employeeService.delete(id); verify(auditLogService).log(AuditModule.EMPLOYEE,AuditAction.DELETE,id,"Employee deleted: Ada Lovelace"); verify(employeeRepository).delete(e); }
 @Test void delete_shouldThrowResourceNotFoundException_whenMissing() { UUID orgId=UUID.randomUUID(),id=UUID.randomUUID(); when(tenantService.getOrganizationId()).thenReturn(orgId); when(employeeRepository.findByIdAndOrganizationId(id,orgId)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->employeeService.delete(id)); verifyNoInteractions(auditLogService,departmentRepository); }
 private CreateEmployeeRequest createRequest(UUID d, UUID b){return new CreateEmployeeRequest("Ada","Lovelace","ada@test.com","1","Engineer",LocalDate.of(2025,1,1),BigDecimal.TEN,d,b,null,false);} private UpdateEmployeeRequest updateRequest(){return new UpdateEmployeeRequest("Grace","Hopper","grace@test.com","2","Admiral",LocalDate.of(2025,2,1),BigDecimal.ONE,UUID.randomUUID(),UUID.randomUUID(),null,false);} private Employee employee(UUID id,Organization o,Department d,Branch b,String f,String l,String mail){Employee e=mock(Employee.class); when(e.getId()).thenReturn(id); when(e.getOrganization()).thenReturn(o); when(e.getDepartment()).thenReturn(d); when(e.getBranch()).thenReturn(b); when(e.getFirstName()).thenReturn(f); when(e.getLastName()).thenReturn(l); when(e.getEmail()).thenReturn(mail); when(e.getPhone()).thenReturn("1"); when(e.getJobTitle()).thenReturn("Engineer"); when(e.getHireDate()).thenReturn(LocalDate.of(2025,1,1)); when(e.getSalary()).thenReturn(BigDecimal.TEN); when(e.getStatus()).thenReturn(EmployeeStatus.ACTIVE); return e;}

 @Test void create_shouldRejectManagerAssignment_whenSelectedEmployeeIsNotDesignatedAsManager() {
  UUID orgId=UUID.randomUUID(),depId=UUID.randomUUID(),branchId=UUID.randomUUID(),managerId=UUID.randomUUID();
  CreateEmployeeRequest request=new CreateEmployeeRequest("Ada","Lovelace","ada@test.com","1","Engineer",LocalDate.of(2025,1,1),BigDecimal.TEN,depId,branchId,managerId,false);
  Organization organization=mock(Organization.class);
  Department department=mock(Department.class);
  Branch branch=mock(Branch.class);
  Employee selectedManager=mock(Employee.class);
  when(employeeRepository.existsByEmail(request.email())).thenReturn(false);
  when(tenantService.getCurrentOrganization()).thenReturn(organization);
  when(tenantService.getOrganizationId()).thenReturn(orgId);
  when(organization.getId()).thenReturn(orgId);
  when(departmentRepository.findByIdAndOrganizationId(depId,orgId)).thenReturn(Optional.of(department));
  when(department.getStatus()).thenReturn(com.workpulse.department.enums.DepartmentStatus.ACTIVE);
  when(branchRepository.findByIdAndOrganizationId(branchId,orgId)).thenReturn(Optional.of(branch));
  when(branch.getStatus()).thenReturn(BranchStatus.ACTIVE);
  when(employeeRepository.findByIdAndOrganizationId(managerId,orgId)).thenReturn(Optional.of(selectedManager));
  when(selectedManager.getStatus()).thenReturn(EmployeeStatus.ACTIVE);
  when(selectedManager.getIsManager()).thenReturn(false);
  BusinessException exception=assertThrows(BusinessException.class,()->employeeService.create(request));
  assertEquals("The selected employee is not designated as a manager.",exception.getMessage());
  verify(employeeRepository,never()).save(any(Employee.class));
  verifyNoInteractions(invitationService,auditLogService);
 }
 @Test void update_shouldRejectManagerDemotion_whenDirectReportsExist() {
  UUID orgId=UUID.randomUUID(),employeeId=UUID.randomUUID(),branchId=UUID.randomUUID(),departmentId=UUID.randomUUID();
  UpdateEmployeeRequest request=new UpdateEmployeeRequest("Ada","Lovelace","ada@test.com","1","Engineer",LocalDate.of(2025,1,1),BigDecimal.TEN,departmentId,branchId,null,false);
  Employee employee=mock(Employee.class);
  Department department=mock(Department.class);
  Branch branch=mock(Branch.class);
  when(tenantService.getOrganizationId()).thenReturn(orgId);
  when(employee.getId()).thenReturn(employeeId);
  when(employeeRepository.findByIdAndOrganizationId(employeeId,orgId)).thenReturn(Optional.of(employee));
  when(employee.getEmail()).thenReturn(request.email());
  when(employee.getHireDate()).thenReturn(request.hireDate());
  when(employee.getIsManager()).thenReturn(true);
  when(employeeRepository.existsByEmailAndIdNot(request.email(),employeeId)).thenReturn(false);
  when(departmentRepository.findByIdAndOrganizationId(departmentId,orgId)).thenReturn(Optional.of(department));
  when(department.getStatus()).thenReturn(com.workpulse.department.enums.DepartmentStatus.ACTIVE);
  when(branchRepository.findByIdAndOrganizationId(branchId,orgId)).thenReturn(Optional.of(branch));
  when(branch.getStatus()).thenReturn(BranchStatus.ACTIVE);
  when(employeeRepository.existsByManager_Id(employeeId)).thenReturn(true);
  BusinessException exception=assertThrows(BusinessException.class,()->employeeService.update(employeeId,request));
  assertEquals("Reassign direct reports before removing this manager designation.",exception.getMessage());
  verify(employeeRepository,never()).save(any(Employee.class));
  verifyNoInteractions(auditLogService);
 }
 @Test void update_shouldPersistDepartment_whenRequestIsValid() {
  UUID orgId=UUID.randomUUID(),employeeId=UUID.randomUUID(),departmentId=UUID.randomUUID(),branchId=UUID.randomUUID();
  Organization organization=mock(Organization.class);
  Department department=mock(Department.class);
  Department oldDepartment=mock(Department.class);
  Branch branch=mock(Branch.class);
  Branch oldBranch=mock(Branch.class);
  EmployeeAssignmentHistory currentAssignment=mock(EmployeeAssignmentHistory.class);
  Employee employee=mock(Employee.class);
  UpdateEmployeeRequest request=new UpdateEmployeeRequest("Ada","Lovelace","ada@test.com","1","Engineer",LocalDate.of(2025,1,1),BigDecimal.TEN,departmentId,branchId,null,false);
  when(tenantService.getOrganizationId()).thenReturn(orgId);
  when(employeeRepository.findByIdAndOrganizationId(employeeId,orgId)).thenReturn(Optional.of(employee));
  when(employee.getEmail()).thenReturn(request.email());
  when(employeeRepository.existsByEmailAndIdNot(request.email(),employeeId)).thenReturn(false);
  when(employee.getSalary()).thenReturn(BigDecimal.TEN);
  when(employee.getIsManager()).thenReturn(false);
  when(assignmentHistoryRepository.findFirstByEmployee_IdAndOrganization_IdAndCurrentTrue(employeeId,orgId)).thenReturn(Optional.of(currentAssignment));
  when(currentAssignment.getBranch()).thenReturn(oldBranch);
  when(oldBranch.getId()).thenReturn(UUID.randomUUID());
  when(currentAssignment.getDepartment()).thenReturn(oldDepartment);
  when(oldDepartment.getId()).thenReturn(UUID.randomUUID());
  when(currentAssignment.getManager()).thenReturn(null);
  when(currentAssignment.getEffectiveFrom()).thenReturn(LocalDate.of(2025,1,1));
  when(departmentRepository.findByIdAndOrganizationId(departmentId,orgId)).thenReturn(Optional.of(department));
  when(department.getStatus()).thenReturn(com.workpulse.department.enums.DepartmentStatus.ACTIVE);
  when(branchRepository.findByIdAndOrganizationId(branchId,orgId)).thenReturn(Optional.of(branch));
  when(branch.getStatus()).thenReturn(BranchStatus.ACTIVE);
  when(employeeRepository.save(employee)).thenReturn(employee);
  when(employee.getId()).thenReturn(employeeId);
  when(employee.getFirstName()).thenReturn("Ada");
  when(employee.getLastName()).thenReturn("Lovelace");
  when(employee.getOrganization()).thenReturn(organization);
  when(organization.getId()).thenReturn(orgId);
  when(employee.getDepartment()).thenReturn(department);
  when(department.getId()).thenReturn(departmentId);
  when(employee.getBranch()).thenReturn(branch);
  when(branch.getId()).thenReturn(branchId);
  when(employee.getPhone()).thenReturn("1");
  when(employee.getJobTitle()).thenReturn("Engineer");
  when(employee.getHireDate()).thenReturn(request.hireDate());
  when(employee.getOrganization()).thenReturn(organization);
  when(organization.getTimezone()).thenReturn("Europe/Istanbul");
  when(employee.getStatus()).thenReturn(EmployeeStatus.ACTIVE);
  when(employee.getManager()).thenReturn(null);
  when(employee.getIsManager()).thenReturn(false);
  when(userRepository.findByEmployee_Id(employeeId)).thenReturn(Optional.empty());
  EmployeeResponse response=employeeService.update(employeeId,request);
  assertEquals(departmentId,response.departmentId());
  verify(employee).setDepartment(department);
  verify(employee).setBranch(branch);
  verify(currentAssignment).setEffectiveTo(LocalDate.now(java.time.ZoneId.of("Europe/Istanbul")).minusDays(1));
  verify(currentAssignment).setCurrent(false);
  verify(assignmentHistoryRepository).save(currentAssignment);
  verify(assignmentHistoryRepository).save(argThat(assignment ->
          departmentId.equals(assignment.getDepartment().getId())
                  && branchId.equals(assignment.getBranch().getId())
                  && Boolean.TRUE.equals(assignment.getCurrent())
  ));
  verify(employeeRepository).save(employee);
 }
 @Test void rehire_shouldCreateNewEmploymentPeriodAndInvitation_whenEmployeeIsInactive() {
  UUID orgId=UUID.randomUUID(),employeeId=UUID.randomUUID(),departmentId=UUID.randomUUID(),branchId=UUID.randomUUID();
  LocalDate rehireDate=LocalDate.of(2026,1,1);
  Organization organization=mock(Organization.class);
  Employee employee=mock(Employee.class);
  EmployeeEmploymentPeriod previousPeriod=mock(EmployeeEmploymentPeriod.class);
  Department department=mock(Department.class);
  Branch branch=mock(Branch.class);
  RehireEmployeeRequest request=new RehireEmployeeRequest(rehireDate,BigDecimal.valueOf(25000),departmentId,branchId,null,false);
  when(tenantService.getOrganizationId()).thenReturn(orgId);
  when(tenantService.getUserId()).thenReturn(UUID.randomUUID());
  when(employeeRepository.findByIdAndOrganizationId(employeeId,orgId)).thenReturn(Optional.of(employee));
  when(employee.getId()).thenReturn(employeeId);
  when(employee.getStatus()).thenReturn(EmployeeStatus.INACTIVE,EmployeeStatus.ACTIVE);
  when(employee.getOrganization()).thenReturn(organization);
  when(organization.getId()).thenReturn(orgId);
  when(organization.getTimezone()).thenReturn("Europe/Istanbul");
  when(previousPeriod.getCurrent()).thenReturn(false);
  when(previousPeriod.getEndDate()).thenReturn(null);
  when(previousPeriod.getEndDateEstimated()).thenReturn(true);
  when(previousPeriod.getStartDate()).thenReturn(LocalDate.of(2020,1,1));
  when(employmentPeriodRepository.findFirstByEmployee_IdAndOrganization_IdOrderByStartDateDesc(employeeId,orgId)).thenReturn(Optional.of(previousPeriod));
  when(salaryHistoryRepository.existsByEmployee_IdAndOrganization_IdAndEffectiveFrom(employeeId,orgId,rehireDate)).thenReturn(false);
  when(departmentRepository.findByIdAndOrganizationId(departmentId,orgId)).thenReturn(Optional.of(department));
  when(department.getStatus()).thenReturn(com.workpulse.department.enums.DepartmentStatus.ACTIVE);
  when(department.getId()).thenReturn(departmentId);
  when(branchRepository.findByIdAndOrganizationId(branchId,orgId)).thenReturn(Optional.of(branch));
  when(branch.getStatus()).thenReturn(BranchStatus.ACTIVE);
  when(branch.getId()).thenReturn(branchId);
  when(employeeRepository.save(employee)).thenReturn(employee);
  when(employee.getFirstName()).thenReturn("Ada");
  when(employee.getLastName()).thenReturn("Lovelace");
  when(employee.getEmail()).thenReturn("ada@test.com");
  when(employee.getPhone()).thenReturn("1");
  when(employee.getJobTitle()).thenReturn("Engineer");
  when(employee.getHireDate()).thenReturn(rehireDate);
  when(employee.getSalary()).thenReturn(request.salary());
  when(employee.getDepartment()).thenReturn(department);
  when(employee.getBranch()).thenReturn(branch);
  when(employee.getManager()).thenReturn(null);
  when(employee.getIsManager()).thenReturn(false);
  when(employee.getCreatedAt()).thenReturn(null);
  when(employee.getUpdatedAt()).thenReturn(null);
  when(salaryHistoryRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
  EmployeeResponse response=employeeService.rehire(employeeId,request);
  assertEquals(employeeId,response.id());
  verify(previousPeriod).setEndDate(rehireDate.minusDays(1));
  verify(employmentPeriodRepository).save(previousPeriod);
  verify(employmentPeriodRepository).save(argThat(period ->
          rehireDate.equals(period.getStartDate()) && Boolean.TRUE.equals(period.getCurrent())
  ));
  verify(assignmentHistoryRepository).save(argThat(assignment ->
          rehireDate.equals(assignment.getEffectiveFrom()) && Boolean.TRUE.equals(assignment.getCurrent())
  ));
  verify(employee).setStatus(EmployeeStatus.ACTIVE);
  verify(invitationService).resendInvitation(employeeId);
  verify(salaryHistoryRepository).save(any());
 }
}
