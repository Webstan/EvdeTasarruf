# Evde Tasarruf

Türkçe Android fiyat takip uygulaması. **v0.4.0 — bağlantı ile sade takip.**

## Kullanım
1. Bir internet mağazasındaki ürün detay sayfasının HTTPS bağlantısını kopyala.
2. Evde Tasarruf → **+ Ürün bağlantısı ekle** → bağlantıyı yapıştır → **Takibe al**. Tarayıcının Paylaş menüsünden de Evde Tasarruf'a doğrudan bağlantı gönderebilirsin.
3. Ürün adı ve TL fiyatı sayfadaki açık ürün verisinden okunursa otomatik kaydedilir. İlk fiyat karşılaştırma başlangıç değeridir. Fiyat okunamazsa bağlantı korunur, hata gösterilir ve sonraki kontrolde yeniden denenir; ürün adı düzenlenebilir.
4. Bildirim izni ver. Varsayılan minimum indirim %5 (yüzde 5 ve üzeri); Ayarlar bölümünden %1–50 arasında değiştirilebilir. İsteğe bağlı hedef fiyat ürünün Düzenle menüsündedir.
5. **Mağazalar ve fiyat geçmişi** üzerinden bağlantıları, fiyat geçmişini, **Diğer mağazalarda ara** seçeneğini aç. Arama tarayıcıda otomatik olarak ürün adıyla veya varsa GTIN ile açılır. Aynı ürünün doğru sayfasını bulduğunda Paylaş > Evde Tasarruf ile mevcut ürüne bağla; farklı paket/ürün eşleştirmemeye dikkat et. Eklenen mağaza bağlantıları da otomatik takip edilir.

## Otomatik mağaza fiyatları
- Ürün sayfasının yapılandırılmış verisinde geçerli GTIN/EAN bulunursa ilk bağlantıdan otomatik kaydedilir ve [Open Prices](https://prices.openfoodfacts.org/) üzerinden son 30 günlük Türkiye/TRY paket fiyat gözlemleri sorgulanır. Son 7 gündeki yeni ve daha ucuz gözlemler bildirim oluşturabilir. Açık veri topluluk gözlemleridir, canlı mağaza fiyatı değildir ve kapsamı sınırlıdır.
- Onaylanmış diğer ürün bağlantılarında GTIN bilgileri çelişirse fiyat dikkate alınmaz. Barkod bulunmayan sayfalarda kullanıcı aynı ürünü bağladığını doğrulamalıdır.
- Desteklenen fiyatlar HTML JSON-LD Product/Offer ve açık fiyat meta verilerinden okunur. JavaScript ile üretilen, konuma/sepet/hesaba bağlı veya erişimi engellenmiş sayfalarda fiyat bulunamayabilir. Fiyatlar kargo/kupon içermeyebilir; satın almadan önce mağazada doğrulanmalıdır.
- Tüm internet sitelerini otomatik keşfeden ticari bir arama API'si yoktur; uygulama tüm mağazaları tarama garantisi vermez. Ek mağaza araması tarayıcı üzerinden, açık barkod verisi sorgusu otomatik çalışır.
- İlk eklemede, elle kontrol ve yaklaşık 24 saatlik arka plan görevi ile fiyatlar güncellenir. Android ağ ve pil koşulları nedeniyle kesin saat garanti edilmez.

## Önceki sürümden geçiş
- Kamera, fotoğrafla ve Gemma ile ürün ekleme kaldırıldı. Model veya ek model indirmesi gerekmez.
- Aynı uygulama kimliği ve SharedPreferences kayıt yapısı korunur. Eski ürünler, kaynak bağlantıları ve fiyat geçmişi değiştirilmez. Eski model/fotoğraf dosyaları kullanıcı verisini silmemek için otomatik kaldırılmaz.
- Debug imzası farklıysa Android mevcut uygulama üzerine kurulum yapmayabilir. Ürün geçmişini kaybetmemek için uygulamayı kaldırmadan önce durumu kontrol et.

## Android derlemesi
JDK 21, Gradle 8.11.1, Android SDK 36, Build Tools 36.0.0.
Yerel: `gradle --no-daemon testDebugUnitTest assembleDebug assembleDebugAndroidTest`.
GitHub Actions Android 16 emülatöründe açılış, zamanlanmış iş, link ekleme ekranı, fiyat düşüşü, GTIN uyuşmazlığı ve veri koruma testlerini çalıştırır.
Actions → Android APK → başarılı derlemenin Artifacts bölümünden EvdeTasarruf-v0.4.0-APK indirilebilir.
