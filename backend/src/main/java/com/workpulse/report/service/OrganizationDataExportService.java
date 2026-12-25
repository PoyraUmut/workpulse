package com.workpulse.report.service;

import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.attendance.repository.AttendanceCorrectionRepository;
import com.workpulse.auth.entity.User;
import com.workpulse.branch.repository.BranchRepository;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.document.entity.Document;
import com.workpulse.document.repository.DocumentRepository;
import com.workpulse.document.storage.FileStorageService;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.leave.repository.LeaveBalanceEntryRepository;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.repository.OrganizationRepository;
import com.workpulse.payroll.repository.PayrollRepository;
import com.workpulse.payroll.repository.PayrollPeriodRepository;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@RequiredArgsConstructor
public class OrganizationDataExportService {

    private static final int PAGE_SIZE = 500;

    private final TenantService tenantService;
    private final AuditLogService auditLogService;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final BranchRepository branchRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveRepository leaveRepository;
    private final LeaveBalanceEntryRepository leaveBalanceEntryRepository;
    private final AttendanceRepository attendanceRepository;
    private final AttendanceCorrectionRepository attendanceCorrectionRepository;
    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final PayrollRepository payrollRepository;
    private final PayrollPeriodRepository payrollPeriodRepository;
    private final DocumentRepository documentRepository;
    private final FileStorageService fileStorageService;

