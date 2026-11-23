# Architecture

## Backend

Ana kod `backend/src/main/java/com/workpulse` altındadır. Domain paketleri (`employee`, `leave`, `payroll` vb.) controller, DTO, entity, mapper, repository ve service katmanlarına ayrılır. Örnek akış: `EmployeeController -> EmployeeServiceImpl -> EmployeeRepository`; entity/DTO dönüşümü `EmployeeMapper` ile yapılır.

Ortak parçalar: `common/entity` (`BaseEntity`, `AuditableEntity`), `common/security` (`TenantContext`, `TenantService`) ve `common/exception` (`GlobalExceptionHandler`). `PageResponse.from(Page<T>)` controller'larda sayfalı cevabı sarmalar; bazı controllerlar doğrudan `Page` döndürür (ör. Notification).

## Güvenlik ve tenant

`SecurityConfig` stateless oturum, JWT filtresi ve method security etkinleştirir. `JwtAuthenticationFilter`, Bearer token'dan kullanıcı/organization/role claim'lerini çıkarıp `TenantContext`e yerleştirir. `TenantService` burada tutulan `TenantInfo` üzerinden organization ve kullanıcıyı verir; servisler örneğin `findByIdAndOrganizationId` ile izolasyon uygular. Ayrıntı: [AUTH.md](AUTH.md).

## Frontend

`frontend/src` Vite React uygulamasıdır. `main.jsx` -> `AppProviders` -> Redux, React Query ve Router bağlar. Router yalnızca `/login` ve `/register` rotalarını içerir. `App.jsx` router tarafından kullanılmaz; bağımsız bir placeholder ekranıdır. Ayrıntı: [FRONTEND.md](FRONTEND.md).

## Dış sistemler

- PostgreSQL/JPA/Flyway.
- SMTP: `JavaMailSender`, `SpringTemplateEngine`, `templates/welcome.html`.
- Local file storage: göreli `uploads/documents` yolu (`FileStorageServiceImpl`).
- OpenAPI: `/swagger-ui`, `/api-docs`.

## Docker

`docker/docker-compose.yml`, PostgreSQL 17 (`postgres`) ve backend (`app`) başlatır. App `backend/Dockerfile` ile Maven build/JRE runtime çok aşamalı imajından oluşur ve `prod` profilini seçer. Compose env dosyasını `../frontend/.env` yolundan okur; bu isim/konum, root `.env` diyen README ile uyuşmaz. Frontend container yoktur.
