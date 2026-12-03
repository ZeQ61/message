---
name: db-schema-change
description: JPA entity'sine alan/ilişki ekleme, yeni tablo, enum'a (MessageType vb.) değer ekleme gibi PostgreSQL şema değişikliklerini bu projede güvenle yapma adımları. ddl-auto=update'in yapamadığı değişiklikleri (CHECK constraint, kolon tipi, NOT NULL) nasıl ele alacağını anlatır.
---

# Şema değişikliği

Proje `spring.jpa.hibernate.ddl-auto=update` kullanır: Hibernate yeni tablo/kolon **ekler**, ama şunları **yapmaz**: kolon silme/yeniden adlandırma, tip değiştirme, mevcut satırlı tabloya `NOT NULL` kolon (default'suz), enum `CHECK` constraint'ini güncelleme.

## Yeni kolon / ilişki
1. Entity'ye (`backend/src/main/java/com/example/chatapp/model/`) alanı ekle. Mevcut satırlar için nullable bırak ya da `@Column(columnDefinition = "... DEFAULT ...")` ver.
2. İlişkilerde varsayılan `FetchType.LAZY` tercih et; JSON'a entity değil DTO dön.
3. Gerekli DTO ve mapper'ları güncelle; frontend'de alanı kullanan yerleri güncelle.

## Enum'a değer ekleme (kritik)
`@Enumerated(EnumType.STRING)` alanlar için Hibernate bir `CHECK (type IN (...))` constraint'i oluşturur ve `update` modu onu genişletmez → yeni değerle kayıt `violates check constraint` hatası verir.
1. Enum'a değeri ekle (`model/MessageType.java` vb.).
2. `config/DatabaseMigrationRunner.java` içindeki `DROP CONSTRAINT IF EXISTS ... / ADD CONSTRAINT ... CHECK (type IN (...))` listesine **tüm** değerleri yaz (ilgili tablo: `group_messages`, `messages`...). Migration idempotent olmalı (`IF EXISTS`).
3. `backend/src/main/resources/update_message_type_constraint.sql` dosyasını da aynı listeyle güncelle (manuel uygulama için referans).

## Yıkıcı değişiklikler (silme, yeniden adlandırma, tip değişimi)
- Önce kullanıcıya veri kaybı riskini bildir ve onay al.
- `DatabaseMigrationRunner`'a idempotent SQL ekle (`ALTER TABLE ... IF EXISTS`), veri taşıma gerekiyorsa önce kopyala sonra sil.
- Büyüyen migration ihtiyacı için Flyway'e geçişi öner (şimdilik projede yok).

## Doğrula
- `cd backend && ./mvnw -q -DskipTests compile`.
- `@DataJpaTest` ile entity'nin kaydedilip okunabildiğini test et (bkz. `test-engineer`).
- Şifreli içerik alanlarında (mesaj `content`) kolon uzunluğu: AES + Base64 çıktısı düz metinden uzundur; `VARCHAR(255)` yerine `TEXT` kullan.
