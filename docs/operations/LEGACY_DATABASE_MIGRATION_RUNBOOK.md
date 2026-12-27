# Eski PostgreSQL Veritabanı Geçiş Runbook'u

**Amaç:** Mevcut WorkPulse veritabanını, gerçek başlangıç sürümünü tespit ederek güncel Flyway şemasına güvenli biçimde taşımak. Bu prosedür gerçek müşteri veritabanında ilk denemeyi yasaklar.

## 1. Kapsam ve sürüm kuralı

- Test fixture'ı V40'tan başlayıp V51'e yükselir. Bu, gerçek eski veritabanının V40 olduğu anlamına gelmez.
- Gerçek başlangıç sürümü, kaynak veritabanındaki `flyway_schema_history` tablosundan okunur. Tablo yoksa veya kayıtlar tutarsızsa migration başlatılmaz; önce geçmiş/şema uzlaştırılır.
- Mevcut migration dosyaları V41–V51 arasında şu değişiklikleri içerir: tenant ilişkileri ve kısıtları (V41–V44), çalışan istihdam dönemleri (V45), çalışan atama geçmişi (V46), abonelik çalışan sayısı snapshot'ı (V47), vardiya bildirimleri (V48), kullanıcı tam adı alanı (V49), çalışan çalışma modu (V50), organizasyon çalışma günleri (V51).
- Kaynak sürüm V51 ise şema yükseltmesi gerekmez; yalnızca uygulama uyumluluğu ve veri doğrulaması yapılır. Kaynak V40'tan eskiyse gerçek sürümden itibaren eksik migration'lar uygulanır. V51'den yeni veya bilinmeyen bir sürüm varsa bu runbook ile devam edilmez.

## 2. Kesin güvenlik kuralları

1. Orijinal üretim veritabanında ilk deneme yapılmaz.
2. Önce tutarlı, doğrulanmış yedek alınır; prova yalnızca bu yedeğin izole kopyasında yapılır.
3. Yedek ve klon kişisel/ücret verisi içerebilir. Erişim sınırlandırılır; mümkünse test öncesi maskeleme uygulanır. Maskeleme ilişkileri bozmayacak şekilde yapılmalı, gerçek parola/hash/token/secret kullanılmamalıdır.
4. Kaynak veritabanı prova boyunca değişmeden korunur. Canlı cutover öncesinde yazma işlemlerini durduracak bakım penceresi planlanır ve son yedek alınır.
5. Migration hatasında kısmi şema üzerinde elle düzeltme veya tahmini downgrade yapılmaz. İzole klon atılır, hata incelenir ve yeni klonda yeniden denenir.
6. Üretime geçiş ancak prova raporu incelenip açıkça onaylandıktan sonra yapılır.

## 3. Ön inceleme ve başlangıç sürümünü tespit etme

Önce PostgreSQL ve uygulama sürümlerini kaydet. Kaynak veritabanına salt-okunur bağlantıyla aşağıdaki sorguları çalıştır:

```sql
SELECT version();
SELECT current_database(), current_user;
SHOW server_encoding;
SHOW lc_collate;
SHOW lc_ctype;
SHOW TimeZone;

SELECT installed_rank, version, description, type, script, checksum, success
FROM flyway_schema_history
ORDER BY installed_rank DESC
LIMIT 20;
```

Kaydedilecekler:
- PostgreSQL major sürümü ve veritabanı boyutu.
- `flyway_schema_history` içindeki en son başarılı sürüm ve başarısız kayıt olup olmadığı.
- Kaynak uygulama sürümü/commit'i ve yapılandırılmış Flyway migration konumu.
- Şema, encoding, collation ve timezone.
- Tablo bazında başlangıç satır sayıları.

Flyway tablosu yoksa veya `success = false` kayıt varsa otomatik migration çalıştırma. Önce geçmiş ve gerçek şema arasındaki fark araştırılmalı.

## 4. Yedek alma ve doğrulama

Bakım penceresi/uygulama yazma durdurma planı ile tutarlı yedek al. Örnek:

