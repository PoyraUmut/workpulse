# WorkPulse AI Context

WorkPulse, 10–200 çalışanlı küçük ve orta ölçekli şirketler için çok kiracılı bir HR/workforce-management API ve başlangıç aşamasındaki React yönetim arayüzüdür. Backend; çalışan, departman, izin, devam, bordro, performans, belge, bildirim, ayar ve rapor süreçlerini sağlar.

## Teknoloji ve yapı

- Backend: Java 21, Spring Boot 3.5.16, Maven, Spring Data JPA, Spring Security, PostgreSQL, Flyway, JUnit 5/Mockito.
- Frontend: React 19, Vite 8, React Router, Redux Toolkit, TanStack React Query, Axios, React Hook Form.
- Dağıtım: PostgreSQL 17 + Spring Boot için Docker Compose; frontend Compose'a dahil değildir.

Backend katmanları gerçek kodda `controller -> service -> repository -> entity` şeklindedir. Request/response DTO'ları ve statik mapper'lar domain paketlerinde tutulur. JWT filtresi `TenantContext`e tenant bilgisini koyar; tenant-aware servis/repository sorguları bunu kullanır.

## Okuma sırası

1. Bu dosya ve [CURRENT_STATE.md](CURRENT_STATE.md)
2. [ARCHITECTURE.md](ARCHITECTURE.md), [DOMAIN.md](DOMAIN.md), [AUTH.md](AUTH.md)
3. Yapılacak işin alanına göre [API.md](API.md), [DATABASE.md](DATABASE.md), [FRONTEND.md](FRONTEND.md)
4. Değişiklik öncesi [DEVELOPMENT.md](DEVELOPMENT.md) ve [ROADMAP.md](ROADMAP.md)

## Dosya rehberi

- `ARCHITECTURE.md`: paketler, katmanlar, entegrasyonlar.
- `DOMAIN.md`: entity ilişkileri ve iş kuralları.
- `DATABASE.md`: Flyway, şema ve gözlenen şema/kod farkları.
- `API.md`: controller'lardan çıkarılmış endpoint envanteri.
- `AUTH.md`: JWT, Security, RBAC ve tenant akışı.
- `FRONTEND.md`: React uygulamasının bugünkü durumu.
- `DEVELOPMENT.md`: değişiklik yapacak AI kuralları.
- `ROADMAP.md`: plan ile uygulamanın ayrımı.
- `CURRENT_STATE.md`: bugünkü durum ve kritik riskler.

## Değişmez kavramsal kural

`Organization`, `User` ve `Employee` farklı domain kavramlarıdır. User ile Employee aynı şey değildir. Mevcut çalışma ağacında `User.employee` nullable bir `@OneToOne` ilişkidir; bir organization owner'ının otomatik olarak Employee olması genel bir zorunluluk değildir. Onboarding akışı bugün owner için bir Employee oluşturur, ancak bu akış bu kavramları eşitlemek için gerekçe değildir. Mevcut kod açıkça zorunlu kılmadıkça bu ayrımı koru.

## Mimari kurallar

- Tenant sorgularında `TenantService`/tenant-aware repository kalıbını koru.
- DTO, mapper, service ve repository mevcut imzalarını okumadan yeni API varsayma.
- Flyway kullanan şema değişikliği yeni migration gerektirir; `ddl-auto=validate` şemayı üretmez.
- `@PreAuthorize` ile SecurityFilterChain kurallarını birlikte değerlendir.
- Bu dokümanlardaki `planned` maddeleri implementation değildir.
