---
name: build-and-test
description: Bu projede backend (Maven/Spring Boot) ve frontend (CRA/npm) derleme, test, yerel çalıştırma ve Docker komutları; gerekli ortam değişkenleri ve bu bulut ortamındaki kısıtlar. Değişikliği doğrularken, test çalıştırırken veya uygulamayı ayağa kaldırırken kullan.
---

# Derleme, test ve çalıştırma

## Backend (`backend/`)
```bash
cd backend
./mvnw -q -DskipTests compile          # hızlı derleme kontrolü
./mvnw test -Dtest=EncryptionServiceTest   # tek test sınıfı
./mvnw test                             # tüm testler
./mvnw -DskipTests package              # target/message-0.0.1-SNAPSHOT.jar
```
- Java 17 gerekir. İlk çalıştırmada bağımlılıklar indirilir (birkaç dakika).
- `@SpringBootTest` (ör. `ChatappApplicationTests.contextLoads`) gerçek PostgreSQL + Redis ister; bu ortamda yoksa başarısız olur — bunu "ortam eksik" olarak raporla, testi devre dışı bırakma.

### Yerel çalıştırma için ortam değişkenleri
`DB_USERNAME`, DB şifresi/URL değişkenleri, `REDIS_HOST`, `REDIS_PORT`, Redis şifresi, `CLOUDINARY_CLOUD_NAME` + Cloudinary anahtarları, JWT ve şifreleme sırları — tam adlar için `backend/src/main/resources/application.properties` içindeki `${...}` yer tutucularına bak. Değerleri asla commit'leme; `backend/.env` git'te yok sayılır.
```bash
docker compose up -d redis   # kökteki docker-compose.yml yalnızca Redis içerir
cd backend && ./mvnw spring-boot:run   # port 8081
```

## Frontend (`frontend/`)
```bash
cd frontend
npm ci                                   # node_modules yoksa
CI=true npm test -- --watchAll=false     # Jest, etkileşimsiz
CI=true npm run build                    # ESLint uyarıları CI=true'da hata sayılır
npm start                                # geliştirme sunucusu, port 3000
```
- `src/services/api.js` ve `WebSocketService.js` API adresini sabit olarak `https://api.zekicalikoglu.info` kullanıyor; yerel backend'e bağlanmak için bu adresler/`src/config/constants.js`/`setupProxy.js` incelenmeli. Üretim adresini kalıcı olarak değiştirme.

## Derlenmiş frontend'i backend'e kopyalama
`backend/src/main/resources/static/build/` frontend build çıktısının kopyasıdır. Yalnızca kullanıcı isterse: `cd frontend && npm run build && rm -rf ../backend/src/main/resources/static/build && cp -r build ../backend/src/main/resources/static/build`.

## Docker (backend)
`backend/Dockerfile` çok aşamalı: `docker build -t chatapp-backend backend/`.

## Rapor
Hangi komutu çalıştırdığını, geçen/başarısız sayısını ve başarısızlığın kod mu ortam mı kaynaklı olduğunu açıkça yaz.
