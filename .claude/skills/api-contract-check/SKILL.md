---
name: api-contract-check
description: Frontend'in (frontend/src) yaptığı HTTP çağrılarını ve STOMP hedeflerini backend'in (Spring @*Mapping, @MessageMapping, convertAndSend) sunduklarıyla karşılaştırarak uyuşmazlıkları bulur. Endpoint ekleme/değiştirme/silme sonrası, kod incelemesinde veya "404 alıyorum / mesaj gelmiyor" hatalarında kullan.
---

# API sözleşme kontrolü

Repo kökünden çalıştır:
```bash
python3 .claude/skills/api-contract-check/scripts/check_contract.py
python3 .claude/skills/api-contract-check/scripts/check_contract.py --list   # tüm endpoint ve çağrıları da listele
```

Betik şunları raporlar:
1. **Eşleşmeyen frontend REST çağrıları** — `api.get('/x')`, `axios.post(\`${API}/x\`)`, `fetch(...)` gibi çağrılardan çıkarılan method+path'in backend'de karşılığı yok.
2. **Kullanılmayan backend endpoint'leri** — bilgi amaçlı (admin/bakım uçları olabilir).
3. **STOMP**: frontend'in `send/publish` ettiği `/app/...` hedefinin backend'de `@MessageMapping` karşılığı yok; frontend'in abone olduğu `/user/queue/...`, `/topic/...` hedeflerine backend'de hiç yayın yapılmıyor.

## Sınırlar
- Statik analizdir: dinamik oluşturulan URL'ler (`${base}${path}`) `*` ile eşlenir ve bazen yakalanamaz; sonuçları `grep` ile teyit et.
- HTTP method eşleşmesi yalnızca çağrıdan method çıkarılabiliyorsa yapılır.
- Uyuşmazlık bulursan hangi tarafın doğru olduğuna (backend mi frontend mi) kodu okuyarak karar ver; düzeltmeyi ilgili ajana (`spring-backend-dev` / `react-frontend-dev`) bırak ya da açıkça yap.
