# Database

## Konfigürasyon

PostgreSQL kullanılır. Dev varsayılanları `application.properties`te localhost:5432/workpulse/workpulse/workpulse; `application-prod.properties` `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` ve mail/JWT değişkenlerini bekler. JPA `ddl-auto=validate`; şema Flyway tarafından sağlanmalıdır.

## Migrations

1. `V1__init_clean.sql`: PostgreSQL dump biçiminde başlangıç şeması; organizations, users, departments, employees, attendances, leaves, payrolls, performance reviews, roles/permissions, documents, notifications, settings, audit vb. tabloları, constraints/indexleri içerir.
2. `V2__alter_users_and_invitations.sql`: `employees.is_owner`, nullable `users.employee_id` FK ve `invitation_tokens` tablosu/indexlerini ekler.

Mevcut migration klasöründe yalnızca bu iki migration vardır. Seed data için Java `PermissionDataInitializer`, permission sabitlerini mevcut değilse ekler; organization varsayılan role/settings verisi servis üzerinden yaratılır.

## Önemli ilişkiler ve kurallar

- Tenant FK'ları: departments, employees, roles, shifts, holidays, documents, notifications, organization_settings, audit_logs ve invitation_tokens Organization'a bağlıdır.
- Employee, department ve organization FK'larına; attendance/leave/payroll/document/performance kayıtları Employee FK'sına bağlıdır.
- `roles` için `(organization_id, name)`, `holidays` için `(organization_id, holiday_date, name)`, attendance için employee/work-date unique constraint vardır.
- `role_permissions` Role-Permission eşlemesini taşır.
- V2 `users.employee_id` nullable'dır; User-Employee bağlantısı zorunlu değildir.

## Gözlenen uyumsuzluk/riskler

- V1 bir pg_dump olarak üretilmiştir; normal elle yazılmış Flyway migration değildir ama mevcut Flyway başlangıç migration'ıdır.
- V2'nin eklediği field/tablolar çalışma ağacındaki `User`, `Employee`, `InvitationToken` ile uyumludur. Bu dosyaların uncommitted olması sürümleme riskidir.
- Entity'ler `validate` modunda olduğundan entity değişiklikleri migrate edilmeden runtime'da başarısız olur.