    @Transactional
    public void writeExport(OutputStream outputStream) throws IOException {
        if (tenantService.getRole() != UserRole.ADMIN) {
            throw new AccessDeniedException("Only the organization owner can export organization data.");
        }

        User user = userRepository.findByIdAndOrganization_Id(
                tenantService.getUserId(), tenantService.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (!Boolean.TRUE.equals(user.getOrganizationOwner())) {
            throw new AccessDeniedException("Only the organization owner can export organization data.");
        }

        Organization organization = organizationRepository.findById(tenantService.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found."));
        auditLogService.log(AuditModule.REPORT, AuditAction.DOWNLOAD, organization.getId(),
                "Organization data export generated.");

        ZipOutputStream zip = new ZipOutputStream(outputStream, StandardCharsets.UTF_8);
            writeCsv(zip, "organization.csv", writer -> {
                writeRow(writer, "organization_id", "name", "email", "phone", "timezone", "currency", "status");
                writeRow(writer, organization.getId(), organization.getName(), organization.getEmail(),
                        organization.getPhone(), organization.getTimezone(), organization.getCurrency(),
                        organization.getStatus());
            });

            writePages(zip, "branches.csv", new String[]{"branch_id", "name", "address", "phone", "status", "created_at"},
                    pageable -> branchRepository.findAllByOrganizationId(organization.getId(), pageable),
                    (writer, branch) -> writeRow(writer,
                            branch.getId(), branch.getName(), branch.getAddress(), branch.getPhone(),
                            branch.getStatus(), branch.getCreatedAt()));

            writePages(zip, "departments.csv", new String[]{"department_id", "name", "description", "status", "created_at"},
                    pageable -> departmentRepository.findAllByOrganizationId(organization.getId(), pageable),
                    (writer, department) -> writeRow(writer,
                            department.getId(), department.getName(), department.getDescription(),
                            department.getStatus(), department.getCreatedAt()));

            writePages(zip, "users.csv", new String[]{"user_id", "email", "role", "assigned_role_id", "assigned_role_name", "enabled", "organization_owner", "employee_id", "created_at"},
                    pageable -> userRepository.findAllByOrganization_Id(organization.getId(), pageable),
                    (writer, account) -> writeRow(writer,
                            account.getId(), account.getEmail(), account.getRole(),
                            account.getAssignedRole() == null ? "" : account.getAssignedRole().getId(),
                            account.getAssignedRole() == null ? "" : account.getAssignedRole().getName(),
                            account.getEnabled(), account.getOrganizationOwner(),
                            account.getEmployee() == null ? "" : account.getEmployee().getId(),
                            account.getCreatedAt()));

            writePages(zip, "employees.csv", new String[]{"employee_id", "first_name", "last_name", "email", "phone", "job_title", "hire_date", "status", "salary", "is_owner", "is_manager", "department", "branch", "manager", "created_at"},
                    pageable -> employeeRepository.findAllByOrganizationId(organization.getId(), pageable),
                    (writer, employee) -> writeRow(writer,
                            employee.getId(), employee.getFirstName(), employee.getLastName(), employee.getEmail(),
                            employee.getPhone(), employee.getJobTitle(), employee.getHireDate(), employee.getStatus(),
                            employee.getSalary(), employee.getIsOwner(), employee.getIsManager(),
                            employee.getDepartment().getName(), employee.getBranch().getName(),
                            employee.getManager() == null ? "" : employee.getManager().getFullName(),
                            employee.getCreatedAt()));

            writePages(zip, "leaves.csv", new String[]{"leave_id", "employee_id", "employee_name", "leave_type", "start_date", "end_date", "total_days", "reason", "status", "approved_by", "approved_at", "created_at"},
                    pageable -> leaveRepository.findAllByEmployeeOrganizationId(organization.getId(), pageable),
                    (writer, leave) -> writeRow(writer,
                            leave.getId(), leave.getEmployee().getId(), leave.getEmployee().getFullName(),
                            leave.getLeaveType(), leave.getStartDate(), leave.getEndDate(), leave.getTotalDays(),
                            leave.getReason(), leave.getStatus(),
                            leave.getApprovedBy() == null ? "" : leave.getApprovedBy().getFullName(),
                            leave.getApprovedAt(), leave.getCreatedAt()));

            writePages(zip, "leave-balance-ledger.csv", new String[]{"entry_id", "employee_id", "employee_name", "leave_year", "entry_type", "days_delta", "leave_request_id", "description", "created_at"},
                    pageable -> leaveBalanceEntryRepository.findAllByOrganization_Id(organization.getId(), pageable),
                    (writer, entry) -> writeRow(writer,
                            entry.getId(), entry.getEmployee().getId(), entry.getEmployee().getFullName(),
                            entry.getLeaveYear(), entry.getEntryType(), entry.getDaysDelta(),
                            entry.getLeaveRequest() == null ? "" : entry.getLeaveRequest().getId(),
                            entry.getDescription(), entry.getCreatedAt()));

            writePages(zip, "attendance.csv", new String[]{"attendance_id", "employee_id", "employee_name", "work_date", "check_in", "check_out", "scheduled_start", "scheduled_end", "scheduled_break_minutes", "actual_break_minutes", "late_minutes", "working_minutes", "overtime_minutes", "overtime_approval_status", "overtime_decided_by_user_id", "overtime_decided_at", "status", "notes"},
                    pageable -> attendanceRepository.findAllByEmployeeOrganizationId(organization.getId(), pageable),
                    (writer, attendance) -> writeRow(writer,
                            attendance.getId(), attendance.getEmployee().getId(),
                            attendance.getEmployee().getFullName(), attendance.getWorkDate(),
                            attendance.getCheckIn(), attendance.getCheckOut(), attendance.getScheduledStartAt(),
                            attendance.getScheduledEndAt(), attendance.getScheduledBreakMinutes(),
                            attendance.getActualBreakMinutes(), attendance.getLateMinutes(),
                            attendance.getWorkingMinutes(), attendance.getOvertimeMinutes(),
                            attendance.getOvertimeApprovalStatus(), attendance.getOvertimeDecidedByUserId(),
                            attendance.getOvertimeDecidedAt(), attendance.getStatus(), attendance.getNotes()));

            writePages(zip, "attendance-corrections.csv", new String[]{"request_id", "attendance_id", "employee_id", "employee_name", "requested_check_in", "requested_check_out", "reason", "status", "decided_by_user_id", "decided_at", "decision_note", "created_at"},
                    pageable -> attendanceCorrectionRepository.findAllByOrganization_Id(organization.getId(), pageable),
                    (writer, correction) -> writeRow(writer,
                            correction.getId(), correction.getAttendance().getId(), correction.getEmployee().getId(),
                            correction.getEmployee().getFullName(), correction.getRequestedCheckIn(),
                            correction.getRequestedCheckOut(), correction.getReason(), correction.getStatus(),
                            correction.getDecidedByUserId(), correction.getDecidedAt(),
                            correction.getDecisionNote(), correction.getCreatedAt()));

            writePages(zip, "shifts.csv", new String[]{"assignment_id", "employee_id", "employee_name", "shift_name", "shift_start_time", "shift_end_time", "start_at", "end_at", "active", "created_at"},
                    pageable -> shiftAssignmentRepository.findAllByOrganization_Id(organization.getId(), pageable),
                    (writer, assignment) -> writeRow(writer,
                            assignment.getId(), assignment.getEmployee().getId(),
                            assignment.getEmployee().getFullName(), assignment.getShift().getName(),
                            assignment.getShift().getStartTime(), assignment.getShift().getEndTime(),
                            assignment.getStartAt(), assignment.getEndAt(), assignment.getActive(),
                            assignment.getCreatedAt()));

            writePages(zip, "payroll.csv", new String[]{
                            "payroll_id", "employee_id", "employee_name", "payroll_period", "base_salary",
                            "approved_overtime_minutes", "overtime_payment", "bonus", "meal_allowance",
                            "transport_allowance", "deduction", "gross_salary", "non_cash_benefits",
                            "net_salary", "tax_year", "worked_days", "sgk_base", "employee_sgk",
                            "employee_unemployment", "income_tax_base", "cumulative_income_tax_base",
                            "income_tax_before_exemption", "minimum_wage_income_tax_exemption", "income_tax",
                            "stamp_tax_before_exemption", "minimum_wage_stamp_tax_exemption", "stamp_tax",
                            "employer_sgk", "employer_unemployment", "employer_incentive_amount",
                            "employer_total_cost", "status", "payment_date"
                    },
                    pageable -> payrollRepository.findAllByEmployeeOrganizationId(organization.getId(), pageable),
                    (writer, payroll) -> {
                        var statutory = payroll.getStatutorySnapshot();
                        writeRow(writer,
                                payroll.getId(), payroll.getEmployee().getId(), payroll.getEmployee().getFullName(),
                                payroll.getPayrollPeriod(), payroll.getBaseSalary(), payroll.getApprovedOvertimeMinutes(),
                                payroll.getOvertimePayment(), payroll.getBonus(), payroll.getMealAllowance(),
                                payroll.getTransportAllowance(), payroll.getDeduction(), payroll.getGrossSalary(),
                                statutory == null ? "" : statutory.getNonCashBenefits(),
                                payroll.getNetSalary(),
                                statutory == null ? "" : statutory.getTaxYear(),
                                statutory == null ? "" : statutory.getWorkedDays(),
                                statutory == null ? "" : statutory.getSgkBase(),
                                statutory == null ? "" : statutory.getEmployeeSgk(),
                                statutory == null ? "" : statutory.getEmployeeUnemployment(),
                                statutory == null ? "" : statutory.getIncomeTaxBase(),
                                statutory == null ? "" : statutory.getCumulativeIncomeTaxBase(),
                                statutory == null ? "" : statutory.getIncomeTaxBeforeExemption(),
                                statutory == null ? "" : statutory.getMinimumWageIncomeTaxExemption(),
                                statutory == null ? "" : statutory.getIncomeTax(),
                                statutory == null ? "" : statutory.getStampTaxBeforeExemption(),
                                statutory == null ? "" : statutory.getMinimumWageStampTaxExemption(),
                                statutory == null ? "" : statutory.getStampTax(),
                                statutory == null ? "" : statutory.getEmployerSgk(),
                                statutory == null ? "" : statutory.getEmployerUnemployment(),
                                statutory == null ? "" : statutory.getEmployerIncentiveAmount(),
                                statutory == null ? "" : statutory.getEmployerTotalCost(),
                                payroll.getStatus(), payroll.getPaymentDate());
                    });

            writePages(zip, "payroll-periods.csv", new String[]{"period_id", "year", "month", "status", "closed_at", "closed_by_user_id", "created_at"},
                    pageable -> payrollPeriodRepository.findAllByOrganization_Id(organization.getId(), pageable),
                    (writer, period) -> writeRow(writer,
                            period.getId(), period.getYear(), period.getMonth(), period.getStatus(),
                            period.getClosedAt(), period.getClosedByUserId(), period.getCreatedAt()));

            writeDocumentManifest(zip, organization.getId());
            writeDocuments(zip, organization.getId());
            writeCsv(zip, "export-metadata.csv", writer -> writeRow(writer,
                    "generated_at_utc", "organization_id", "format", "included_data",
                    LocalDateTime.now(ZoneOffset.UTC), organization.getId(), "CSV and original document files",
                    "organization, branches, departments, user accounts, employees, leaves, leave balance ledger, attendance, attendance corrections, all shift assignments, payroll, payroll periods, document manifest and files"));
        zip.finish();
        zip.flush();
    }

    private void writeDocumentManifest(ZipOutputStream zip, java.util.UUID organizationId) throws IOException {
        writePages(zip, "documents.csv", new String[]{"document_id", "employee_id", "employee_name", "file_name", "file_type", "file_size", "category", "archive_path", "created_at"},
                pageable -> documentRepository.findAllByOrganizationId(organizationId, pageable),
                (writer, document) -> writeRow(writer,
                        document.getId(), document.getEmployee().getId(), document.getEmployee().getFullName(),
                        document.getFileName(), document.getFileType(), document.getFileSize(),
                        document.getCategory(), "documents/" + document.getId() + "_" + safeFileName(document.getFileName()),
                        document.getCreatedAt()));
    }

    private void writeDocuments(ZipOutputStream zip, java.util.UUID organizationId) throws IOException {
        int pageNumber = 0;
        Page<Document> page;
        do {
            Pageable pageable = PageRequest.of(pageNumber++, PAGE_SIZE, Sort.by("createdAt").ascending());
            page = documentRepository.findAllByOrganizationId(organizationId, pageable);
            for (Document document : page.getContent()) {
                String entryName = "documents/" + document.getId() + "_" + safeFileName(document.getFileName());
                zip.putNextEntry(new ZipEntry(entryName));
                Resource resource = fileStorageService.load(document.getStoredFileName());
                try (var input = resource.getInputStream()) {
                    input.transferTo(zip);
                }
                zip.closeEntry();
            }
        } while (page.hasNext());
    }

    private <T> void writePages(
            ZipOutputStream zip,
            String entryName,
            String[] headers,
            Function<Pageable, Page<T>> query,
            BiConsumer<BufferedWriter, T> rowWriter
    ) throws IOException {
        zip.putNextEntry(new ZipEntry(entryName));
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(zip, StandardCharsets.UTF_8));
        writeRow(writer, (Object[]) headers);
        int pageNumber = 0;
        Page<T> page;
        do {
            page = query.apply(PageRequest.of(pageNumber++, PAGE_SIZE, Sort.by("createdAt").ascending()));
            for (T item : page.getContent()) {
                rowWriter.accept(writer, item);
            }
            writer.flush();
        } while (page.hasNext());
        zip.closeEntry();
    }

    private void writeCsv(ZipOutputStream zip, String entryName, java.util.function.Consumer<BufferedWriter> content)
            throws IOException {
        zip.putNextEntry(new ZipEntry(entryName));
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(zip, StandardCharsets.UTF_8));
        content.accept(writer);
        writer.flush();
        zip.closeEntry();
    }

    private void writeRow(BufferedWriter writer, Object... values) {
        try {
            for (int index = 0; index < values.length; index++) {
                if (index > 0) {
                    writer.write(',');
                }
                writer.write(escapeCsv(values[index]));
            }
            writer.write("\r\n");
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to write export data.", exception);
        }
    }

    private String escapeCsv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (!(value instanceof Number) && startsWithSpreadsheetFormula(text)) {
            text = "'" + text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private boolean startsWithSpreadsheetFormula(String text) {
        int index = 0;
        while (index < text.length()) {
            char character = text.charAt(index);
            if (Character.isWhitespace(character) || Character.isSpaceChar(character) || character == '\uFEFF') {
                index++;
            } else {
                break;
            }
        }
        return index < text.length() && "=+-@".indexOf(text.charAt(index)) >= 0;
    }

    private String safeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "document";
        }
        return fileName.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}
