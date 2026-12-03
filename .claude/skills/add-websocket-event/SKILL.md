---
name: add-websocket-event
description: Bu projede yeni bir gerçek zamanlı (STOMP/SockJS + Redis pub/sub) olay ekleme ya da mevcut bir olayı değiştirme adımları — ör. okundu bilgisi, mesaj silme/düzenleme yayını, tepki (reaction), grup bildirimi. İki ucun (Spring @MessageMapping/convertAndSend ve React WebSocketService subscribe/send) uyumunu garanti eder.
---

# Yeni WebSocket olayı ekleme

## Mevcut sözleşme
- Endpoint `/ws` (SockJS). İstemci → sunucu prefix `/app`. Broker `/topic` (yayın), `/queue` (kişiye), user prefix `/user`.
- Kimlik: CONNECT frame `Authorization: Bearer <jwt>` → `WebSocketConfig` interceptor'ı `UserPrincipal` set eder; handler'da `Principal principal` ile alınır.
- Mevcut olaylar için `CLAUDE.md` → "STOMP sözleşmesi".

## Adımlar

### 1. Olay sözleşmesini yaz (kod yazmadan önce)
| Alan | Değer |
|---|---|
| İstemci gönderim hedefi | `/app/<alan>.<eylem>` (ör. `/app/chat.read`) — sunucu tetikliyorsa yok |
| Sunucu handler | `@MessageMapping("<alan>.<eylem>")` |
| Yayın hedefi | kişiye: `convertAndSendToUser(username, "/queue/<ad>")` → istemci `/user/queue/<ad>`'e abone; gruba: `/topic/group/{id}` |
| Payload | alan adları + tipler (JSON) |
| Yetki | kim gönderebilir / kim alabilir |

Kişiye özel veriyi geniş `/topic/...` kanalına basma.

### 2. Backend
1. Payload DTO'su: `websocket/` paketinde (mevcut `TypingIndicator`, `StatusMessage`, `FriendshipMessage` örneklerine bak).
2. Handler: ilgili controller'a (`ChatWebSocketController`, `TypingIndicatorController`, `StatusController`) `@MessageMapping` metodu. `Principal`'dan kullanıcıyı bul, katılımcı/üye kontrolünü service üzerinden yap. Kalıcı olması gereken veriyi önce DB'ye yaz.
3. Yayın: doğrudan `SimpMessagingTemplate` yerine `WebSocketMessageDispatcher`'a metot ekle.
4. Çoklu instance: olay diğer instance'lardaki kullanıcılara da gitmeliyse `RedisMessagePublisher`'a `publishXxx` ekle (yeni `MessageEnvelope` type'ı ile) ve `RedisMessageSubscriber`'da bu type için dalı ekle; subscriber kendi `instanceId`'sinden gelen zarfı atlamalı ki çift teslim olmasın.
5. Sunucu-tetikli olay (REST sonrası bildirim) ise service'ten dispatcher/publisher çağır.
6. `cd backend && ./mvnw -q -DskipTests compile`.

### 3. Frontend
1. `src/services/WebSocketService.js` (ve kullanılıyorsa `websocket.js`) içinde: gönderim için `sendXxx(payload)` → `stompClient.send('/app/...', {}, JSON.stringify(payload))`; abonelik için `onXxx(handler)` kaydı ve `setupSubscriptions()` içinde `subscribe('/user/queue/<ad>', ...)`. Yeniden bağlanmada aboneliğin tekrar kurulduğundan ama çoğalmadığından emin ol.
2. Bileşende `useEffect` içinde handler'ı kaydet, cleanup'ta kaldır. Listeye eklerken `id` ile tekilleştir.
3. `cd frontend && CI=true npm run build`.

### 4. Doğrula
- Hedef dizgelerini iki tarafta grep'le: `grep -rn "<ad>" backend/src/main/java frontend/src`.
- Handler için birim test: `SimpMessagingTemplate`/dispatcher mock'lanır, yetkisiz `Principal` → yayın yapılmaz.
- Canlı deneme Redis ister: `docker compose up -d redis` (ortamda Docker yoksa belirt).
