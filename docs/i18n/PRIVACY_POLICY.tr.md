# Gizlilik Politikası — PlateMargin

**Yürürlük Tarihi:** 27 Aralık 2026  
**Geliştirici:** Northfield Software LTD (Maani Singh)  
**Adres:** 89 Queens Head Road, Birmingham, Birleşik Krallık  
**İletişim E-postası:** maanindersinghsidhu@gmail.com  
**Telefon:** +447821354276

## 1. Çevrimdışı Öncelikli Yerel Depolama
PlateMargin; tedarikçi malzemelerinizi, alt reçetelerinizi, menü yemeklerinizi ve tercihlerinizi Android Room ve DataStore kullanarak cihazınızda yerel olarak saklar. Temel reçete maliyetlendirme, verim hesaplama veya CSV dışa aktarma özellikleri için hesap gerekmez.

## 2. İsteğe Bağlı Bulut Eşitleme ve Google ile Giriş
Pro bulut yedeklemesi için Stüdyo ayarlarından Google ile giriş yapmayı seçerseniz, e-posta adresiniz ve Firebase kullanıcı kimliğiniz yalnızca kiracıya özel oturumunuzu doğrulamak ve mutfak kataloğunuzu Cloud Firestore (`fleet-02-maani` / `plate-margin` veritabanı) üzerinde `/users/{uid}/` altında saklamak için kullanılır.

## 3. Gemini 2.5 Flash Fatura Ayrıştırıcı (Pro)
Pro Fatura OCR aracına açıkça bir fatura fotoğrafı veya satır metni gönderdiğinizde, içerik yalnızca paket boyutlarını ve malzeme fiyatlarını çıkarmak için Firebase AI Logic (`gemini-2.5-flash`) hizmetine gönderilir. PlateMargin arka planda kameranıza veya fotoğraf kitaplığınıza erişmez ve hiçbir tehlikeli çalışma zamanı izni istemez (izinsiz Android Photo Picker kullanır).

## 4. Google Play Faturalandırma
Uygulama içi abonelikler ve ömür boyu kilit açmalar Google Play Billing tarafından güvenle işlenir. Northfield Software LTD ödeme kartı bilgilerinizi asla almaz veya saklamaz.

## 5. Veri Silme ve Destek
Yerel kayıtları istediğiniz zaman uygulama içinden silebilir veya `maanindersinghsidhu@gmail.com` adresine e-posta göndererek bulut verilerinin silinmesini talep edebilirsiniz.
