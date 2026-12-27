---
name: data-room
description: "Room : changement d'entité → version + schéma exporté, migration seulement sur demande (sinon destructive), champ seulement pour une donnée absente, convertisseurs couverts par R8."
paths:
  - "app/src/main/java/fr/harmoniamk/statsmkworld/database/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/datasource/local/**"
  - "app/schemas/**"
---

# Room : version, schémas, migrations

- Tout changement d'entité (`database/entities/`) incrémente `version` de `MKDatabase` (11
  actuellement) ; le schéma est exporté dans `app/schemas/`.
- La base est en `fallbackToDestructiveMigration()` : une montée de version sans migration
  déclarée efface les données locales, ré-hydratées depuis Firebase / MKCentral. Ne pas écrire de
  migration sans demande.
- Les migrations existantes sont déclarées dans `autoMigrations` de `MKDatabase` ; elles
  s'appuient sur les schémas exportés, à ne pas modifier après coup.
- Ajouter un champ seulement pour une donnée absente de l'app (pas pour un asset embarqué).
- Les `clear*()` des DAO font `DELETE FROM …` sans filtre : cf. `data-repositories.md`
  (§ écriture destructive).
- Les convertisseurs (`database/converters/`) passent par Moshi ; tout type sérialisé reste
  couvert par les règles R8 (cf. `build-release-securite.md`).
- Convertisseur : un échec de parsing est tracé (Crashlytics) avant le repli liste vide ; un
  adaptateur Moshi qui ignore un jeton appelle `skipValue()`.
