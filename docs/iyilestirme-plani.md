# ChatApp düzeltme sırası

Numaralar 3 Aralık 2026 tarihli inceleme raporunun 855dce7 sürümündeki bulgularıdır. Yerel doğrulama ve canlıya alınma ayrı aşamalardır.

| Sıra | Rapor | Kapsam | Durum / sonraki doğrulama |
| --- | --- | --- | --- |
| 1 | 01 | Özel sohbet üyeliği | Yerel düzeltme doğrulandı. ChatMembershipTest içinde eski sürümde 1 başarısız, düzeltmeden sonra 3/3 başarılı. Kontroller eski yolun kaldırılması, üye erişimi ve üye olmayan hesabın reddi. Tarayıcı testi ve dağıtım bekliyor. |
| 2 | 02, 05 | Yönetici kaydı, parola ve yetki | Yerelde doğrulandı. AdminAccessTest 7/7, ChatMembershipTest 3/3 geçti. H2 eski şemadan yükseltme, BCrypt, aynı adlı hesaplar, HTTP ve STOMP yetki sınırları kapsandı. PostgreSQL dağıtımı ve tarayıcı testi bekliyor. |
| 3 | 19 | Toplu profil bakımı | Yerelde doğrulandı. H2 üzerinde normal kullanıcı, anonim istek ve eski GET rotası sonrasında tüm kullanıcı kayıtları aynı kaldı. Yönetici POST isteği 4 uygun görseli güncelledi, tekrarı 0 kayıt değiştirdi. AdminAccessTest ve ChatMembershipTest toplam 12/12 geçti. Canlıya alınmadı. |
| 3 | 03 | Grup yanıtlarındaki kullanıcı alanları | Yerelde doğrulandı. Üye listesi yalnızca id, username ve profileImageUrl, yönetici listesi yalnızca id döndürüyor. Her iki liste grup dışındaki hesaba 403 veriyor. GroupResponseTest, liste ve hata gövdelerinde, mesaj geçmişinde ve bekleyen davetlerde parola alanını ve örnek BCrypt özetlerini denetliyor. Grup yanıtı, yönetici erişimi ve sohbet üyeliği testleri toplam 17/17 geçti. Canlıya alınmadı. |
| 3 | 04 | Grup aboneliği | Yerelde doğrulandı. GroupSubscriptionTest, H2 ve Spring mesaj brokerı üzerinde üye ve grup yöneticisine teslimi, başka grubun yöneticisinin ve anonim oturumun reddini doğruladı. Üyeliği kaldırılan oturuma sonraki mesaj ulaşmadı. İstemcinin doğrudan konuya yayını reddedildi. Önceki üç test sınıfıyla toplam 20/20 geçti. Tarayıcı, çok sunuculu Redis testi ve dağıtım yapılmadı. |
| 4 | 06 | Zorunlu JWT ve mesaj şifreleme anahtarları | Yerelde doğrulandı. İki anahtar ayrı ayrı eksik, boş veya yalnızca boşluk olduğunda başlangıç reddedildi. Geçerli ayarlarla JWT doğrulandı, yeni mesaj şifrelenip çözüldü ve önceki biçimde şifrelenmiş test mesajı aynı anahtarla okundu. SecretConfigurationTest düzeltme öncesi 4 başarısız, düzeltme sonrası 7/7 başarılı. Önceki 20 testle toplam 27/27 geçti. Dağıtım ve gerçek servis testi yapılmadı. Dağıtımdan önce mevcut anahtarla korumalı bir veri kopyasında eski bir mesajın okunabildiğini doğrula. |
| 4 | 07, 08 | Günlükler ve şifreleme açıklaması | Açık. |
| 5 | 13, 14, 15, 20 | Tekrarlanabilir kurulum, yerel hedefler ve testler | Açık. Arayüz doğrulaması gerektiren işi engelliyorsa 13 ve 14'ü öne al. |
| 6 | 16 | Sürümlü şema geçişi | Açık. Eski şemadan yükseltme ve ikinci açılışı dene. |
| 7 | 09, 10, 11, 12, 21 | Medya, teslim onayı, grup ekranı ve arkadaşlık | Açık. Gönderen, alıcı ve kayıt durumunun tutarlılığını doğrula. |
| 8 | 17, 18 | Geçmiş sayfalama ve oturum yenileme | Açık. Sayfa sınırı ve süre dolumu davranışlarını doğrula. |
