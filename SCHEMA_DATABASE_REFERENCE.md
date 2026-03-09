# 📊 RÉFÉRENCE SCHÉMA BASE DE DONNÉES DIBI

## Vue d'ensemble

Base de données Supabase PostgreSQL avec 9 tables principales pour gérer:
- Authentification double (Google OAuth + Téléphone)
- Contenus culturels générés par IA
- Algorithme de recommandation personnalisé
- Notifications via Supabase Realtime
- Statistiques et monitoring

---

## 📋 TABLES PRINCIPALES

### 1. `profiles` - Profils utilisateurs
```sql
id                    uuid PRIMARY KEY
email                 text UNIQUE
phone_number          text UNIQUE          -- ✨ Authentification SMS
google_id             text UNIQUE          -- ✨ Authentification Google
full_name             text
avatar_url            text
is_premium            boolean (false)
onboarding_completed  boolean (false)
last_login_at         timestamp
created_at            timestamp
updated_at            timestamp
```

**Particularités:**
- Supporte DEUX méthodes d'authentification
- `email` OU `phone_number` peut être null (mais pas les deux)
- RLS activé: lecture publique, modification restreinte

---

### 2. `themes` - Thèmes de contenu
```sql
id           serial PRIMARY KEY
name         text UNIQUE NOT NULL
description  text
icon_url     text
created_at   timestamp
```

**Thèmes par défaut (8):**
1. Histoire précoloniale
2. Figures historiques
3. Culture et traditions
4. Art et artisanat
5. Gastronomie
6. Langues et littérature
7. Musique et danse
8. Architecture

---

### 3. `contents` - Contenus générés par IA
```sql
id                   uuid PRIMARY KEY
theme_id             int → themes(id)
title                text NOT NULL
body                 text NOT NULL
summary              text                 -- Pour notifications
source               text
difficulty_level     int (1-3)            -- 1=Facile, 2=Moyen, 3=Avancé
estimated_read_time  int (3)              -- En minutes
image_url            text                 -- Image générée pour partage
metadata             jsonb                -- Données IA supplémentaires
created_at           timestamp
updated_at           timestamp
```

**Particularités:**
- Contenu généré par Gemini ou OpenAI
- `metadata` stocke les infos de génération (prompt, tokens, etc.)
- Index sur `theme_id` et `created_at` pour performance

---

### 4. `interactions` - Interactions utilisateur
```sql
user_id     uuid → profiles(id)
content_id  uuid → contents(id)
liked       boolean
viewed      boolean (true)
shared      boolean (false)
created_at  timestamp

PRIMARY KEY (user_id, content_id)
```

**Particularités:**
- Clé composite: un utilisateur ne peut interagir qu'une fois par contenu
- Trigger automatique: un like augmente le poids du thème dans `user_preferences`
- Utilisé par l'algorithme de recommandation

---

### 5. `user_preferences` - Préférences thématiques
```sql
user_id     uuid → profiles(id)
theme_id    int → themes(id)
weight      decimal(3,2) (1.0)    -- Entre 0.0 et 2.0
created_at  timestamp
updated_at  timestamp

PRIMARY KEY (user_id, theme_id)
```

**Particularités:**
- `weight = 1.0` : neutre
- `weight > 1.0` : préférence positive (max 2.0)
- `weight < 1.0` : préférence négative (min 0.0)
- Mis à jour automatiquement par trigger quand l'utilisateur like un contenu
- Utilisé par l'algorithme Pref-Algo pour scorer les contenus

---

### 6. `notification_settings` - Paramètres de notification
```sql
user_id          uuid PRIMARY KEY → profiles(id)
enabled          boolean (true)
preferred_hour   int (9)              -- 0-23
preferred_minute int (0)              -- 0-59
timezone         text ('UTC')
last_sent_at     timestamp
created_at       timestamp
updated_at       timestamp
```

**Particularités:**
- Un seul enregistrement par utilisateur
- Utilisé par le service de notification pour envoyer le contenu quotidien
- `last_sent_at` évite les doublons

---

### 7. `notifications` - Notifications envoyées
```sql
id          uuid PRIMARY KEY
user_id     uuid → profiles(id)
title       text NOT NULL
body        text NOT NULL
content_id  uuid → contents(id)
image_url   text
type        text ('daily_content')
read        boolean (false)
read_at     timestamp
created_at  timestamp
```

**Particularités:**
- Remplace Firebase Cloud Messaging
- Utilise Supabase Realtime pour push en temps réel
- Android écoute les changements avec `.on('INSERT')`
- Index sur `(user_id, read)` pour requêtes rapides

---

### 8. `content_delivery_log` - Historique de livraison
```sql
id                uuid PRIMARY KEY
user_id           uuid → profiles(id)
content_id        uuid → contents(id)
delivered_at      timestamp
score             decimal(5,2)         -- Score de l'algorithme
algorithm_version text ('v1')

UNIQUE (user_id, content_id)
```

**Particularités:**
- Évite d'envoyer deux fois le même contenu à un utilisateur
- Stocke le score de l'algorithme pour analyse
- Permet de tracer quelle version de l'algorithme a été utilisée

---

