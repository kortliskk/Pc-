# MOBIUS PC v0.5 — Gerçek QEMU entegrasyonu

## Mimari

- MOBIUS ana ekranı WebView içinde yerel APK varlığı olarak açılır.
- WebView içinden `MobiusNative.startVM()` çağrıldığında Android uygulaması upstream Limbo `LimboEmuActivity` ekranını açar.
- QEMU, Android ile uyumlu native `libqemu-system-x86_64.so` ve destek kütüphaneleri olarak APK içine paketlenir. Bunlar bağımsız uygulama dosyaları değildir; Android JNI tabanlı QEMU front-end'i tarafından yüklenir.
- QEMU motoru Limbo'nun native Android SDL arayüzüyle çalışır; `ProcessBuilder` ile `.so` dosyasını çalıştırmaya çalışılmaz.

## Neden x86_64 konuğu?

x86_64 Linux/PC yazılımlarıyla daha geniş uyumluluk sağlar, ancak ARM64 Android tablette stok çekirdek altında TCG yazılım emülasyonu yavaş olabilir. QEMU KVM hızlandırması Android stok tabletlerde varsayılan olarak erişilebilir değildir.

## Derleme hattı

`scripts/build_mobius_qemu.sh` şu kaynakları getirir:
- Limbo Android QEMU front-end ve yamaları
- QEMU 5.1.0
- GLib 2.56.1
- libffi 3.3
- pixman 0.40.0
- SDL2 2.0.8

Sonra ARM64 Android host üzerinde x86_64 guest motorunu derler, MOBIUS ana ekranını ve native QEMU front-end'ini bir APK'ye birleştirir.

## Test listesi

Derleme başarılı olduktan sonra gerçek cihaz testi gerekir:
1. APK yükleme/açılma (Android 10 ARM64).
2. `libqemu-system-x86_64.so` ve bağımlılıkların APK içinde bulunduğunu doğrulama.
3. QEMU yapılandırma ekranı açma.
4. Küçük, yasal olarak kullanılabilir bir x86_64 Linux imajını seçme.
5. RAM'i 512 MB veya daha düşük başlatıp konuk sistemi önyükleme.
6. Durdurma / kapatma / disk kalıcılığı / ağ işlevlerini deneme.

Bu doğrulamalar henüz yapılmış değildir. İş akışı gerçek motoru derlemek için hazırlandı ancak sonuç başarıyla çalıştırılana dek deneysel kabul edilmelidir.
