# WorkPulse — AI and Engineering Context

Bu klasör WorkPulse için **tek ve güncel ürün/teknik referansıdır**. Kodun gerçek davranışı ile hedef ürün gereksinimleri ayrı tutulur. Belgelerde bir özellik için "hedef", "öneri" veya "planlanan" ifadesi varsa bu, özelliğin kodda bulunduğu anlamına gelmez.

## Go-live kapsam kilidi

WorkPulse için kalan tek iş listesi [GO_LIVE_REMAINING_25.md](GO_LIVE_REMAINING_25.md) belgesidir. Bu belge sekiz maddeyi ve toplam %25 kalan teslimat ağırlığını tanımlar. Diğer roadmap/finalization notları tarihsel teknik bağlamdır; bu listedeki işler dışında yeni özellik, genel güvenlik sertleştirmesi veya kapsam genişletmesi yapılmaz. Yalnızca tekrarlanabilir P0/P1 kusuru veya kullanıcının açık onayı bu sınırı değiştirebilir.

## Okuma sırası

1. [PRODUCT.md](PRODUCT.md) — ürün amacı, MVP sınırları ve iş kararları
2. [CURRENT_STATE.md](CURRENT_STATE.md) — mevcut kodun doğrulanmış durumu ve açık riskler
3. [ARCHITECTURE.md](ARCHITECTURE.md) ve [AUTH.md](AUTH.md) — mimari, güvenlik ve tenant izolasyonu
4. [DOMAIN.md](DOMAIN.md) ve [DATABASE.md](DATABASE.md) — iş akışları ve veri modeli
5. İlgili iş için [API.md](API.md) ve [FRONTEND.md](FRONTEND.md)
6. [FINALIZATION.md](FINALIZATION.md) — tek yürütme ve pilot/production çıkış kontrol listesi
7. [TESTING.md](TESTING.md), [ROADMAP.md](ROADMAP.md) ve [DEVELOPMENT.md](DEVELOPMENT.md)

## Belge sahipliği

- PRODUCT: ürün kapsamı ve onaylanmış iş kararları
- CURRENT_STATE: repository'de bugün bulunan davranış
- DOMAIN: hedef iş kuralları ve modüller arası etkileşim
- DATABASE: mevcut Flyway şeması ve önerilen evrim
- AUTH: güvenlik gereksinimleri ve mevcut güvenlik açıkları
- API: mevcut endpoint'ler ile hedef API taslağının ayrımı
- FRONTEND: mevcut ekranlar ve hedef UX kuralları
- ROADMAP: geliştirme sırası ve bağımlılıklar
- FINALIZATION: kod, CI, canlı servis, kurtarma ve pilot çıkış kapılarının tek takip listesi
- TESTING: test kapsamı ve kabul kapıları
- DEVELOPMENT: AI agent çalışma protokolü

## Değişmez kavramlar

- `Organization`, `User` ve `Employee` farklı kavramlardır. Kullanıcı hesabı çalışan profiliyle bire bir aynı şey değildir; `User.employee` ilişkisi nullable olabilir.
- Tenant sınırı her zaman organization'dır. Branch ve department çalışanların organizasyonel sınıflandırması ve filtrelemesidir; MVP'de Manager erişim yetkisi yalnızca açıkça atanmış doğrudan raporlara dayanır.
- Geçmiş kayıtlar (çalışan atamaları, puantaj, izin, ücret ve denetim kayıtları) güncel organizasyon yapısı değiştiğinde yeniden yazılmaz.
- Uygulanmış Flyway migration dosyaları değiştirilmez; yeni şema değişiklikleri yeni migration ile yapılır.
- Mevcut API sözleşmesi ve DTO'lar kaynak koddan doğrulanmadan değiştirilmez.
- Belgelerdeki hedef model, mevcut entity veya endpoint olarak sunulmaz.

## Durum etiketleri

- **Implemented:** Kaynak kodda bulunuyor; test ve güvenlik yeterliliği ayrıca değerlendirilir.
- **Partial:** Bir parçası var ancak uçtan uca akış tamamlanmamış.
- **Planned:** Ürün gereksinimi veya yol haritası.
- **Open decision:** Ürün sahibi veya teknik doğrulama gerektiriyor.
- **Risk:** Mevcut uygulamada güvenlik, veri bütünlüğü veya işletim riski.

Son kod değişikliklerinden sonra CURRENT_STATE ve ilgili modül belgelerini güncelle. Eski sprint notlarını güncel durumun kaynağı olarak kullanma.
