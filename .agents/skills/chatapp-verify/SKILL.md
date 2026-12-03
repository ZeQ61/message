---
name: chatapp-verify
description: ChatApp bakım bulgusu için uygun maliyetli regresyon kapsamını seçer, Java veya React kontrollerini çalıştırır ve kapanış kanıtını kaydeder.
---

# Kanıtı değişiklikle eşleştir

- Java denetleyici ve servis değişikliklerinde önce ilgili JUnit sınıfını çalıştır. Örneğin backend dizininde Windows için `.\mvnw.cmd -Dtest=ChatMembershipTest test`, Unix için `./mvnw -Dtest=ChatMembershipTest test`. Kurulu Maven aynı POM'u kullanabilir. Özel sohbet denetleyicisi testi PostgreSQL veya Redis gerektirmez.
- Şema, sorgu veya dağıtılmış bildirim değiştiğinde yalnız mock testi yeterli olmaz. Etkilenen servislerle yalıtılmış entegrasyon testi seç. Test adresleri doğrulanmadan mevcut uygulama ayarlarıyla bağlam testi başlatma.
- React kaynakları için frontend dizininde kilitle uyumlu kurulumdan sonra ilgili testi ve gerektiğinde üretim derlemesini çalıştır. `npm ci` sürüm uyuşmazlığında durursa bu engeli kaydet. Eski bundle veya farklı bağımlılık sürümlerinden alınan sonucu mevcut kaynakların doğrulaması sayma.
- Yeni regresyon kontrolünün mümkünse eski sürümde ilgili nedenle başarısız, düzeltmeden sonra başarılı olduğunu göster. Araç zinciri hatasını uygulama hatasından ayır.
- Plan satırında doğrulanan davranışı ve eksik kalan ortamı belirt. Fark incelemesinde yalnız hedef kaynaklar ile bunlara ait test ve yapılandırmaların değiştiğini kontrol et.
