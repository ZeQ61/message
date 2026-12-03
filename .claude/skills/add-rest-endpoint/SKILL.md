---
name: add-rest-endpoint
description: Bu projede uçtan uca yeni bir REST özelliği/endpoint'i ekleme adımları (entity → repository → DTO → service → controller → SecurityConfig → frontend servis → sayfa). Yeni API, yeni CRUD, mevcut endpoint'e alan ekleme gibi işlerde kullan.
---

# Uçtan uca REST endpoint ekleme

Backend kökü: `backend/src/main/java/com/example/chatapp/`. Frontend kökü: `frontend/src/`.

## 1. Tasarla
- Method + path'i mevcut prefix'lere uydur: kullanıcı `/user/...`, arkadaşlık `/friendship/...`, sohbet `/api/chats/...`, grup `/api/groups/...`, medya `/api/media/...`, admin `/admin/...`.
- İstek/yanıt alanlarını yaz; kimin çağırabileceğini (yetki kuralı) netleştir.

## 2. Backend
1. **Entity** (`model/`) — gerekiyorsa alan ekle. Şema değişikliği varsa `db-schema-change` skill'ine bak.
2. **Repository** (`repository/`) — Spring Data türetilmiş sorgu ya da `@Query`. Koleksiyon çekerken N+1'e dikkat (`JOIN FETCH`).
3. **DTO** (`dto/`) — istek için `XxxRequest` (`jakarta.validation` anotasyonları: `@NotBlank`, `@Size`...), yanıt için `XxxResponse`/`XxxDTO`. Entity döndürme.
4. **Service** (`service/`) — `@Transactional`; mevcut kullanıcıyı `Principal.getName()` → `UserService.findByUsername` ile al; yetkiyi burada kontrol et, ihlalde `exception.AccessDeniedException`, bulunamazsa `ResourceNotFoundException` fırlat. Mesaj içeriği yazılıyorsa `EncryptionService.encrypt`, okunuyorsa `decrypt`.
5. **Controller** (`controller/`) — ince: `@Valid @RequestBody`, `Principal principal`, service çağrısı, `ResponseEntity.ok(dto)`.
6. **Gerçek zamanlı yan etki** varsa (ör. diğer kullanıcıya bildirim) `WebSocketMessageDispatcher` / `RedisMessagePublisher` üzerinden yayınla — ayrıntı `add-websocket-event` skill'inde.
7. **SecurityConfig** — varsayılan olarak endpoint kimlik doğrulama ister. Yalnızca gerçekten herkese açık olacaksa `permitAll` listesine ekle.
8. Derle: `cd backend && ./mvnw -q -DskipTests compile`.

## 3. Frontend
1. İlgili servise fonksiyon ekle (`services/chatService.js`, `groupService.js`, `userService.js`, `MediaService.js` veya `api.js` içindeki servis nesneleri). Paylaşılan `api` axios instance'ını kullan — token interceptor'dan gelir. Admin uçları için `adminApi`.
2. Sayfa/bileşende servisi çağır; yükleniyor/hata durumlarını yönet, hatayı `Toast` ile Türkçe göster.
3. Derle: `cd frontend && CI=true npm run build`.

## 4. Doğrula
- `python3 .claude/skills/api-contract-check/scripts/check_contract.py` — yeni frontend çağrısı backend'de eşleşmeli.
- Service için birim test ekle (bkz. `test-engineer` ajanı / `build-and-test` skill'i): en az mutlu yol + yetkisiz kullanıcı.
