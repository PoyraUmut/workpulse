# WorkPulse — Codex Handoff / Sonlandırma Talimatı

**Belge tarihi:** 2026-12-27  
**Tek kaynak dal:** main  
**Son depo HEAD'i:** e682110c4a7473ce597de90de515228774b4abb1 (bu devir belgesindeki son commit; dokümantasyon güncellemesi).  
**Kod doğrulama baseline'ı:** c3e13d73f369cd5d957cb65ff2a161aeeae5c8f8  
**Başlangıç CI kanıtı:** Backend CI 52163280122, Frontend CI 52163280055, Deployment Validation 52163280150, Backup Restore Validation 52163280113 — dördü de başarılı.

## 1. Codex için ilk okuma sırası

Başlamadan önce şu dosyaları sırayla oku:

1. AGENTS.md — bağlayıcı çalışma kuralları.
2. README.md — ürün, teknoloji ve kurulum özeti.
3. docs/ai/GO_LIVE_REMAINING_25.md — kalan işlerin tek ve bağlayıcı listesi.
4. docs/ai/CURRENT_STATE.md — mevcut kodun gerçek durumu ve bilinen sınırlamalar.
5. docs/ai/DEVELOPMENT.md ve docs/ai/TESTING.md — geliştirme/test kuralları.
6. docs/operations/LEGACY_DATABASE_MIGRATION_RUNBOOK.md — ilk iş.
7. docs/operations/PILOT_ACCEPTANCE.md — ofis ve vardiya aylık planlama dahil pilot kabulü.
8. docs/operations/PRODUCTION_OPERATIONS.md — canlı ortam, R2/SMTP, yedek ve işletim.
9. docs/operations/LEGAL_REVIEW_CHECKLIST.md — uzman incelemesi; Codex hukuki onay veremez.

Belgeler arasında çelişki görürsen yeni özellik veya varsayım üretme. Önce kaynak kodu, migration dosyaları ve güncel CI sonuçlarıyla gerçeği tespit et; çelişkiyi bu belge ve ilgili durum belgesinde düzelt.

## 2. Tamamlandı — yeniden geliştirme

Aşağıdaki işler kod ve/veya otomatik doğrulama bakımından tamamlanmıştır. Sırf yeniden incelemek, test sayısını artırmak veya mimariyi değiştirmek için açma:

- [x] Temel HR SaaS modülleri ve modüler monolit yapı.
- [x] Çok kiracılı organizasyon veri modeli ve MVP tenant izolasyonu.
- [x] Kimlik doğrulama ve Owner/Admin MFA kapsamı. Genel güvenlik sertleştirmesi tekrar başlatılmayacak.
- [x] Çalışan yaşam döngüsü, işten ayrılma ve yeniden işe alım geçmişi.
- [x] İzin, vardiya, puantaj, bordro, belge, abonelik ve organizasyon iş akışlarının mevcut MVP kapsamı.
- [x] 2026 bordro MVP kapsamı. Yeni bordro özelliği/2027 parametresi ekleme; yalnızca tekrarlanabilir P0/P1 hesaplama kusurunu düzelt.
- [x] Aylık iş gücü planlama kodu: ofis ve vardiya çalışan modları, çalışma günleri, şube/departman/çalışma modu/çalışan filtreleri ve dashboard özeti. Kod kapsamını yeniden yazma; yalnızca pilotta kanıtlanan P0/P1 kusurunu düzelt.
- [x] Flyway V1–V51 migration zinciri ve V40→V51 temsilî CI fixture'ı. Bu fixture gerçek eski müşteri veritabanının sürümünü göstermez.
- [x] S3 uyumlu nesne deposu adaptörü, LocalStack CI doğrulaması ve Cloudflare R2'ye geçiş altyapısı.
- [x] SMTP/Mailpit CI doğrulaması.
- [x] Şifreli PostgreSQL + nesne deposu backup/restore otomasyonu ve CI kurtarma doğrulaması.
- [x] Üretim Docker imajı ve Nginx örnek yapılandırmasının otomatik doğrulaması.
- [x] Migration, üretim işletimi, pilot kabulü ve hukuki inceleme için manuel runbook/checklist belgeleri.

