# ⏰ Guide des Cron Jobs - Dibi Backend

## Vue d'ensemble

Dibi utilise 2 cron jobs pour automatiser:
1. **Génération de contenu** (Smart Fetcher)
2. **Envoi de notifications** (Notification Sender)

## Configuration

### Activer/Désactiver les crons

Dans `.env`:
```env
ENABLE_CRONS=true   # true = activé, false = désactivé
```

### Horaires par défaut

```env
# Génération de contenu: 2h du matin UTC
CONTENT_GENERATION_CRON=0 2 * * *

# Notifications: toutes les 5 minutes
NOTIFICATION_CHECK_CRON=*/5 * * * *
```

## Expressions Cron

Format: `minute heure jour mois jour_semaine`

### Exemples courants

```bash
# Développement (tests fréquents)
*/1 * * * *      # Chaque minute
*/2 * * * *      # Toutes les 2 minutes
*/5 * * * *      # Toutes les 5 minutes

# Production
0 2 * * *        # Tous les jours à 2h
0 9 * * *        # Tous les jours à 9h
0 */6 * * *      # Toutes les 6 heures
0 9,18 * * *     # À 9h et 18h
```

### Outil de test

Testez vos expressions sur: https://crontab.guru/

## Cron 1: Génération de contenu

### Fonctionnement

1. Se déclenche selon `CONTENT_GENERATION_CRON`
2. Appelle `generateDailyContent()` dans `smartFetcher.js`
3. Pour chaque thème:
   - Génère 1-2 contenus via Gemini AI
   - Stocke dans table `contents`
4. Log les statistiques dans `ai_generation_logs`

### Configuration pour tests

Pour tester **toutes les 2 minutes**:
```env
CONTENT_GENERATION_CRON=*/2 * * * *
```

Pour tester **une fois par heure**:
```env
CONTENT_GENERATION_CRON=0 * * * *
```

### Test manuel (sans attendre le cron)

```bash
# Via API
curl -X POST http://localhost:3000/api/content/generate \
  -H "Authorization: Bearer YOUR_TOKEN"

# Via script
npm run test:fetcher
```

### Logs

```bash
# Voir les logs de génération
grep "Smart Fetcher" logs/combined.log

# Suivre en temps réel
tail -f logs/combined.log | grep "Smart Fetcher"
```

## Cron 2: Notifications

### Fonctionnement

1. Se déclenche selon `NOTIFICATION_CHECK_CRON` (toutes les 5 min)
2. Appelle `sendDailyNotifications()` dans `notificationService.js`
3. Pour chaque utilisateur:
   - Vérifie si heure actuelle = heure configurée (±5 min)
   - Si oui et pas déjà envoyé aujourd'hui:
     - Récupère contenu personnalisé
     - Envoie notification Supabase
     - Met à jour `last_sent_at`

### Configuration pour tests

Pour tester **chaque minute**:
```env
NOTIFICATION_CHECK_CRON=*/1 * * * *
```

### Test manuel

```bash
npm run test:notifications
```

### Logs

```bash
# Voir les logs de notifications
grep "Notification" logs/combined.log

# Suivre en temps réel
tail -f logs/combined.log | grep "📲"
```

## Scénarios de test

### Scénario 1: Tester la génération immédiatement

1. Modifier `.env`:
```env
CONTENT_GENERATION_CRON=*/2 * * * *
```

2. Redémarrer le backend:
```bash
npm run dev
```

3. Attendre 2 minutes, vérifier les logs:
```bash
tail -f logs/combined.log
```

4. Vérifier dans Supabase:
```sql
SELECT * FROM contents ORDER BY created_at DESC LIMIT 10;
```

### Scénario 2: Tester les notifications

1. Créer un utilisateur de test avec notification activée:
```sql
-- Insérer dans notification_settings
INSERT INTO notification_settings (user_id, enabled, preferred_hour, preferred_minute)
VALUES ('USER_ID', true, 14, 30);  -- 14h30 UTC
```

2. Modifier l'heure pour qu'elle corresponde à maintenant:
```sql
UPDATE notification_settings 
SET preferred_hour = EXTRACT(HOUR FROM NOW()),
    preferred_minute = EXTRACT(MINUTE FROM NOW())
WHERE user_id = 'USER_ID';
```

3. Attendre 5 minutes (ou 1 minute si cron modifié)

4. Vérifier les notifications envoyées:
```sql
SELECT * FROM notifications WHERE user_id = 'USER_ID' ORDER BY created_at DESC;
```

### Scénario 3: Production (horaires normaux)

```env
# Génération: 2h du matin
CONTENT_GENERATION_CRON=0 2 * * *

# Notifications: toutes les 5 minutes
NOTIFICATION_CHECK_CRON=*/5 * * * *
```

## Monitoring

### Vérifier que les crons tournent

Au démarrage du backend, vous devriez voir:
```
⏰ Cron Smart Fetcher programmé : */2 * * * *
   Prochaine exécution : Toutes les 2 minutes
✅ Cron Smart Fetcher démarré
⏰ Cron Notifications programmé : */5 * * * *
   Vérification toutes les 5 minutes
✅ Cron Notifications démarré
```

### Logs de génération

```
🌙 Démarrage génération nocturne de contenu...
🚀 Smart Fetcher démarré
📚 5 thèmes trouvés
✅ Contenu généré pour "Histoire": L'Empire du Mali
✅ Contenu généré pour "Culture": Le Kente
✨ Smart Fetcher terminé : 8 contenus générés en 45000ms
```

### Logs de notifications

```
📲 Vérification des notifications à envoyer
👥 12 utilisateurs avec notifications activées
📲 3 notifications envoyées sur 12 utilisateurs
```

## Dépannage

### Les crons ne démarrent pas

Vérifier:
```bash
# .env
ENABLE_CRONS=true

# Logs au démarrage
grep "Cron" logs/combined.log
```

### Génération ne produit rien

1. Tester Gemini:
```bash
npm run test:gemini
```

2. Vérifier la clé API:
```bash
echo $GEMINI_API_KEY
```

3. Tester manuellement:
```bash
curl -X POST http://localhost:3000/api/content/generate
```

### Notifications non envoyées

1. Vérifier les settings:
```sql
SELECT * FROM notification_settings WHERE enabled = true;
```

2. Vérifier l'heure:
```sql
SELECT 
  user_id,
  preferred_hour,
  preferred_minute,
  EXTRACT(HOUR FROM NOW()) as current_hour,
  EXTRACT(MINUTE FROM NOW()) as current_minute
FROM notification_settings;
```

3. Tester manuellement:
```bash
npm run test:notifications
```

## Désactiver temporairement

Pour désactiver les crons sans arrêter le backend:

```env
ENABLE_CRONS=false
```

Puis redémarrer:
```bash
npm run dev
```

## Production

En production, utiliser les horaires par défaut:

```env
ENABLE_CRONS=true
CONTENT_GENERATION_CRON=0 2 * * *      # 2h du matin
NOTIFICATION_CHECK_CRON=*/5 * * * *    # Toutes les 5 min
```

Et monitorer avec:
- Logs Winston
- Table `ai_generation_logs`
- Table `notifications`
- Alertes (TODO: Slack/Email)