```bash
pg_dump --format=custom --no-owner --no-acl --file=workpulse-before-migration.dump "$SOURCE_DATABASE_URL"
pg_restore --list workpulse-before-migration.dump > workpulse-backup-contents.txt
sha256sum workpulse-before-migration.dump
```

- Komut geçmişine URL/parola yazma; güvenli secret yönetimi kullan.
- Yedek dosyası, checksum, boyut, zaman damgası ve PostgreSQL sürümü kayıt altına alınır.
- `pg_restore --list` başarısızsa yedek geçerli kabul edilmez.
- Yedeğin geri yüklenebildiği izole bir PostgreSQL veritabanında ayrıca kanıtlanır.
- Orijinal yedeği değiştirme veya üzerine yazma.

## 5. İzole klonda prova

1. Yedekten yeni ve izole bir PostgreSQL veritabanı oluştur. Kaynakla aynı PostgreSQL major sürümünü kullan; hedef üretim sürümüne geçilecekse uyumluluk ayrıca test edilir.
2. Gerekli uzantıların mevcut olduğunu doğrula.
3. Klonun ağ erişimini sınırla; gerçek e-posta, SMS, ödeme veya dosya depolama servislerine bağlanmasını engelle.
4. Başlangıç Flyway sürümünü tekrar sorgula ve kaynak raporuyla eşleştiğini doğrula.
5. Uygulamanın hedef sürümünü klona bağla ve normal Flyway migration akışını çalıştır. Migration'ları elle veya farklı sırada çalıştırma.
6. Sonuçta Flyway geçmişindeki tüm kayıtların başarılı olduğunu, beklenen son sürümün V51 olduğunu ve başarısız migration bulunmadığını doğrula.
7. Uygulama loglarında SQL hatası, kayıp kolon/tablo, constraint ihlali veya beklenmeyen veri temizliği bulunmadığını kontrol et.

Örnek son durum sorgusu:

```sql
SELECT version, description, success
FROM flyway_schema_history
ORDER BY installed_rank DESC
LIMIT 15;

SELECT COUNT(*) AS failed_migrations
FROM flyway_schema_history
WHERE success = false;
```

V51'e ulaşılması yalnızca migration zincirinin çalıştığını kanıtlar; verinin doğru taşındığını tek başına kanıtlamaz.

## 6. Veri karşılaştırması

Migration öncesi ve sonrası aynı mantıksal veri kümeleri karşılaştırılır. Tablo/kolon isimleri gerçek kaynak şemadan keşfedilir; aşağıdaki liste beklenen alanları tarif eder, kaynakta olmayan tabloyu varmış gibi varsaymaz.

Öncelikli kayıt kümeleri:
- Organizasyonlar ve organizasyon ayarları.
- Şubeler, departmanlar ve çalışanlar (aktif/pasif dahil).
- Kullanıcı-çalışan bağlantıları, roller ve hesap etkinliği.
- İstihdam dönemleri ve çalışan şube/departman atama geçmişi.
- Vardiyalar ve vardiya atamaları.
- Puantaj/attendance, çalışma ve fazla mesai dakikaları.
- İzin talepleri, onay bilgileri ve izin bakiyeleri/ledger kayıtları.
- Bordrolar, bordro dönemleri, ücret geçmişi ve bordro düzeltmeleri.
- Belge metadata kayıtları ve object storage anahtarları.
- Davetler ve puantaj düzeltme talepleri.

Her iki tarafta mevcut tablolar için şema nitelikli satır sayısı al. Tablo listesini keşfetmek için:

```sql
SELECT table_schema, table_name
FROM information_schema.tables
WHERE table_schema = 'public' AND table_type = 'BASE TABLE'
ORDER BY table_name;
```

Her kritik tablo için kaynak ve hedef satır sayıları kaydedilir. Fark varsa açıklanmadan kabul edilmez. Sadece toplam sayılar yeterli değildir: sabit örnek ID'ler seçilerek alan bazında birebir karşılaştırma yapılır.

