# Domain Model

Tüm entity'ler UUID id'li `AuditableEntity`den türemiştir (`createdAt`, `updatedAt`).

## Temel ilişki ağacı

```text
Organization
├─ Departments ─ Employees
├─ Users (assignedRole nullable, employee nullable)
├─ Roles ─< role_permissions >─ Permissions
├─ OrganizationSettings (one-to-one)
├─ Holidays, Shifts, AuditLogs, Notifications, Documents
└─ InvitationTokens -> Employee

Employee -> Attendance, LeaveRequest, Payroll, PerformanceReview, Document
```

## Domainler

- **Organization**: tenant/company; name, email, phone, timezone, currency, status ve departments koleksiyonu. E-posta benzersizdir.
- **User**: giriş hesabı; email, BCrypt parola, enum `UserRole`, enabled, Organization, nullable `assignedRole` ve çalışma ağacında nullable `employee`. User ve Employee ayrıdır.
- **Employee**: person kaydı; ad, email, telefon, unvan, işe giriş, maaş, status, organization, department. Çalışma ağacında `isOwner` alanı vardır.
- **Department**: organization'a ait name, description, `ACTIVE/PASSIVE`; aynı organization'da isim tekrarı engellenir.
- **Role/Permission**: organization'a ait Role, permissions many-to-many; Permission global name/description kaydıdır. System role silinemez. `UserRole` method security için ayrı enumdur; database Role permission modeli method security'de doğrudan kullanılmıyor.
- **Attendance**: Employee + work date, check-in/out, çalışma/overtime dakika, durum. Aynı employee/date benzersizdir; check-out bir kez yapılır.
- **LeaveRequest**: Employee, leave type/status, start/end, day count, reason, approval metadata. Organization employee üzerinden gelir.
- **Payroll**: Employee, period, salary bileşenleri ve `PayrollStatus`; aynı employee/period servisle kontrol edilir.
- **PerformanceReview**: employee/reviewer, period, score/comment ve status; employee/reviewer employee FK'larıdır.
- **Document**: Employee ve Organization, dosya metadata/path/category. Yerel disk deposu kullanır.
- **Notification**: User ve Organization, title/message/type/read state/readAt.
- **Holiday/Shift**: Organization-a bağlı calendar/çalışma tanımları; Shift delete fiziksel silmek yerine `active=false` yapar.
- **AuditLog**: Organization, user id/email (User FK değil), module/action/entity id/description/ip.
- **OrganizationSettings**: Organization için one-to-one çalışma saatleri, izin, payroll ve dil ayarları.
- **InvitationToken**: çalışma ağacında eklenmiş; organization/employee, token, expiresAt, used. V2 migration ile yaratılır.
- **Onboarding**: entity değildir; `OnboardingServiceImpl` workspace, varsayılan ayar/roller, `General` department, owner Employee ve owner User yaratır.

## Mevcut durum notu

Onboarding/invitation dosyaları çalışma ağacında eklenmiş/değişmiş fakat commitlenmemiştir. Invitation service, mevcut `EmailService` arayüzünde bulunmayan `send(...)` metodunu çağırıyor; bu state derleme riski taşır. Bu doküman mevcut çalışma ağacını tarif eder, bu riski çözmez.
