# Evde Tasarruf

Evdeki düzenli ihtiyaçları kategorilere ayırarak mağaza bazında takip eden Türkçe Android uygulaması. Logosu yüzde (%) işaretidir.

## v0.1.1 — Açılış düzeltmesi
- Android 14 ve sonrasında ağ bağlantılı zamanlanmış işler için gerekli ağ durumu izni eklendi.
- Zamanlayıcı veya bildirim başlatma hatası artık ana ekranın açılmasını engellemez.
- Android 14 emülatöründe açılış kontrolü CI iş akışına eklendi.

## v0.1.0
- 13 kategori, hazır ürün seçenekleri ve özel ürün ekleme.
- Marka, ambalaj miktarı ve isteğe bağlı hedef fiyat.
- Tek ürüne birden fazla HTTPS mağaza ürün bağlantısı.
- Günlük yaklaşık 24 saatlik cihaz içi arka plan kontrolü ve elle kontrol.
- Açık TRY fiyatı bulunursa geçmiş, hedef fiyat ve yüzde düşüş bildirimi (varsayılan %5).
- Fiyat okunamadığında hata gösterimi; hata eski fiyatı yeni fiyat olarak sunmaz.
- Bilgiler telefonun yerel depolamasındadır. Hesap, sunucu, API anahtarı, reklam ve analiz SDK'sı yoktur.

### İlk kullanım
1. Ürün ekle, marka/miktarı yaz ve istersen hedef fiyat belirle.
2. Mağazalarda ara seçeneğinden ürünün tam varyantını aç; ürün detay sayfasının URL'sini kopyala ve bağlantı olarak ekle. Alternatif olarak elindeki HTTPS ürün bağlantısını yapıştır.
3. İlk fiyat için **Kontrol et** butonuna bas. Birden çok bağlantı eklenebilir.
4. **Ayarlar** ekranında Android bildirim iznini ver ve günlük otomatik kontrolü etkin tut.

### Veri doğruluğu / sınırlar
Bu başlangıç sürümü, kullanıcı tarafından seçilen ürün bağlantılarından HTML içindeki JSON-LD Product/Offer ve açık fiyat meta verilerini okur. Mağaza aramasını otomatik ürün keşfi olarak sunmaz: aramayı kolaylaştırır, eşleşme kullanıcıya aittir. JavaScript, CAPTCHA, oturum açma, lokasyon, kupon veya sepet gerektiren fiyatlar desteklenmeyebilir. BİM/A101/ŞOK gibi aktüel katalogların PDF/görsel içerikleri bu sürümde otomatik taranmaz. Her mağazanın özel entegrasyonu ayrı doğrulanmalıdır. Fiyatı satın almadan önce mağazada teyit et. Ürün miktarı değişirse yeni bağlantı kullan. Kargo ve kampanya koşulları dahil değildir. Otomatik kontrol, Android'in pil/ağ planlamasına bağlıdır; kesin saatte çalışmayabilir. İlk başarılı fiyat, hedefe ulaşmadıysa yalnızca başlangıç referansıdır. Sıfırdan sunucu destekli çoklu mağaza otomatik arama ve barkod eşleştirme sonraki sürüm hedefidir.

### GitHub ile APK derleme
1. GitHub'da **Actions** sekmesini aç.
2. **Android APK** iş akışında **Run workflow** seçeneğini çalıştır (main/master dalına push da tetikler).
3. Test/derleme yeşilse tamamlanan çalışmanın **Artifacts** bölümünden **EvdeTasarruf-v0.1.1-APK** ZIP dosyasını indir.
4. İçindeki app-debug.apk dosyasını Android telefona kur. Debug imzalama, mağaza dağıtımı için değildir.

Yerel derleme: JDK 17, Gradle 8.9, Android SDK Platform 35 ve Build Tools 35.0.0 ile `gradle testDebugUnitTest assembleDebug`.

### Yol haritası
- Resmi/verilen izin kapsamındaki mağaza API'leri veya fiyat veri sağlayıcıları.
- Doğrulanmış varyant/barkod eşleştirmesi, adet/kg/ml başına fiyat.
- Aktüel kataloglar, bölgeye bağlı mağaza fiyatları ve kampanya koşulları.
- İsteğe bağlı sunucu tabanlı fiyat takibi ve yedekleme.
