# Garaj 911

**APK indir (her zaman son sürüm):** https://github.com/abdullahkoroglu1307-maker/porsche-911/releases/latest/download/Garaj911.apk

Her `main` güncellemesinde GitHub Actions APK’yı yeniden derler ve bu bağlantıya koyar.

# Garaj 911 — Android

Tam ekran 3D uygulama + ana ekran / kilit ekranı widget'ı.

## APK nasıl alınır
**Android Studio ile:** Bu klasörü *File → Open* ile aç, eşitleme bitince *Build → Build App Bundle(s) / APK(s) → Build APK(s)*. Telefonu USB ile bağlayıp ▶ ile doğrudan da kurabilirsin.

**Bilgisayara bir şey kurmadan:** Klasörü bir GitHub deposuna yükle. *Actions* sekmesinde "APK oluştur" otomatik çalışır; bitince sayfanın altındaki **garaj911-apk** dosyasını indir ve telefona kur (bilinmeyen kaynaklara izin vermen gerekir).

## Hazır modeller
Uygulama dört gerçek 911 modeliyle gelir (GT3 RS Weissach, GT3 RS Manthey, GT3 R Rennsport ve yarış kaplamalı Rennsport). İlk açılışta GT3 RS Weissach seçilidir. *Ayarlar → Model → Garajım* bölümünden aralarında geçiş yapabilirsin. Lisanslar `MODELLER.txt` dosyasında.

## Widget
1. Uygulamayı aç → **Ayarlar → Widget → Widget'ı güncelle**. Uygulama, seçtiğin model, renk ve yüzeyle 44 kare üretir (motor, duman, far, dörtlü, kapı durumları).
2. Ana ekranda boş bir yere basılı tut → **Widget'lar → Garaj 911**. İki widget var: **Garaj 911 mini** (sadece yakınlaştırılmış araba, 2x1 hücre ya da kilit ekranında saatin altı; dokundukça motor → motor+far → kapalı) ve **Garaj 911 kontrol** (motor, far, dörtlü, kapı düğmeli).
3. Widget düğmeleri: motor, far, dörtlü, kapılar. Motor çalışırken egzoz dumanı akar, dörtlüler yanıp söner. Arabaya dokununca 3D uygulama açılır.
4. Renk veya modeli değiştirince 1. adımı tekrarla. Renk ve model yalnızca uygulamadan ayarlanır.

**Kilit ekranı:** Widget kilit ekranına da eklenebilecek şekilde işaretli. Android 16 QPR2 ve sonrası Pixel telefonlarda kilit ekranı ayarlarındaki “Kilit ekranında widget'lar” seçeneği açıldıktan sonra kilit ekranında sola kaydırıp aynı widget eklenebilir. Diğer üreticiler (ör. Samsung) kilit ekranında üçüncü taraf widget'lara izin vermeyebilir.

## Notlar
- 3D motor (three.js 0.170) internetten yüklenir. Tamamen çevrimdışı çalışması için `three.module.js` ve `examples/jsm` klasörünü `app/src/main/assets/www/` içine koyup `index.html`'deki importmap adreslerini göreli yollara çevir.
- Kendi lisanslı 911 modelini (.glb) uygulamada *Ayarlar → Model* altından ilgili kuşağa yükleyebilirsin.
