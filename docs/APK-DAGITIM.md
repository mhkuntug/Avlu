# Avlu — Test APK dağıtımı

Her `main` push'ında veya Actions > Avlu Android CI > Run workflow ile önce sahte Firebase yapılandırmasıyla CI derlemesi ve birim testleri çalışır. Başarılı olursa, **yalnızca main üzerinde** gerçek Firebase yapılandırması ve sabit imzalama anahtarıyla ayrı release APK oluşturulur. Bu workflow PR çalıştırmalarında dağıtım secret'larını kullanmaz. Eksik secret varsa CI testi çalışır ancak paylaşım APK'sı üretilmez; Actions özeti eksik adları gösterir.

## Bir defalık kurulum (repo yöneticisi)

1. Mevcut Avlu Firebase projesini ve `com.aistudio.avlu.krmxzt` uygulamasını kullan. Yeni Firebase projesi kurma, Firestore kurallarını değiştirme.
2. Bir JDK yüklü bilgisayarda, güvenli bir klasörde, kalıcı dağıtım anahtarını **bir defa** üret (PKCS12, alias upload):

   ```powershell
   keytool -genkeypair -keystore avlu-upload.p12 -storetype PKCS12 -alias upload -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Avlu"
   keytool -list -v -keystore avlu-upload.p12 -alias upload
   ```

   Parola için güçlü ve benzersiz bir değer kullan. Dosyanın ve parolanın şifreli yedeğini sakla. Anahtarı kaybetmek sonraki doğrudan APK güncellemelerini engeller. Başka bir imza ile önceden kurulan AI Studio APK'sının üzerine bu release kurulamaz; ilk geçişte önce oyun hesabının senkronize olduğundan emin ol, yerel/çevrimdışı verilerin silinebileceğini unutma. Play Store için ayrı değerlendirme gerekebilir.

3. Firebase Console > Project settings > General > Your apps > mevcut Android uygulaması: yeni imzanın SHA-1 ve SHA-256 parmak izlerini ekle. Google Sign-In için güncellenmiş `google-services.json` dosyasını indir. Dosyada Android paket adı aynı kalmalı; OAuth web client bulunmalı. Paket adı/Firebase projesi değişmemeli.
4. GitHub > Settings > Secrets and variables > Actions > New repository secret. Üç secret oluştur:
   - `AVLU_FIREBASE_CONFIG_JSON`: güncellenmiş google-services.json dosyasının tüm JSON içeriği.
   - `AVLU_KEYSTORE_BASE64`: keystore dosyasının base64 metni.
   - `AVLU_KEYSTORE_PASSWORD`: PKCS12 oluştururken seçtiğin parola.

   Windows PowerShell'de base64 metnini ekrana basmadan panoya al:

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path .\avlu-upload.p12))) | Set-Clipboard
   ```

   İlgili secret'a yapıştır; sonra panoyu temizle. Anahtar veya parolayı GitHub kaynak koduna, AI Studio prompt'una veya sohbet mesajına ekleme. Repo yönetim yetkisi yoksa repo yöneticisi bu adımları yapmalı.

5. Actions > Avlu Android CI > Run workflow (main). İş tamamlanınca **Artifacts > Avlu-APK-...** arşivini indir. İçinden `Avlu.apk` dosyasını çıkar ve test kullanıcılarına gönder. SHA256SUMS.txt bütünlük kontrolü içindir. Arşiv 30 gün saklanır; repo erişimi olmayan kişilere GitHub özel artifact bağlantısı yerine APK dosyası gönder.
6. İlk test: ayrı Android cihazda yükleme, gerçek hesapla oturum açma, ortak bahçeyi açma; sonraki sürümde mevcut kurulum üzerine güncelleme. Yeni CI release'leri sürüm kodu olarak 1000 + workflow run numarasını kullanır; AI Studio yerel sürüm kodu değişmez. Uygulama kimliği ve imzalama Gradle yapılandırması korunur.

## Güvenlik

Test APK'sı ve sahte Firebase yapılandırması asla paylaşım çıktısı olarak yüklenmez. İmzalama anahtarı sadece main dağıtım adımlarına verilir. Uygulama Firebase'e bağlandığından doğru yetkilendirme kuralları ve farklı hesaplarla kontrol önemlidir. Secret değiştirirken yeni imza oluşturma; aynı anahtarı koru. Paylaşım amaçlı APK oluşturulması Play Store'da yayın anlamına gelmez.