Alan bazında kontrol:
- Çalışan: ID, organization, branch, department, durum, işe giriş/çıkış tarihleri ve yönetici bağlantısı.
- İstihdam/atama geçmişi: başlangıç-bitiş tarihleri, önceki/yeni şube ve departman.
- Vardiya: çalışan, vardiya, başlangıç/bitiş, mola dakikası ve aktiflik.
- Puantaj: tarih, giriş/çıkış, çalışma dakikası, mola, geç kalma, erken çıkış ve fazla mesai.
- İzin: tür, tarih aralığı, gün sayısı, durum, onaylayan ve onay zamanı.
- Bordro: dönem, durum, temel ücret, brüt/net, ek ödeme/kesinti ve düzeltme bağlantıları.
- Belge: çalışan/organizasyon bağlantısı, dosya adı, boyut ve storage key. Dosya içeriğinin kendisi object storage yedeğiyle ayrıca doğrulanır.

Bordro verisinde dönem bazında kayıt sayısı ve mümkün olan tutar toplamları (brüt, net, kesinti) karşılaştırılır. Yuvarlama/decimal hassasiyeti ve para birimi aynı olmalıdır. Ücret geçmişi ve düzeltme kayıtları atlanmaz.

## 7. V40–V51 geçişine özel kontroller

Temsilî testin kapsadığı değişiklikler gerçek klonda ayrıca kontrol edilir:
- V41–V44: eklenen tenant ilişkileri/foreign key kısıtları mevcut veride ihlal üretmemeli; her ilişkili kayıt doğru organizasyona ait olmalı.
- V45: her çalışan için `hire_date` üzerinden istihdam dönemi oluşturulur. INACTIVE çalışanlarda kesin çıkış tarihi bilinmediğinden `end_date` NULL, `end_date_estimated` true ve açıklama alanı legacy notu olur; bu kayıtlar manuel personel/özlük kaydıyla doğrulanmalıdır.
- V46: yalnızca `status <> 'INACTIVE'` çalışanlar için tek bir legacy snapshot oluşturulur. `effective_from` migration anındaki `CURRENT_DATE`, `legacy_snapshot` true olur; bu tarih gerçek geçmiş atama başlangıcı olarak yorumlanmamalıdır. Şube/departman/yönetici değerleri çalışan tablosundaki mevcut değerlerden alınır.
- V49: `users.full_name` kolonu mevcut olmalı. Eski kullanıcı adlarının otomatik doldurulduğu varsayılmamalı; test fixture'ı bu alanın null olabildiğini ve sonradan yazılabildiğini doğrular.
- V47: eski abonelik ödeme kayıtlarında dönem ve çalışan sayısı snapshot kolonları NULL kalabilir; eski ödeme kayıtlarına sonradan bugünkü çalışan sayısını yazıp tarihsel gerçekmiş gibi göstermeyin.
- V48: bildirim türü CHECK kısıtına SHIFT eklenir; mevcut bildirim türleri ve constraint adı migration öncesi doğrulanmalıdır.
- V50: legacy çalışanlar için çalışma modu varsayılanı SHIFT olarak tanımlanmıştır. Bu varsayılanın gerçek işyeri verisiyle uygunluğu örnek kayıtlar üzerinden kontrol edilir; yanlış varsayılanı topluca kabul etme.
- V51: çalışma günleri varsayılanı pazartesi–cuma olarak tanımlanmıştır. Şirketin gerçek çalışma takvimiyle uyumu doğrulanır; vardiyalı işletmelerde hafta sonu çalışması ayrıca örneklenir.

Tenant foreign key kontrolleri, migration'ın eklediği constraint'lerin geçerli olduğunu ve hiçbir çalışan/ilişkili kaydın başka organizasyona bağlanmadığını kanıtlamalıdır. Yetim kayıt veya yanlış tenant ilişkisi varsa geçiş kabul edilmez.

## 8. Uygulama smoke testleri

Klon yalnızca test amaçlı uygulamaya bağlanır. Gerçek kullanıcıya e-posta gönderilmez ve gerçek dosya deposunda silme/yazma yapılmaz.

