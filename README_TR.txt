QEMU MOTORU EKLEME NOTU (v0.4)
============================
Bu proje ZIP'i QEMU ikilisini içermez. Bunun nedeni, Android ile uyumlu ve lisans/bağımlılıkları doğrulanmış bir QEMU derlemesinin bu çalışma ortamında üretilip test edilememiş olmasıdır.

Motoru eklemek için gereken konum (örnek, ARM64 Android host):
  app/src/main/jniLibs/arm64-v8a/libqemu-system-aarch64.so

QEMU çalıştırılabilir dosyası Android/Bionic ile uyumlu, cihazın host ABI'sine göre derlenmiş olmalı ve gerekli paylaşılan kütüphaneleri bulunmalıdır. Dosyanın adını .so yapmak tek başına onu Android ile uyumlu hale getirmez. QEMU'nun Linux için derlenmiş glibc ikilisi genellikle Android üzerinde doğrudan çalışmaz.

Bu proje dosya mevcutsa başlatmayı dener; uyumluluk garantisi vermez. Şimdilik seri/metin konsolu kullanılır. Grafik ekran, ağ, ses, USB, konuk ajanı ve ekran üzerinden VNC/SPICE aktarımı entegre edilmemiştir.

Güvenlik: Sadece kaynağına güvendiğiniz, Android cihazınız için derlenmiş motor dosyalarını ekleyin. Bilinmeyen ikilileri çalıştırmayın.
