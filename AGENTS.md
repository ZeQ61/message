# ChatApp bakım düzeni

Kullanıcıyla Türkçe çalış. Rapor numarasını ve sonraki işi [iyileştirme planından](docs/iyilestirme-plani.md) al. Önce mevcut dalda bulgunun hâlâ geçerli olduğunu kontrol et.

## İş paylaşımı

- Ana ajan kapsamı, kabul ölçütünü ve entegrasyonu üstlenir. Tek katmanlı düzeltmeyi doğrudan yapar. Her iş için yardımcı açmak gerekmez.
- Bağımsız bir uygulama veya test parçası varsa `chatapp_worker` kullan. Dosya sahipliğini devretmeden önce belirt. Aynı dosyayı iki ajan eşzamanlı düzenlemesin.
- Yetki, veri göçü veya mesaj gizliliğini etkileyen bir değişiklikte `chatapp_reviewer` ile bağımsız bir kontrol yap. İncelemeyi değişiklik ve çağıranlarıyla sınırla. Küçük işlerde ana ajan test sonucunu kendisi denetler.
- Bir yardımcıya bulgu numarası, beklenen davranış, ilgili dosyalar ve tek teslim ölçütü yeter. Bir sonraki ajanı öncekinin sonuçları yeni bir karar gerektirdiğinde aç. Varsayılan çalışma düzeni ana ajan ve en fazla bir etkin yardımcıdır.

## Beceri seçimi

- `chatapp-access` özel sohbet üyeliği, hesap türü, grup aboneliği veya kimlik bilgilerinin dışarı çıkması.
- `chatapp-contract` React, REST, STOMP ve medya servisleri arasındaki veri sözleşmesi veya teslim onayı.
- `chatapp-verify` bir değişikliğin hangi kontrolle doğrulanacağı ve rapor maddesinin hangi kanıtla kapatılacağı.

Her işi bitirirken plan satırına sonucu ve çalıştırılan kontrolü kaydet. Gerçek servis testi veya dağıtım yapılmadıysa bunu belirt. Kaynak aramalarını önce `backend/src/main/java`, `backend/src/test` ve `frontend/src` ile sınırla. Repoda izlenen derleme çıktıları ve günlükler kaynak kodun yerine geçmez.
