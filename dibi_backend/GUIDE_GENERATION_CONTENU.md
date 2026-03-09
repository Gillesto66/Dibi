# 🤖 Guide de Génération de Contenu - Dibi Backend

## Vue d'ensemble

Le système Dibi génère automatiquement du contenu éducatif sur l'Afrique de l'Ouest en utilisant **Gemini AI** (ou OpenAI en fallback).

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    FLUX DE CONTENU                          │
└─────────────────────────────────────────────────────────────┘

1. GÉNÉRATION (Nuit - 2h UTC)
   ├─ Cron Job déclenche smartFetcher.js
   ├─ Pour chaque thème (Histoire, Culture, etc.)
   │  └─ Gemini génère 1-2 contenus
   └─ Stockage dans table 'contents'

2. PERSONNALISATION (À la demande)
   ├─ User ouvre l'app
   ├─ prefAlgo.js calcule le meilleur contenu
   │  ├─ Basé sur préférences (theme_ids)
   │  ├─ Historique d'interactions (likes)
   │  └─ Fraîcheur du contenu
   └─ Retour du contenu le plus pertinent

3. NOTIFICATION (Heure choisie)
   ├─ Cron vérifie toutes les 5 min
   ├─ Pour chaque user à l'heure configurée
   │  ├─ Récupère contenu personnalisé
   │  └─ Envoie notification Supabase
   └─ User reçoit notification push
```

## Configuration

### Variables d'environnement (.env)

```env
# IA Provider
AI_PROVIDER=gemini
GEMINI_API_KEY=votre_clé_gemini

# Cron Jobs
CONTENT_GENERATION_CRON=0 2 * * *      # 2h du matin UTC
NOTIFICATION_CHECK_CRON=*/5 * * * *    # Toutes les 5 minutes
```

## Utilisation

### 1. Générer du contenu manuellement

**Via API** (pour tester):
```bash
curl -X POST http://localhost:3000/api/content/generate \
  -H "Authorization: Bearer YOUR_TOKEN"
```

**Via code**:
```javascript
import { generateDailyContent } from './services/smartFetcher.js'

const result = await generateDailyContent()
console.log(`${result.generated} contenus générés`)
```

### 2. Tester Gemini

```bash
npm run test:gemini
```

### 3. Activer les cron jobs

Les cron jobs démarrent automatiquement en production:

```javascript
// src/index.js
if (process.env.NODE_ENV === 'production') {
  startContentGeneratorCron()  // Génération nocturne
  startNotificationSenderCron() // Notifications
}
```

## Tables Supabase

### `themes`
```sql
- id: integer
- name: text (Histoire, Culture, etc.)
- description: text
```

### `contents`
```sql
- id: uuid
- theme_id: integer
- title: text
- body: text (contenu complet)
- summary: text (résumé court)
- source: text
- difficulty_level: integer (1-3)
- estimated_read_time: integer (minutes)
- created_at: timestamp
```

### `user_preferences`
```sql
- user_id: uuid
- theme_id: integer
- weight: float (1.0 = neutre, 2.0 = favorisé)
```

### `notification_settings`
```sql
- user_id: uuid
- enabled: boolean
- preferred_hour: integer (0-23)
- preferred_minute: integer (0-59)
- timezone: text
- last_sent_at: timestamp
```

## Algorithme de Scoring

Le contenu est sélectionné selon un score calculé:

```
Score = (ThemeWeight × 10) + FreshnessBonus + InteractionBonus

Où:
- ThemeWeight: Préférence user (0.5 à 2.0)
- FreshnessBonus: 10 points pour contenu du jour, décroît avec l'âge
- InteractionBonus: Basé sur les likes passés du même thème
```

## Prompt Gemini

Le prompt utilisé pour générer du contenu:

```
Génère un contenu éducatif sur l'Afrique de l'Ouest.

Thème: {THEME}

Format JSON:
{
  "title": "Titre accrocheur",
  "summary": "Résumé en 2-3 phrases",
  "body": "Contenu complet (300-500 mots)",
  "source": "Source ou référence",
  "difficulty_level": 1-3,
  "estimated_read_time": 3-5
}

Critères:
- Précis historiquement
- Engageant et accessible
- Focus sur Afrique de l'Ouest
- Ton éducatif mais pas ennuyeux
```

## Dépannage

### Pas de contenu généré

1. Vérifier la clé Gemini:
```bash
npm run test:gemini
```

2. Générer manuellement:
```bash
curl -X POST http://localhost:3000/api/content/generate
```

3. Vérifier les logs:
```bash
# Logs de génération
grep "Smart Fetcher" logs/combined.log

# Logs Gemini
grep "Gemini" logs/combined.log
```

### Notifications non envoyées

1. Vérifier les settings user:
```sql
SELECT * FROM notification_settings WHERE user_id = 'USER_ID';
```

2. Vérifier le cron:
```bash
# Logs de notifications
grep "Notification" logs/combined.log
```

3. Tester manuellement:
```javascript
import { sendDailyNotifications } from './services/notificationService.js'
await sendDailyNotifications()
```

## Développement

### Ajouter un nouveau thème

```sql
INSERT INTO themes (name, description) VALUES
('Musique', 'Musique traditionnelle et moderne d''Afrique de l''Ouest');
```

### Modifier le prompt Gemini

Éditer `src/config/gemini.js`:

```javascript
export const CONTENT_GENERATION_PROMPT = `
Votre nouveau prompt ici...
`
```

### Ajuster l'algorithme de scoring

Éditer `src/services/prefAlgo.js` fonction `calculateContentScore()`.

## Production

### Checklist avant déploiement

- [ ] `GEMINI_API_KEY` configurée
- [ ] `NODE_ENV=production`
- [ ] Cron jobs activés
- [ ] Au moins 3 thèmes créés
- [ ] Contenu initial généré
- [ ] Notifications testées

### Monitoring

Surveiller:
- Table `ai_generation_logs` pour les stats de génération
- Table `notifications` pour les envois
- Logs Winston pour les erreurs

## Support

Pour toute question sur la génération de contenu:
1. Consulter les logs: `logs/combined.log`
2. Tester Gemini: `npm run test:gemini`
3. Vérifier la base de données Supabase
