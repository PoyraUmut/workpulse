# WorkPulse — Hukuki ve Kişisel Veri Uzman İnceleme Paketi

**Amaç:** WorkPulse'un Türkiye'de kontrollü pilot öncesinde hukuki/KVKK incelemesini verimli ve kanıta dayalı yürütmek. Bu belge hukuki görüş, uygunluk beyanı veya mevzuat yorumu değildir. Kararlar yetkili hukuk/KVKK ve bordro-İK uzmanlarınca verilmelidir.

## İnceleme kapsamı

### 1. Veri sorumlusu / veri işleyen rolleri
- WorkPulse müşterisi işverenin çalışan verileri bakımından rolü ve WorkPulse sağlayıcısının rolü.
- SaaS sözleşmesi, veri işleme eki, alt işleyenler ve yurt dışı aktarım senaryoları.
- Müşteri talimatları, destek erişimi, ihlal bildirimi ve denetim yükümlülükleri.
- Barındırma, e-posta ve nesne depolama sağlayıcılarının ülkesi, alt işleyenleri ve sözleşmeleri.

### 2. Veri envanteri ve işleme amaçları
Uzman, her veri alanı için amaç, hukuki sebep, erişim rolü, saklama süresi ve silme/imha yöntemini doğrulamalıdır:
- Kimlik ve iletişim bilgileri; çalışan ve iş ilişkisi kayıtları.
- Şube, departman, yönetici ve istihdam geçmişi.
- Puantaj, giriş/çıkış, mola, vardiya, fazla çalışma ve izin kayıtları.
- Ücret, bordro, SGK/vergi hesaplama girdileri ve bordro geçmişi.
- Çalışan belgeleri ve belge indirme/erişim kayıtları.
- Kullanıcı hesapları, MFA, oturum ve denetim kayıtları.
- Abonelik/faturalama ve destek talepleri.

### 3. Çalışan bilgilendirmesi ve hak talepleri
- Çalışan ve iş başvurusu olmayan kullanıcılar için uygun aydınlatma metinleri.
- Veri kategorileri, amaçlar, hukuki sebepler, aktarım alıcıları ve saklama süreleri.
- İlgili kişi başvurularının alınması, doğrulanması, yanıtlanması ve kayıt altına alınması.
- Düzeltme, erişim, silme/yok etme veya kısıtlama taleplerinin işveren ve SaaS sağlayıcısı arasında yürütülmesi.
- Açık rızanın gerekli olup olmadığı; zorunlu işleme faaliyetlerinin rızaya dayandırılmaması.

### 4. Çalışan izleme ve işyeri uygulamaları
- Puantaj, konum/QR gibi ileride açılabilecek özelliklerin hukuki ve ölçülülük değerlendirmesi. MVP'de konum takibi varsayılmamalıdır.
- Çalışanların giriş/çıkış, mola, vardiya, fazla çalışma ve düzeltme kayıtlarına ilişkin bilgilendirilmesi.
- Yönetici, İK, işveren ve çalışanın erişim sınırlarının iş hukuku ve veri minimizasyonu bakımından incelenmesi.
- Otomatik karar veya performans değerlendirmesi gibi amaçların mevcut kapsamda bulunup bulunmadığının doğrulanması.

### 5. Saklama, silme ve işten ayrılma
- Her veri türü için uygulanabilir yasal saklama süresinin ve başlangıç olayının uzman tarafından belirlenmesi.
- İşten ayrılan çalışan hesabının kapatılması ile geçmiş iş/ücret/puantaj kayıtlarının saklanmasının ayrıştırılması.
- Müşteri aboneliği sona erdiğinde veri dışa aktarma, erişim kısıtlama, silme ve yedeklerden temizlenme politikası.
- Yedeklerde saklama süresi, erişim, şifreleme ve imha.
- Silme taleplerinin kanuni saklama yükümlülükleriyle çatıştığı durumlar için süreç.

### 6. Bordro, SGK ve çalışma süreleri
- 2026 yasal parametreleri, SGK teşvikleri ve istisna koşulları için uzman doğrulaması.
- Fazla çalışma, gece çalışması, hafta tatili, ulusal bayram/genel tatil, ara dinlenmesi ve vardiya kurallarının desteklenen profillerde değerlendirilmesi.
- İzin türleri, kıdem/işe giriş tarihi, devir ve bakiye kurallarının kontrolü.
- Ücret pusulası ve bordro çıktılarının kapsamı; resmi beyanname/SGK bildirimi yerine geçmediğinin açıkça belirtilmesi.
- Uygulamanın desteklemediği özel istihdam ve sigortalılık rejimlerinin kullanıcıya açıkça bildirilmesi.
- 2027 bordrosu açılmadan önce resmi 2027 parametrelerinin ve uzman onayının zorunlu tutulması.

## Uzman incelemesinde istenecek kanıtlar
- Veri akış şeması ve veri alanı envanteri.
- Rol/yetki matrisi ve destek erişim prosedürü.
- Gizlilik/aydınlatma metinleri, SaaS sözleşmesi ve veri işleme eki taslakları.
- Alt işleyen, barındırma, e-posta ve depolama sağlayıcıları listesi.
- Saklama-imha matrisi ve yedekleme/geri yükleme prosedürü.
- Bordro hesaplama kapsamı, kullanılan yasal parametre sürümleri ve test senaryoları.
- Çalışma süresi, vardiya, izin ve fazla çalışma kuralları.
- Güvenlik olayı ve ilgili kişi başvuru süreçleri.

## Kapanış kaydı

Her bulgu için şu alanlar doldurulmalıdır:
- Bulgu / etkilenen veri veya süreç
- Risk ve hukuki dayanak (uzman tarafından)
- Gerekli ürün, sözleşme veya süreç değişikliği
- Sorumlu taraf ve son tarih
- Kanıt / doküman bağlantısı
- Durum: Açık / Düzeltme gerekli / Kabul edildi / Kapsam dışı (gerekçeli)

**Kabul ölçütü:** Yetkili uzman incelemesi yazılı sonuçlandırılmış; pilot için engel oluşturan bulgular kapatılmış veya yazılı risk kabulüyle sınırlandırılmış olmalıdır. Yazılım ekibi bu belgeyi doldurarak hukuki uygunluk iddiasında bulunamaz.