**Önemli:** Kod/CI tamamlandı demek gerçek eski DB geçişi, gerçek R2/SMTP, gerçek sunucu, gerçek yedek geri yükleme veya pilotun tamamlandığı anlamına gelmez.

## 3. Hâlâ açık — yalnızca bu teslimat

Bağlayıcı kalan liste ve ağırlıklar docs/ai/GO_LIVE_REMAINING_25.md içindedir. Toplam kalan planlama ağırlığı %25'tir. Gerçek kabul kanıtı olmadan hiçbir ağırlığı kapatma.

### Aşama 1 — Eski veritabanından geçiş provası (ilk öncelik)

- Gerçek eski DB'nin PostgreSQL ve Flyway başlangıç sürümünü keşfet; V40 varsayma.
- Orijinal DB'ye migration uygulama. Önce tutarlı yedek al, yedeği doğrula ve izole klona geri yükle.
- Mümkünse kişisel/ücret verilerini ilişkileri bozmayacak biçimde maskele.
- Klonda güncel uygulama/Flyway zincirini çalıştır; son sürüm V51 olmalı (kaynak zaten V51 ise migration atlanır, uyumluluk doğrulanır).
- Çalışan, şube, departman, kullanıcı bağlantısı, istihdam geçmişi, vardiya, puantaj, izin, bordro, bordro dönemi ve belge metadata kayıtlarını migration öncesi/sonrası karşılaştır.
- Özellikle V45–V51 backfill varsayımlarını runbook'taki notlara göre denetle. Bilinmeyen eski veriyi tahmin ederek doldurma.
- Migration ve uygulama smoke testlerini kaydet. Başarısızsa klonu at; tahmini downgrade veya orijinal DB üzerinde düzeltme yapma.
- Gerçek kaynak DB'ye cutover ancak prova raporu ve açık kullanıcı onayı sonrası.

### Aşama 2 — Aylık iş gücü planlaması ve ofis/vardiya kabulü

- Kod geliştirmesine başlama; mevcut özelliği gerçekçi test verisiyle doğrula.
- En az bir standart mesai ofis senaryosu ve bir vardiyalı işletme senaryosu çalıştır.
- Ay, şube, departman ve çalışan filtrelerini; çalışma günleri, izin, istihdam tarihleri, vardiya atamaları, geceyi aşan vardiyalar, eksik puantaj ve dönem kapanışını doğrula.
- Bilinen sınırlama: şube/departman filtresi seçilen ay için çalışanın gün gün tarihsel atamasını yeniden kurmaz; mevcut birincil atamayı kullanır. Bu sınırlama pilotu engellemiyorsa yeni tarihsel raporlama kapsamı ekleme.
- Yanlış beklenen çalışan günü, hatalı devamsızlık, çakışan vardiya veya yanlış çalışma saati gibi kanıtlanmış P0/P1 kusurlarını en küçük değişiklikle düzelt.
- Kabul kanıtını PILOT_ACCEPTANCE.md ve go-live planına kaydet.

### Aşama 3 — Canlı ortam ve servisler

- PRODUCTION_OPERATIONS.md sırasıyla Linux host, PostgreSQL/backend Compose, ayrı frontend static deployment, DNS/TLS/Nginx ve HTTPS smoke testlerini uygula.
- Gerçek R2 bucket/token ile yükle/indir/sil ve uygulama belge akışını doğrula.
- Gerçek SMTP ile davet/bildirim/teslim edilebilirlik/başarısızlık-yeniden deneme akışını doğrula.
- Günlük backup systemd timer'ını kur. Backup betiği snapshot sırasında backend'i geçici durdurur; bakım penceresini ve kesinti süresini ölç/kaydet.
- Şifreli yedeğin off-site kopyasını ayrıca kur; yalnızca host üzerindeki kopyayı off-site kabul etme.
- İzole gerçek restore provası, RPO ≤24 saat ve RTO ≤8 saat kanıtı, monitoring/alert teslim testi ve olay müdahale provası yap.
- Gerçek servis/hesap/host erişimi yoksa bu aşamayı beklemede bırak; simüle edilmiş testleri canlı kabul diye sunma.

### Aşama 4 — Uzman incelemesi ve son release gate