### 9. `ai_generation_logs` - Logs de génération IA
```sql
id                 uuid PRIMARY KEY
provider           text NOT NULL        -- 'openai' ou 'gemini'
model              text NOT NULL        -- 'gpt-4', 'gemini-pro', etc.
prompt_tokens      int
completion_tokens  int
total_cost         decimal(10,6)
contents_generated int (0)
status             text ('success')
error_message      text
created_at         timestamp
```

**Particularités:**
- Audit trail de toutes les générations IA
- Monitoring des coûts
- Détection des erreurs
- Statistiques par provider/model

---

## 🔒 SÉCURITÉ (Row Level Security)

Toutes les tables sensibles ont RLS activé:

### Politiques principales:
- **profiles**: Lecture publique, modification restreinte
- **themes**: Lecture publique
- **contents**: Lecture publique
- **interactions**: Utilisateur voit/modifie uniquement ses données
- **user_preferences**: Utilisateur voit/modifie uniquement ses données
- **notifications**: Utilisateur voit/modifie uniquement ses notifications
- **notification_settings**: Utilisateur voit/modifie uniquement ses paramètres

---

## ⚡ TRIGGERS ET FONCTIONS

### 1. `update_updated_at_column()`
Déclenché sur UPDATE de:
- profiles
- contents
- user_preferences
- notification_settings

Met automatiquement à jour la colonne `updated_at`.

### 2. `update_user_preferences_from_interactions()`
Déclenché sur INSERT/UPDATE de `interactions` quand `liked = true`.

Logique:
```
Si l'utilisateur like un contenu:
  - Récupérer le theme_id du contenu
  - Si préférence existe: weight = min(weight + 0.1, 2.0)
  - Sinon: créer avec weight = 1.1
```

---

## 📈 VUES

### `user_stats` - Statistiques utilisateur
```sql
SELECT 
  user_id,
  full_name,
  is_premium,
  contents_viewed,      -- Nombre de contenus vus
  contents_liked,       -- Nombre de contenus likés
  contents_shared,      -- Nombre de contenus partagés
  last_interaction_at   -- Dernière interaction
FROM user_stats
WHERE user_id = '...';
```

Utilisée pour afficher les statistiques dans ProfileScreen.

---

## 🔍 REQUÊTES UTILES

### Créer un utilisateur par téléphone
```sql
INSERT INTO profiles (phone_number, last_login_at)
VALUES ('+33612345678', now())
ON CONFLICT (phone_number) 
DO UPDATE SET last_login_at = now()
RETURNING *;
```

### Récupérer les préférences d'un utilisateur
```sql
SELECT t.name, up.weight
FROM user_preferences up
JOIN themes t ON t.id = up.theme_id
WHERE up.user_id = '...'
ORDER BY up.weight DESC;
```

### Contenus non encore envoyés à un utilisateur
```sql
SELECT c.*
FROM contents c
WHERE NOT EXISTS (
  SELECT 1 FROM content_delivery_log cdl
  WHERE cdl.user_id = '...' AND cdl.content_id = c.id
)
ORDER BY c.created_at DESC;
```

### Notifications non lues
```sql
SELECT *
FROM notifications
WHERE user_id = '...' AND read = false
ORDER BY created_at DESC;
```

---

## 🚀 PERFORMANCE

### Index créés:
- `profiles`: email, phone_number, google_id
- `contents`: theme_id, created_at, difficulty_level
- `interactions`: user_id, content_id, (user_id, liked)
- `user_preferences`: user_id, weight
- `notifications`: user_id, (user_id, read), created_at
- `notification_settings`: enabled, (preferred_hour, preferred_minute)
- `content_delivery_log`: user_id, content_id, delivered_at
- `ai_generation_logs`: created_at, provider, status

### Contraintes:
- UNIQUE sur (user_id, content_id) dans content_delivery_log
- CHECK sur difficulty_level (1-3)
- CHECK sur weight (0.0-2.0)
- CHECK sur preferred_hour (0-23)
- CHECK sur preferred_minute (0-59)

---

## 📦 MIGRATION

Pour recréer complètement la base de données:

```bash
# 1. Copier le contenu de supabase_schema_unified.sql
# 2. Aller sur Supabase Dashboard > SQL Editor
# 3. Coller et exécuter

# Vérification:
SELECT COUNT(*) FROM profiles;        -- 0 (vide au départ)
SELECT COUNT(*) FROM themes;          -- 8 (thèmes par défaut)
SELECT COUNT(*) FROM contents;        -- 0 (vide au départ)
```

---

## 🔗 RELATIONS

```
profiles (1) ←→ (N) interactions ←→ (1) contents
    ↓                                      ↓
    (1)                                   (N)
    ↓                                      ↓
user_preferences ←→ themes (1)
    ↓
notification_settings (1:1)
    ↓
notifications (1:N)
    ↓
content_delivery_log (1:N)
```

---

## 📝 NOTES

- Toutes les dates sont en UTC avec timezone
- Les UUID sont générés automatiquement par PostgreSQL
- Les colonnes `updated_at` sont mises à jour automatiquement
- RLS est activé sur toutes les tables sensibles
- Les triggers gèrent l'algorithme de recommandation automatiquement

---

**Dernière mise à jour:** 5 mars 2026  
**Version:** 1.0  
**Fichier source:** `supabase_schema_unified.sql`
