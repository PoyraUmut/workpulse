# WorkPulse — Go-Live için Kalan İşler

**Karar tarihi:** 2026-12-26  
**Kod tabanı:** `main` — `c3e13d73f369cd5d957cb65ff2a161aeeae5c8f8` (2026-12-27 güncel doğrulanmış başlangıç commit'i)  
**Güncel CI kanıtı:** Bu commit için Backend CI (`52163280122`), Frontend CI (`52163280055`), Deployment Validation (`52163280150`) ve Backup Restore Validation (`52163280113`) tamamlandı ve başarılı oldu. Önceki `e3417f9` test ayrıntıları tarihsel kanıt olarak aşağıdaki kayıtlarda korunur. Backend CI; unit testleri, LocalStack S3 uyumluluk testleri ve backend-connected browser E2E adımlarını da başarıyla tamamladı. Frontend CI browser E2E ve lint/build adımlarını başarıyla tamamladı.

**Ürün durumu:** Ana MVP geliştirmesi tamamlanma aşamasında; kontrollü pilot ve canlıya geçiş henüz doğrulanmadı.

## Kapsam kilidi — bundan sonraki tek çalışma listesi

Bu belge WorkPulse'un hayata geçmesi için kalan işlerin tek ve bağlayıcı listesidir. Bundan sonraki geliştirme çalışmaları yalnızca aşağıdaki maddelerden biriyle doğrudan ilgili olabilir.

**Kapsam dışı / tekrar açılmayacak işler:**
- Yeni HR modülü veya yeni ürün özelliği geliştirmek.
- Yeni mimari, mikroservis, kuyruk, veritabanı veya altyapı teknolojisi eklemek.
- Genel güvenlik sertleştirmesini tekrar başlatmak. Mevcut MVP kimlik doğrulama, MFA ve tenant izolasyonu kapsamı kapalıdır.
- 2026 bordro kapsamını yeniden tasarlamak veya yeni bordro özellikleri eklemek. Yalnızca tekrarlanabilir hesaplama/iş akışı hatası düzeltilir. 2027 bordrosu tam resmi parametreler ve uzman incelemesi olmadan açılmaz.
- Aylık iş gücü planlamayı yeniden geliştirmek. Kod ve CI kapsamı tamamlanmıştır; yalnızca aşağıdaki pilot kabul testlerinde bulunan gerçek kusurlar düzeltilir.
- Sırf test sayısını artırmak, dokümantasyon biçimlendirmek veya yüzdeyi yükseltmek için çalışma yapmak.
- Aşağıdaki go-live maddeleriyle ilgisi olmayan refactor, performans cilası veya arayüz değişikliği.

Bir P0/P1 kusur bulunursa yalnızca kusuru giderecek en küçük değişiklik yapılır. Yeni kapsam eklemek için kullanıcının açık onayı gerekir.

## Kalan %25 — ağırlıklı iş planı

Bu yüzdeler satır sayısı veya harcanan zaman değil, kalan MVP teslimat kapsamının planlama ağırlıklarıdır. Toplamı tam olarak %25'tir. Bir madde ancak kabul ölçütleri kanıtlandığında tamamlanmış sayılır.

| Ağırlık | Kalan iş | Tamamlanma / kabul ölçütü |
|---:|---|---|
| **%3** | **Eski veritabanından yeni sürüme geçiş provası** | **CI kısmı tamamlandı.** Temsilî V40→V51 PostgreSQL fixture'ı mevcut shift, attendance, leave, payroll, payroll period ve document metadata kayıtlarıyla genişletildi; V50/V51 varsayılanları ve kayıtların korunması doğrulanıyor. Güncel doğrulama commit'i `e3417f9` üzerinde Backend CI başarılı; migration fixture'ı V40→V51 testini içerir. Kalan: bilgisayar/sunucu erişimi olduğunda gerçek eski veritabanının yedeklenmiş ve maskelenmiş kopyasında migration provası; satır sayıları, ilişkiler ve bordro geçmişi karşılaştırması. Orijinal veriye ilk deneme yapılmaz.
| **%5** | **Canlı uygulama kurulumu** | **Bilgisayarsız CI hazırlığı tamamlandı:** backend üretim Docker imajı başarıyla build edildi; örnek Nginx TLS reverse-proxy yapılandırması `nginx -t` ile doğrulandı (`de3350b`, Deployment Validation başarılı). Bu CI, gerçek sunucuda container çalıştırma veya uygulama health check kanıtı değildir. Kalan: gerçek sunucuda backend, frontend, PostgreSQL, domain, DNS, TLS/Nginx, CORS ve gerekli ortam değişkenlerini yapılandırmak; backend ve veritabanı portlarını internete doğrudan açmadan HTTPS üzerinden giriş ve `/actuator/health` kontrolünü yapmak. |
| **%3** | **Gerçek servis bağlantıları** | **Bilgisayarsız otomatik uyumluluk testleri mevcut:** LocalStack ile S3 uyumlu yükleme/indirme/silme ve hata davranışı; Mailpit ile SMTP taşıma testi CI'da çalışacak şekilde tanımlıdır ve önceki başarılı Backend CI baseline'ında kapsanmıştır. Kalan: gerçek Cloudflare R2 bucket ve yalnızca o bucket'a kapsamlı token ile yükleme/indirme/silme/erişim reddi; gerçek SMTP sağlayıcısıyla davet, bildirim, teslim edilebilirlik ve hata/yeniden deneme akışı. Sağlayıcı parolaları Git'e veya sohbete konmaz. |
| **%4** | **Yedekleme ve geri yükleme operasyonu** | **Bilgisayarsız CI provası tamamlandı:** `e3417f9` commit'indeki Backup Restore Validation (`52162715513`) LocalStack S3 + PostgreSQL üzerinde şifreli yedek oluşturdu; DB ve nesne deposu değiştirildikten sonra geri yüklemeyi doğruladı; yedek sonrası eklenen nesnenin silindiğini ve bozuk yedeğin reddedildiğini kanıtladı. Tüm adımlar başarılı. Kalan: gerçek sunucuda günlük systemd zamanlayıcısını etkinleştirmek, şifreleme parolasını çevrimdışı güvenceye almak, off-site kopya/saklama politikasını kurmak ve izole gerçek geri yükleme provasında bütünlük/kayıt sayılarını doğrulamak. Ölçülen RPO en fazla 24 saat, RTO en fazla 8 saat olmalıdır. |
| **%2** | **Üretim izleme ve işletim hazırlığı** | **Bilgisayarsız dokümantasyon hazırlığı tamamlandı:** `docs/operations/PRODUCTION_OPERATIONS.md` sağlık kontrolü, Docker/DB log inceleme, yedek zamanlayıcısı/freshness kontrolü, host kaynak kontrolleri, olay müdahalesi ve secret rotasyonu prosedürlerini tanımlar. Kalan: gerçek sunucuda sağlayıcı tabanlı disk/CPU/RAM/container/API/DB/yedek/SMTP/R2 alarmlarını kurmak; alarmları kontrollü tetikleyip doğru operatöre ulaştığını kanıtlamak; olay ve kurtarma prosedürünü gerçek ortamda prova etmek. |
| **%4** | **Kritik kullanıcı yolculukları ve pilot kabulü** | **Bilgisayarsız hazırlık tamamlandı:** `docs/operations/PILOT_ACCEPTANCE.md` ofis ve vardiyalı işletme için ortak kurulum/davet, izin, devam, dönem kapanışı, aylık vardiya planı, bordro görünürlüğü, belge erişimi, hata önem dereceleri ve imza ölçütlerini tanımlar (`1c65085`). Kalan: gerçek backend ile en az bir ofis ve bir vardiyalı pilot organizasyonda senaryoları çalıştırmak; P0/P1 kusurları gidermek ve pilot kabulünü kaydetmek. |
| **%3** | **Hukuki ve kişisel veri incelemesi** | **Bilgisayarsız hazırlık tamamlandı:** `docs/operations/LEGAL_REVIEW_CHECKLIST.md` veri sorumlusu/veri işleyen rolleri, veri envanteri, aydınlatma, çalışan izleme, saklama-imha, çalışma süresi ve bordro uzman incelemesi için kanıt ve kapanış ölçütlerini tanımlar. Kalan: yetkili KVKK/hukuk ve bordro uzmanlarının yazılı incelemesi; bulguların kapatılması veya gerekçeli risk kabulü. Bu belge hukuki uygunluk beyanı değildir. |
| **%1** | **Son sürüm ve pilot teslim kararı** | P0/P1 açık kusur kalmaz; son CI yeşildir; kurulum, yedekleme, geri yükleme ve destek talimatları tamamdır. Pilot kısıtları ve kabul kararı yazılı kaydedilir. |

**Toplam: %25.** Bu iş planı tamamlandığında kontrollü pilot için hedeflenen MVP kapsamı kapanır. Genel kullanıma açılma kararı, gerçek servis/operasyon ve uzman incelemelerinin sonucuna bağlıdır.

## Canlı ortam hazırlık runbook'u

Sunucu dağıtımı, frontend'in ayrı yayınlanması, gerçek R2/SMTP kabul testleri, systemd yedek zamanlayıcısının kurulumu, yedek sırasında backend kesintisi, off-site kopya ihtiyacı, izleme ve alarm kontrolleri için [Production Operations Runbook](../operations/PRODUCTION_OPERATIONS.md) uygulanır. Bu adımların belgelenmiş olması gerçek sunucu/sağlayıcı kabulünü tamamlamaz.

## Migration prova talimatı

Gerçek eski veritabanının sürümünü tespit etme, yedek alma, maskelenmiş klonda prova, kayıt/bordro/tenant karşılaştırması, smoke test, kabul ve geri dönüş adımları için [Legacy Database Migration Runbook](../operations/LEGACY_DATABASE_MIGRATION_RUNBOOK.md) uygulanır. V40 yalnızca temsilî CI fixture başlangıcıdır; gerçek DB sürümü ön incelemede tespit edilir. Runbook'un yazılması migration'ın %3'lük gerçek DB kabulünü tamamlamaz.

## Sıralı yürütme

1. Migration CI fixture'ı V40→V51 olarak tamamlandı ve `fc8408d` üzerinde başarılı. Bu aşamada ek kod işi yok; bilgisayar/sunucu erişimi geldiğinde yalnızca yedeklenmiş-maskelenmiş gerçek veritabanı kopyasında manuel prova yapılacak.
2. Docker imajı ve Nginx örneğinin otomatik doğrulaması `de3350b` üzerinde başarılı; bilgisayarsız yapılabilecek bu alt iş tamamlandı. Gerçek sunucuda container çalıştırma, health check, DNS/TLS ve HTTPS giriş doğrulaması erişim bekliyor.
3. Gerçek sunucuya dağıtımın kalan adımları ve ardından gerçek R2/SMTP sağlayıcı doğrulaması hesap/erişim gerektirir. S3/SMTP emülatör CI testleri mevcut olduğundan bu aşamada yeni provider kodu ekleme.
4. Yedekleme/geri yükleme CI provası `e3417f9` üzerinde başarılı (`52162715513`). Sıradaki bilgisayarsız kod işi kalmadı; gerçek sunucuda systemd zamanlayıcısı, off-site kopya ve izole geri yükleme provası erişim bekliyor.
5. Operasyon runbook'u `2786e8d` ile eklendi. Gerçek izleme sağlayıcısı/alert hedefi sunucu ve hesap erişimi gerektirir; erişim geldiğinde alarmları kurup kontrollü teslim testi ve olay müdahale provası yap.
6. Ofis ve vardiyalı pilot kabul senaryoları `docs/operations/PILOT_ACCEPTANCE.md` içinde hazır (`1c65085`); gerçek pilot organizasyon ve ortam erişimi geldiğinde yürüt, P0/P1 kusurları kapat ve imzayı kaydet.
7. `docs/operations/LEGAL_REVIEW_CHECKLIST.md` ile KVKK, çalışma süresi ve 2026 bordro incelemesini yetkili uzmanlarla yazılı kapat.
8. Son CI ve pilot kararını kaydet.

Bilgisayar, sunucu, domain veya sağlayıcı hesabı gerektiren işler erişim sağlanana kadar **beklemede** kalır. Bunlar tamamlandı diye varsayılmaz; kullanıcıdan erişim olmadan gerçek canlı doğrulama iddiasında bulunulmaz.

## Tamamlanan ve yeniden açılmayacak temel kapsam

- Ana HR modülleri ve temel kullanıcı ekranları mevcut.
- Yedi kritik iş alanı için PostgreSQL üzerinde backend HTTP entegrasyon testleri mevcut.
- Backend CI: `e3417f9` / run `52162715452` başarılı; Maven build, birim testleri, LocalStack S3 ve backend-connected Playwright E2E adımları yeşil.
- Frontend CI: `e3417f9` / run `52162715451` başarılı; test, build, preview smoke, Playwright ve lint yeşil.
- Aylık iş gücü planlama kodu: tamamlandı; yalnızca gerçek ofis/vardiya pilot kabulü açık.
- MVP kimlik doğrulama, MFA ve tenant izolasyonu: kapalı; yalnızca yeni, tekrarlanabilir kusurda açılır.
- 2026 bordro MVP kapsamı: kapalı; yalnızca gerçek hesaplama/iş akışı hatasında açılır.
- V40→V51 temsilî migration testi CI'da başarılıdır; vardiya, puantaj, izin, bordro ve belge metadata kayıtlarının korunması doğrulanır. Gerçek müşteri veritabanının yedeklenmiş/maskelenmiş kopyasında prova henüz yapılmamıştır ve bilgisayar/sunucu erişimine kadar beklemededir.
- Üretim backend Docker imajı CI'da başarıyla build edildi; Nginx TLS reverse-proxy örnek yapılandırması `nginx -t` ile doğrulandı (`de3350b`). Gerçek sunucuya dağıtım ve uygulama health check henüz yapılmadı.
- Şifreli yedekleme/geri yükleme betikleri ve günlük systemd örnekleri mevcut. `2f34f63` / Backup Restore Validation `52032926820` ile PostgreSQL + LocalStack üzerinde uçtan uca şifreli yedek/geri yükleme, belge nesnesi geri dönüşü, yedek sonrası nesne temizliği ve bozuk yedek reddi başarılı. Gerçek sunucuda etkinleştirme, off-site kopya ve izole kurtarma provası hâlâ %4 maddesinin kalan kısmıdır.
- `docs/operations/PRODUCTION_OPERATIONS.md` ile API/DB sağlık kontrolü, Docker logları, host kaynakları, backup freshness, olay müdahalesi, secret rotasyonu ve pilot operatör kaydı için prosedür hazırlandı (`2786e8d`). Gerçek izleme/alert yapılandırması ve kontrollü bildirim teslimi yapılmadı.
- `docs/operations/PILOT_ACCEPTANCE.md` ile ofis ve vardiyalı işletme pilot senaryoları, pass ölçütleri, P0/P1 engel kuralları ve imza kaydı hazırlandı (`1c65085`). Gerçek pilotlar henüz yürütülmedi.

## İlerleme raporlama kuralı

- Bu listedeki sekiz madde dışında iş yapılmaz.
- Bir aşama bitmeden yeni aşamaya atlanmaz.
- Her anlamlı aşama sonunda yalnızca hangi kabul ölçütünün kanıtlandığı ve hangisinin kaldığı raporlanır.
- Genel ilerleme oranı, yalnızca bu tablodaki ağırlıkların kanıtla tamamlanan kısmı kadar artırılır. Kod yazılmış olması, CI yeşil olması veya doküman güncellenmesi tek başına canlı kabul ölçütünü kapatmaz.
- Kullanıcıya bilgisayarında yapması gereken adımlar açıkça bildirilir; erişim yokken canlı kurulum yapılmış gibi gösterilmez.
