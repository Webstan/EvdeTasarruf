# Evde Tasarruf

Evdeki düzenli ihtiyaçları kategorilere ayırarak takip eden Türkçe Android uygulaması. Logosu yüzde (%) işaretidir.

## v0.2.0 — Fotoğrafla ürün ekleme
- Ürün fotoğrafını kamerayla çek veya galeriden seç; fotoğraf telefonda saklanır.
- Cihazda çalışan ML Kit ile ambalaj yazısı ve EAN/UPC/ITF barkodu okunur. Barkod arka yüzdeyse ayrıca fotoğrafı eklenebilir. Yazı ve miktar önerilerini doğrula.
- Barkodla veya onaylanan ürün bilgileriyle Open Food Facts ağı kataloğunda eşleşme ara, görsel/marka/miktar bilgilerini karşılaştır ve doğru ürünü seç. Katalog bulunamasa da fotoğraf ve ürün elle kaydedilebilir. Bu özellik internette tersine görsel arama değildir.
- Barkod eşleşirse Open Prices üzerinden son 30 günlük Türkiye/TRY topluluk fiyat gözlemlerini sorgular. Gözlemler mağazanın anlık fiyatı değildir; kapsam sınırlıdır. Aynı lokasyondaki yeni gözlemde yeterli düşüş varsa bildirim oluşturabilir. Koşullu veya ağırlık başına fiyat kayıtları dışlanır.
- Mağaza aramasından doğru ürün sayfasını açıp tarayıcının **Paylaş > Evde Tasarruf** seçeneği ile ürünle bağla. Elle bağlantı ekleme alternatif olarak kalır.
- Birim fiyat: miktar uygun biçimde girildiyse kg/L/adet başına hesaplanır.
- Minimum indirim oranı varsayılan **%5**; %5 ve üzeri düşüşleri yakalar. Hedef fiyat ayrı bir koşuldur.
- Önceki 13 kategori, manuel ekleme, fiyat geçmişi, zamanlama ve Android 14+ ağ durumu izni korunur.

## İlk kullanım
1. **Fotoğrafla ürün ekle**: ön yüzü çek, gerekirse barkodu da çek. Katalog önerisini doğrula; ambalaj, kategori ve hedef fiyatı kontrol edip kaydet.
2. **Kontrol et** ile açık fiyat gözlemlerini sorgula. Ürün kartındaki **Açık fiyat gözlemleri** bölümünü incele.
3. Anlık mağaza fiyatı takibi için **Mağaza bul / takip** → mağazada ara. Doğru varyantın ürün sayfasını tarayıcıdan paylaş.
4. Ayarlarda bildirim izni ver ve günlük kontrolü etkin tut.

## Veri kaynakları ve sınırlar
- Katalog: [Open Food Facts](https://world.openfoodfacts.org/), [Open Beauty Facts](https://world.openbeautyfacts.org/), [Open Products Facts](https://world.openproductsfacts.org/), [Open Pet Food Facts](https://world.openpetfoodfacts.org/). Katalog verileri ODbL, ürün görselleri ilgili katalog lisansı ve atıf koşullarına tabidir.
- Topluluk gözlemleri: [Open Prices](https://prices.openfoodfacts.org/), topluluk fiyat verisi; her mağazaya veya ürüne ait veri bulunmayabilir.
- Fotoğraflar cihazda saklanır ve tanıma yerel çalışır. Ürün adı, marka, miktar ve/veya barkod katalog/fiyat sorgusunda gönderilebilir; seçilen mağaza sayfalarına fiyat okumak için istek yapılır.
- Kullanıcının seçtiği HTTPS ürün bağlantılarından HTML JSON-LD Product/Offer ve açık fiyat meta verileri okunur. JavaScript, CAPTCHA, oturum, lokasyon/sepet gerekir ise desteklenmeyebilir. Aktüel katalogların görsel/PDF içerikleri otomatik taranmaz. Bütün mağazalarda otomatik görsel arama ve fiyat keşfi henüz mevcut değildir.
- Kargo, kupon ve kampanya koşulları dahil değildir. Ödeme yapmadan önce mağazada doğrula. Zamanlama Android'in pil ve ağ koşullarına bağlı yaklaşık 24 saatte bir çalışır.

## GitHub ile APK derleme
1. Actions > Android APK > Run workflow.
2. Test ve derleme başarılı olunca Artifacts bölümünden **EvdeTasarruf-v0.2.0-APK** ZIP dosyasını indir.
3. İçindeki app-debug.apk dosyasını kur. Debug imzası farklıysa mevcut sürüm üstüne kurulamayabilir; kaldırmak yerel kayıtları siler.

Yerel derleme: JDK 17, Gradle 8.9, Android SDK 35 ve Build Tools 35.0.0 ile `gradle testDebugUnitTest assembleDebug`. CI ayrıca Android 16 emülatöründe açılışı, zamanlanmış işi ve fotoğraf ekranını kontrol eder.