- Uygulama başlar ve health endpoint sağlıklı döner.
- Test Owner/Admin hesabıyla organizasyon, şube, departman ve çalışan listeleri açılır.
- Çalışan profili, aktif/pasif durum ve yönetici bağlantısı okunur.
- Aylık iş gücü/shift planı ve geçmiş vardiya atamaları açılır.
- Puantaj ve izin geçmişi görüntülenir.
- Bordro ve dönem geçmişi salt-okunur kontrol edilir.
- Belge metadata'sı görünür; dosya içeriği yalnızca güvenli test kopyasıyla doğrulanır.
- Organizasyonlar arası erişim testi yapılır; bir tenant diğer tenant'ın kayıtlarını göremez.

## 9. Kabul / durdurma ölçütleri

**Kabul için hepsi gerekir:**
- Yedek geri yüklenebilir ve checksum kaydı mevcut.
- Gerçek kaynak Flyway sürümü tespit edilmiş; migration geçmişi tutarlı.
- Hedef migration zinciri hatasız tamamlanmış.
- Kritik tablolarda açıklanamayan satır kaybı/artışı yok.
- Seçilmiş kritik ID'lerde alan değerleri korunmuş.
- Bordro dönemleri/tutarları ve ücret geçmişi tutarlı.
- Belge metadata ve storage key'leri korunmuş; dosya nesneleri yedek kapsamıyla eşleşmiş.
- Tenant ilişkileri ve uygulama smoke testleri başarılı.
- Süre, hata ve farklar raporlanmış; teknik sorumlu ve ürün sahibi onayı kaydedilmiş.

**Durdur:** başarısız Flyway kaydı, açıklanamayan kayıt farkı, bordro toplamı farkı, yetim/yanlış tenant ilişkisi, belge kaybı, kritik ekran/API hatası veya geri yükleme başarısızlığı. Bu durumda canlı cutover yapılmaz.

## 10. Canlı geçiş ve geri dönüş

Canlı geçiş yalnızca izole prova kabul edildikten sonra ayrı bakım penceresinde yapılır:
1. Kullanıcılara bakım bildirimi ver; uygulama yazmalarını durdur.
2. Yeni ve doğrulanmış son yedeği al.
3. Yedeğin geri yükleme kontrolünü yap.
4. Aynı doğrulanmış uygulama sürümüyle migration'ı çalıştır.
5. Health, kritik veri sayımları ve smoke testleri yap.
6. Kabul raporu tamamlanmadan yazmaları açma.

Migration'lar ileri yönlüdür; şema üzerinde tahmini downgrade/elle geri alma yapılmaz. Sorunda uygulama yazmaları kapalı tutulur ve geçiş öncesi yedek ayrı, temiz bir veritabanına geri yüklenir. Geri dönüş kararı ve olası son yazmaların nasıl ele alınacağı bakım penceresi öncesinde belirlenir.

## 11. Prova kayıt şablonu

| Alan | Kayıt |
|---|---|
| Kaynak DB / ortam | |
| Kaynak PostgreSQL sürümü | |
| Kaynak Flyway sürümü | |
| Hedef uygulama commit'i | |
| Hedef Flyway sürümü | |
| Yedek zamanı / boyutu / SHA-256 | |
| Klon adı ve maskeleme yöntemi | |
| Prova başlangıç/bitiş ve süre | |
| Kritik tablo satır sayısı farkları | |
| Bordro dönem/tutar farkları | |
| Örnek ID karşılaştırma sonucu | |
| Tenant/FK kontrolü | |
| Smoke test sonucu | |
| Hatalar / alınan aksiyonlar | |
| Teknik inceleyen / tarih | |
| Ürün sahibi kabulü / tarih | |
| Sonuç | PASS / FAIL |

## Bilgisayar ve ortam erişimi gerektiğinde yapılacaklar

Bu runbook gerçek eski DB'ye erişim olmadan tamamlanmış sayılmaz. Kullanıcının bilgisayar/sunucu erişimi olduğunda:
- DB bağlantı bilgilerini güvenli şekilde yerel ortamda tanımla; sohbete veya Git'e gönderme.
- Kaynak Flyway sürümünü ve PostgreSQL major sürümünü belirle.
- Bu runbook'taki yedek, klon, migration, karşılaştırma ve smoke test adımlarını uygula.
- Prova raporunu doldur ve sonucu go-live karar belgesine işle.
- Orijinal DB'ye cutover, yalnızca açık onay ve kabul edilmiş prova sonrasında yapılır.
