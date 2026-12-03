---
name: chatapp-contract
description: ChatApp React ekranı, REST veya STOMP servisi ve Spring işleyicisi arasındaki adres, yük, yanıt, hata ve teslim sözleşmesi uyuşmazlıklarını giderir.
---

# Ekrandan kalıcı sonuca kadar izle

Etkin ekranın import ettiği servisten başla. Bu projede benzer adlı api, AuthService, websocket ve WebSocketService uygulamaları var. Önce gerçekten kullanılanı belirle.

- REST veya medya için istemcinin URL, yöntem, form alanı, yanıt anahtarı ve hata davranışını Spring eşlemesi ve servisin gerçek dönüşüyle yan yana kontrol et.
- Canlı mesaj için STOMP hedefini, bağlı kimliği, veritabanı kaydını ve gönderene dönen onayı izle. İstemci yayın çağrısının dönmesi tek başına kaydın kanıtı değildir.
- Bir kullanıcıya gösterilen son durumu ve hatada hangi verinin kalacağını tanımla. Medya için bulut yüklemesi başarılı, mesaj kaydı başarısız durumunu da kapsa. Yeniden bağlanmada aynı olayın kaç kez işlendiğini doğrula.
- Kontrol sırasında kullanılan API ve WebSocket adreslerini incele. Yerel arayüz uzak sisteme gidiyorsa test verisini yalıtılmış hedefe yönlendir.
