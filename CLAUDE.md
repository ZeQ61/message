# ChatApp — Proje Rehberi

Gerçek zamanlı mesajlaşma uygulaması. Monorepo:

- `backend/` — Spring Boot 3.4.5, Java 17, Maven (`./mvnw`). Paket: `com.example.chatapp`
  - `controller/` REST (`/user`, `/friendship`, `/admin`, `/api/chats`, `/api/groups`, `/api/media`)
  - `websocket/` STOMP `@MessageMapping` controller'ları + `WebSocketMessageDispatcher`
  - `messaging/` Redis pub/sub (`RedisMessagePublisher` → `RedisMessageSubscriber` → STOMP); çoklu instance için
  - `service/`, `repository/` (Spring Data JPA), `model/` (JPA entity), `dto/`, `exception/` (`GlobalExceptionHandler`)
  - `config/` Security (JWT filtre, `SecurityConfig` permitAll listesi), `WebSocketConfig` (CONNECT'te JWT doğrulama, rate limiter), Redis, CORS, Cloudinary, `DatabaseMigrationRunner`
  - DB: PostgreSQL, `ddl-auto=update`. Mesaj içerikleri `EncryptionService` ile AES şifreli saklanır.
- `frontend/` — React 18 (CRA / react-scripts), react-router v6, axios, `@stomp/stompjs` + `sockjs-client`, SCSS, Bootstrap, framer-motion
  - `src/services/` API katmanı (`api.js` axios instance + interceptor'lar, `chatService`, `groupService`, `userService`, `MediaService`, `WebSocketService.js`, `websocket.js`)
  - `src/pages/` sayfalar, `src/components/`, `src/context/` (AuthContext, ThemeContext), `src/styles/*.scss`
  - Token `localStorage` (`token`, admin için `adminToken`).
- `backend/src/main/resources/static/build/` → derlenmiş frontend kopyası; elle düzenleme.

## STOMP sözleşmesi
- Endpoint `/ws` (SockJS). Uygulama prefix `/app`, broker `/topic`, `/queue`, user prefix `/user`.
- İstemci → sunucu: `/app/chat.sendMessage`, `/app/chat.join`, `/app/chat.typing`, `/app/status`, `/app/group.message.{groupId}`, `/app/group.join.{groupId}`
- Sunucu → istemci: `/user/queue/messages`, `/user/queue/typing-indicators`, `/user/queue/notifications`, `/user/queue/chat-status`, `/user/queue/friendship`, `/topic/group/{groupId}`, `/topic/status`, `/topic/friendship`

## Kurallar
- Sırlar (DB şifresi, `jwt.secret`, `encryption.secret`, Cloudinary anahtarları) asla koda/commit'e yazılmaz; `${ENV_VAR}` kullan.
- Backend endpoint eklerken/değiştirirken ilgili `frontend/src/services/*` çağrısını da güncelle; `api-contract-check` skill'i ile doğrula.
- Kod yorumları ve log mesajları mevcut stile uygun olarak Türkçe.
- Komutlar: backend `cd backend && ./mvnw -q compile` / `./mvnw test`; frontend `cd frontend && npm ci && CI=true npm test -- --watchAll=false` / `npm run build`.

## Orkestrasyon (kullanıcı talimatı)
Kullanıcı görevlerde ajan adı vermez. Ana ajan orkestra şefidir: görevi analiz eder, parçalara böler, her parçayı uygun alt ajana verir, sonuçları birleştirip doğrular ve kullanıcıya özetler. Kullanıcıya hangi ajanı kullanacağını sormaz.

| Görev türü | Ajan |
|---|---|
| REST endpoint, service, JPA entity/repository, DTO, SecurityConfig | `spring-backend-dev` |
| Sayfa, bileşen, axios servisleri, SCSS, routing | `react-frontend-dev` |
| WebSocket/STOMP, Redis pub/sub, yazıyor/online durumu, bildirim, çift/kayıp mesaj | `realtime-messaging-specialist` |
| Güvenlik incelemesi (salt okunur) | `security-auditor` |
| Test yazma/çalıştırma | `test-engineer` |
| Değişiklik bittikten sonra inceleme (salt okunur) | `fullstack-code-reviewer` |

Akış:
1. Görevi böl. Hem backend hem frontend gerektiriyorsa önce sözleşmeyi (method, path, payload / STOMP hedefi) ana ajan belirler ve iki ajana aynı sözleşmeyi verir; bağımsız parçalar paralel çalışır.
2. Kod değiştiren işlerden sonra `test-engineer` (gerekiyorsa) ve ardından `fullstack-code-reviewer` çalışır; bulunan hatalar ilgili ajana geri verilir.
3. Tek dosyalık / birkaç satırlık küçük işleri ana ajan kendisi yapar (alt ajan başlatmak bu işlerde daha çok token harcar).
4. Ajanlara verilen talimat kendi içinde yeterli olmalı: amaç, ilgili dosyalar, sözleşme, bitti kriteri.

## Skill'ler (`.claude/skills/`)
`add-rest-endpoint`, `add-websocket-event`, `db-schema-change`, `api-contract-check`, `build-and-test`