- KVKK, iş hukuku/çalışma süresi ve 2026 bordro parametrelerini yetkili uzmanlara incelet; Codex hukuki uygunluk kararı veremez.
- P0/P1 açık kusur kalmadığını doğrula.
- Son CI, gerçek migration raporu, canlı servis testleri, restore/monitoring kanıtı ve pilot imzalarını kaydet.
- Release/pilot kararını ve bilinen P2/P3 risklerini yazılı hale getir.

## 4. Çalışma sırası ve çalışma şekli

1. Önce git status, git branch --show-current, git log -1 ve remote durumunu kontrol et. Kirli working tree varsa kullanıcı değişikliklerini ezme.
2. Başlangıç commit'inin main üzerindeki güncel SHA olduğunu doğrula; chat'teki eski SHA'lara güvenme.
3. Kullanıcı tarafından sağlanan gerçek veritabanı, sunucu ve servis erişimi varsa yalnızca ilgili runbook'u uygula. Erişim yoksa güvenli hazırlık/otomasyon yap; dış dünyada yapılmış gibi raporlama.
4. Bir seferde tek aşama. Önce mevcut davranışı ve ilgili testleri incele; sonra en küçük düzeltmeyi yap.
5. Her değişiklikten sonra ilgili odaklı testleri çalıştır; aşama sonunda gerekli backend/frontend/CI kontrollerini çalıştır. Başarısız testleri gizleme veya silerek yeşile çevirme.
6. Her anlamlı aşamada ilgili dokümanları güncelle. README, CURRENT_STATE ve GO_LIVE_REMAINING_25 içindeki commit/CI bilgilerini güncel tut.
7. Secret, gerçek çalışan verisi, .env, yedek, kişisel belge veya production dump'ını Git'e/issue'ya/log'a koyma.
8. Tek bir kısa ömürlü çalışma dalı kullan; gereksiz yeni branch/PR yığını oluşturma. Değişiklikleri odaklı commit'le. main dalına force push yapma; kullanıcı onayı olmadan koruma/branch ayarlarını değiştirme.
9. Bir işi tamamlandı işaretlemek için kod + gerekli test + kabul kanıtı bulunmalı. Yalnızca doküman veya CI yeşili gerçek ortam kabulünü kapatmaz.

## 5. Codex'in yapmaması gerekenler

- Yeni HR modülü, ürün özelliği, mobil uygulama, mikroservis veya altyapı teknolojisi eklemek.
- Tenant izolasyonu/MFA/güvenliği baştan tasarlamak veya kapsamı genişletmek.
- Bordroyu yeniden tasarlamak, 2027 mevzuat parametresi uydurmak veya uzman yerine geçmek.
- Aylık iş gücü planlamasını yeniden yazmak.
- Gerçek veritabanı üzerinde ilk migration denemesi yapmak.
- Gerçek kullanıcı verisini, secret'ları veya production dosyalarını dışarı taşımak.
- Testleri sırf yeşil olsun diye kaldırmak, gevşetmek veya atlamak.
- Kullanıcıdan daha önce kararlaştırılmış ürün kararlarını tekrar tekrar sormak.
- Yüzde ilerlemesini tahmin ederek yükseltmek.

## 6. Codex'in her aşama sonunda raporu

- **Aşama:** Migration / Workforce pilot / Production / Release
- **Yapılan:** Somut dosya, kod, komut ve işlem.
- **Kanıt:** Test/CI run kimliği, migration raporu, çıktı veya pilot sonucu.
- **Tamamlandı:** Yalnızca kabul ölçütü kanıtlanan alt işler.
- **Açık kaldı:** Erişim, veri, sağlayıcı, uzman veya kullanıcı kararı bekleyen işler.
- **Risk/geri dönüş:** Veri etkisi, kesinti, rollback/restore yolu.
- **Commit:** SHA ve dal.
- **Go-live ağırlığı:** Yalnızca kanıtla kapatılan ağırlık; kanıt yoksa değişmez.

Başlangıçta bilgisayarsız hazırlıkların ve CI kanıtlarının mevcut olduğunu kabul et; bu işleri tekrar yapma. Öncelik gerçek migration provasıdır.
