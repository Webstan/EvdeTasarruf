# Evde Tasarruf

Evdeki düzenli ihtiyaçları kategorilere ayırarak takip eden Türkçe Android uygulaması. Logosu yüzde (%) işaretidir.

## v0.3.0 — Cihazda yapay zekâ ile çoklu ürün tanıma
- Yerel Gemma 3n E2B (LiteRT-LM) ile tek fotoğrafta 10 farklı ürüne kadar marka, ad, çeşit, miktar ve kategori önerisi. Model bilgileri kesin değildir; tüm öneriler kaydetmeden önce düzenlenir ve seçilir.
- GPU tercih edilir; Java katmanında yakalanabilen GPU hatasında CPU denenir. Native motor ayrı Android sürecindedir, diğer uygulama ekranları ayrı kalır.
- Her ürün için ayrı barkod fotoğrafı veya elle barkod ve açık katalogda eşleşme doğrulaması. Yapay zekâ tarafından barkod tahmin edilmez. Barkod varsa fiyat gözlemleri önceki şekilde sorgulanabilir.
- Seçilen ürünler tek işlemle ayrı kayıt olarak eklenir. Birden çok ürün için aynı grup fotoğrafı saklanır, otomatik kırpma yapılmaz. Aynı barkodu tekrar kaydetme engellenir.
- Önceki klasik fotoğraf, elle ekleme ve fiyat takibi seçenekleri korunur. Ürün görseli dış servislere iletilmez.
- Android 8+ (API 26), 64 bit ARM veya x86_64 cihaz. Model belleği cihazdan cihaza farklılık gösterir.

### Yerel model kurulumu
1. Uygulamada **Yapay zekâ ile ürün ekle** ekranını aç. **Resmî model sayfasını aç** ile [Google Gemma 3n E2B LiteRT-LM](https://huggingface.co/google/gemma-3n-E2B-it-litert-lm) model sayfasına git; gerekiyorsa hesabınla giriş yap ve Gemma kullanım koşullarını inceleyip kabul et.
2. Ekrandaki **Gemma koşulları / dosyası** bağlantısından sabit sürümdeki `gemma-3n-E2B-it-int4.litertlm` dosyasını (3.655.827.456 bayt) indir. Yalnızca Google'ın resmî model dosyasını kullan. Google AI Edge Gallery'nin kendi özel klasörü başka bir uygulamadan doğrudan erişilebilir değildir.
3. **Model dosyasını içe aktar** ile indirilen dosyayı seç. İndirilen dosyanın yanında model ve önbellek için yaklaşık 4,7 GB ek alan gerekir. Dosya boyutu denetlenir; model APK'ya dahil değildir.
4. Fotoğraf çek veya galeriden seç; analiz et. GPU uyumlu değilse CPU seç. Önerileri düzenle, istersen her ürünün barkodunu doğrula ve seçilileri kaydet.
5. Model analizi çevrimdışı çalışır. İlk model indirme ve fiyat/katalog sorguları internet gerektirir.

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
2. Test ve derleme başarılı olunca Artifacts bölümünden **EvdeTasarruf-v0.3.0-APK** ZIP dosyasını indir.
3. İçindeki app-debug.apk dosyasını kur. Debug imzası farklıysa mevcut sürüm üstüne kurulamayabilir; kaldırmak yerel kayıtları siler.

Yerel derleme: JDK 21, Gradle 8.11.1, Android SDK 36 ve Build Tools 36.0.0 ile `gradle testDebugUnitTest assembleDebug`. CI Android 16 emülatöründe açılışı, zamanlanmış işi, model kurulum ekranını ve yapay zekâ önerilerinin ayrı ürün olarak kaydedilmesini test eder. Model ağırlıkları nedeniyle gerçek fotoğraf çıkarımı QA cihazında ayrıca yapılmalıdır.
