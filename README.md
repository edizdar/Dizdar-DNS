<p align="center">
  <img src="docs/logo.svg" alt="Dizdar DNS Logo" width="110" />
</p>

<h1 align="center">Dizdar DNS</h1>

<p align="center">
  <strong>Android TV, Google TV, Android Box ve Android (9+) cihazlar için kumanda (D-pad) odaklı, ultra hafif Özel DNS (DNS-over-TLS) yöneticisi.</strong><br/>
  <em>Ultra-lightweight, D-pad-first Private DNS (DNS-over-TLS) manager for Android TV, Google TV, Android Box, and Android (9+) devices.</em>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Version-v1.0.0-00E5FF?style=flat-square" alt="Version v1.0.0" />
  <img src="https://img.shields.io/badge/Android-9.0%2B%20(API%2028%2B)-10B981?style=flat-square" alt="Android 9+" />
  <img src="https://img.shields.io/badge/License-MIT-2563EB?style=flat-square" alt="MIT License" />
</p>

<p align="center">
  <img src="docs/screenshot-tv.png" alt="Dizdar DNS TV Arayüzü / TV Interface" width="100%" />
</p>

---

## 🇹🇷 Türkçe

### Özellikler
- **Tek Tıkla Özel DNS (DNS-over-TLS) Değiştirme:** Hazır profiller arasında anında geçiş:
  - **Cloudflare DNS** (`one.one.one.one`) — En hızlı, gizlilik odaklı DNS-over-TLS
  - **AdGuard DNS** (`dns.adguard-dns.com`) — Reklam, pop-up ve izleyici engelleme
  - **Google Public DNS** (`dns.google`) — Yüksek kararlılık ve küresel erişim
  - **Quad9 Security** (`dns.quad9.net`) — Zararlı yazılım ve kimlik avı koruması
  - **Cloudflare Security** (`security.cloudflare-dns.com`) — Cloudflare hızı + zararlı site engeli
  - **Mullvad AdBlock DNS** (`adblock.dns.mullvad.net`) — Kayıt tutmayan, reklam engelleyici DNS
- **Özel DoT Sunucusu Desteği:** NextDNS, Control D veya kendi özel DNS-over-TLS alan adınızı girin.
- **Gerçek TCP 853 Hız Testi:** Tüm sunuculara doğrudan 853 portu üzerinden bağlanarak gerçek DNS-over-TLS gecikme süresini (`ms`) ölçer.
- **Canlı Ağ Doğrulaması:** Android `ConnectivityManager` üzerinden Özel DNS'in aktif ağda doğrulandığını anlık gösterir.
- **Duyarlı (Responsive) ve Kumanda Odaklı Tasarım:** Android TV / Google TV 16:9 geniş ekran (D-pad odaklı 2 sütun) ve telefon/tablet ekranlarına uyumlu düzen.
- **Çift Dil Desteği (TR / EN):** Uygulama içinden tek tıkla Türkçe ve İngilizce arasında geçiş.
- **Güncelleme Bildirimi:** Açılışta ve manuel **Güncelleme** butonuyla GitHub Releases üzerinden yeni sürüm kontrolü.

### Kurulum ve Kullanım (Adım Adım)
1. [Releases](https://github.com/edizdar/Dizdar-DNS/releases/latest) sayfasından `DizdarDns-v1.0.0.apk` dosyasını indirin ve Android TV / Android cihazınıza kurun.
2. **Tek Seferlik ADB İzni (Root Gerekmez):** Android güvenlik modeli gereği uygulamanın sistemin `private_dns_mode` ayarını doğrudan değiştirebilmesi için bilgisayardan veya ADB aracından şu komutu bir kez çalıştırın:
   ```bash
   adb shell pm grant com.eroldizdar.dizdardns android.permission.WRITE_SECURE_SETTINGS
   ```
   *(İzin bir kez verildikten sonra cihaz yeniden başlasa bile kalıcıdır; tekrar vermeniz gerekmez.)*
3. **Dizdar DNS** uygulamasını açın, istediğiniz DNS-over-TLS sunucusunu seçin veya **Özel DoT Sunucu Gir** ile kendi sunucunuzu tanımlayın.
4. İsterseniz **Hız Testi** ile en düşük gecikmeli sunucuyu ölçebilir, **Otomatik** veya **Kapalı** seçenekleriyle varsayılan sisteme dönebilirsiniz.

### Kaynaktan Derleme
```bash
git clone https://github.com/edizdar/Dizdar-DNS.git
cd Dizdar-DNS
./gradlew assembleDebug
```
Oluşturulan APK: `app/build/outputs/apk/debug/DizdarDns-v1.0.0.apk`

---

## 🇬🇧 English

### Features
- **One-Click Private DNS (DNS-over-TLS) Switching:** Instant switching between curated DoT providers:
  - **Cloudflare DNS** (`one.one.one.one`) — Fastest privacy-first DNS-over-TLS
  - **AdGuard DNS** (`dns.adguard-dns.com`) — Ad, pop-up, and tracker blocking
  - **Google Public DNS** (`dns.google`) — High reliability and global reach
  - **Quad9 Security** (`dns.quad9.net`) — Malware and phishing protection
  - **Cloudflare Security** (`security.cloudflare-dns.com`) — Cloudflare speed + malware blocking
  - **Mullvad AdBlock DNS** (`adblock.dns.mullvad.net`) — No-log DNS with ad & tracker blocking
- **Custom DoT Hostname Support:** Enter any custom DNS-over-TLS hostname (e.g., NextDNS, Control D).
- **Live TCP Port 853 Speed Test:** Measures real DNS-over-TLS connection latency (`ms`) for all preset servers.
- **Live Network Verification:** Reads Android `ConnectivityManager` link properties to confirm Private DNS is verified on the active network.
- **Responsive & D-Pad-First UI:** 2-column remote-friendly layout for Android TV / Google TV and responsive single-column layout for phones and tablets.
- **Bilingual UI (TR / EN):** Built-in one-click language switcher between Turkish and English.
- **Update Checker:** Non-blocking startup check and manual **Check Updates** button powered by GitHub Releases.

### Installation & Usage (Step-by-Step)
1. Download `DizdarDns-v1.0.0.apk` from the [Releases](https://github.com/edizdar/Dizdar-DNS/releases/latest) page and install it on your Android TV / Android device.
2. **One-Time ADB Permission (No Root Required):** Android requires `WRITE_SECURE_SETTINGS` to modify global Private DNS settings. Run this command once via ADB:
   ```bash
   adb shell pm grant com.eroldizdar.dizdardns android.permission.WRITE_SECURE_SETTINGS
   ```
   *(This permission persists across reboots.)*
3. Launch **Dizdar DNS**, pick any preset DNS-over-TLS server, or use **Enter Custom DoT Server** for your own endpoint.
4. Use **Speed Test** to benchmark server latency, or switch back to **Auto** / **Off** at any time.

### Building from Source
```bash
git clone https://github.com/edizdar/Dizdar-DNS.git
cd Dizdar-DNS
./gradlew assembleDebug
```
Output APK: `app/build/outputs/apk/debug/DizdarDns-v1.0.0.apk`

---

## Geliştirici & Lisans / Developer & License
- **Geliştirici / Developer:** **Erol Dizdar**
- **Web Sitesi / Website:** [https://www.eroldizdar.tr](https://www.eroldizdar.tr)
- **Sürüm / Version:** `v1.0.0`
- **Lisans / License:** [MIT License](LICENSE)
