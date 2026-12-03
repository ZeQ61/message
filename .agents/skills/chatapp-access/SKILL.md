---
name: chatapp-access
description: ChatApp'te kullanıcı ve yönetici yetkisi, özel sohbet üyeliği, grup aboneliği ve kullanıcı verisinin dışarı çıktığı yanıtlar için düzeltme ve erişim sınırı incelemesi.
---

# Erişim sınırını doğrula

1. İşlemi yapan hesabı, korunan kaynağı ve istenen işlemi belirle. REST için controller ve servis, WebSocket için CONNECT kimliği ile SEND veya SUBSCRIBE kararını takip et. Arayüzdeki rol veya kullanıcı kimliği sunucudaki izin kararının yerini tutmaz.
2. Özel sohbet oluşturma iki katılımcıyı seçer. STOMP üzerinden katılım bildirimi ile kalıcı üyelik değişikliğini ayrı değerlendir. Grup kabulü ve yönetici kaydı farklı kurallara sahiptir.
3. Spring'in döndürdüğü nesneyi iç içe alanlarıyla kontrol et. Kullanıcı ve yönetici aynı adı taşıyabiliyorsa servisin hangi hesabı yüklediğini doğrula.
4. Pozitif ve negatif durumları aynı sınırda test et. Reddedilen istekte okuma, yazma veya yayın gibi yan etkinin oluşmadığını gözle. Var olan veri değişecekse düzeltme ile veri geçişini ayrı planla.
