# Authentication and Authorization

## Mevcut akış

- `POST /api/v1/auth/register`: `AuthServiceImpl`, email yoksa organization'ı bulur, `UserMapper` ile ADMIN user oluşturur, BCrypt ile parolayı yazar. Bu akış Employee oluşturmaz ve User.employee set etmez.
- `POST /api/v1/auth/login`: `AuthenticationManager` ile doğrular, User'ı bulur, AUTH/LOGIN audit kaydı yazıp JWT döndürür.
- Çalışma ağacındaki `POST /api/v1/onboarding`: workspace+owner oluşturma akışıdır; SecurityConfig yalnız `/api/v1/auth/**`yi public tanıdığı için onboarding endpoint'i şu an authenticated ister. Bu onboarding için muhtemel erişim çelişkisidir.

## JWT ve Spring Security

`JwtService.generateToken` claim olarak `userId`, `organizationId`, `role`, subject=email, issued/expiration yazar. Expiration `jwt.expiration` (devde 86400000 ms). Refresh token implementation'ı mevcut değildir.

`JwtAuthenticationFilter` valid token'ı parse eder, `CustomUserDetailsService` ile kullanıcıyı yükler, `TenantInfo`yu ThreadLocal `TenantContext`e koyar, Spring Security authentication'ı authorities ile kurar. Filter sonunda context temizlenir. Geçersiz token, filtrede doğrudan hata cevabı yerine chain'e devam eder; sonuç downstream security davranışına bırakılır.

`SecurityConfig`: CSRF kapalı, stateless, HTTP Basic aktif, CORS yalnız `http://localhost:5173`; tüm `/api/v1/auth/**` dışı yollar authenticated. Endpoint/service seviyesinde bazı `@PreAuthorize` kontrolleri vardır. System `UserRole` (SUPER_ADMIN/ADMIN/MANAGER/EMPLOYEE) rol denetimini taşır. Database Role/Permission modeli vardır ancak `@PreAuthorize` ifadeleri granular permission kullanmaz.

## Tenant isolation

JWT'nin organization claim'i `TenantService.getOrganizationId()` kaynağıdır. Birçok repository sorgusu organization id ile filtrelenir. Global Organization/Permission ve bazı dashboard sorguları tenant dışı/global davranış gösterebilir; endpoint/service bazında kontrol edilmelidir.

## Hata/CORS

`GlobalExceptionHandler`: BusinessException 400, ResourceNotFoundException 404, validation 400 field map, EmailException 500, FileStorageException 400. Authentication-specific 401/403 JSON handler yoktur. CORS origin'i yalnız local Vite originidir.
