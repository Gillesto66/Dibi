# 🏗️ ARCHITECTURE BACKEND DIBI

## 📁 Structure de dossiers

```
dibi_backend/
├── src/
│   ├── config/
│   │   ├── supabase.js          # Client Supabase
│   │   ├── redis.js             # Client Redis
│   │   ├── firebase.js          # Admin SDK Firebase
│   │   └── openai.js            # Client OpenAI/Gemini
│   ├── middleware/
│   │   ├── auth.js              # Vérification JWT Supabase
│   │   ├── rateLimit.js         # Rate limiting avec Redis
│   │   └── errorHandler.js      # Gestion centralisée des erreurs
│   ├── routes/
│   │   ├── auth.routes.js       # Google OAuth callback
│   │   ├── content.routes.js    # CRUD contenus
│   │   ├── user.routes.js       # Profil, préférences, stats
│   │   ├── notification.routes.js # FCM tokens, settings
│   │   └── admin.routes.js      # Trigger manuel Smart Fetcher
│   ├── services/
│   │   ├── smartFetcher.js      # Génération IA nocturne
│   │   ├── prefAlgo.js          # Algorithme de scoring
│   │   ├── mediaGenerator.js    # Génération d'images Canvas
│   │   ├── notificationService.js # Envoi push FCM
│   │   └── authService.js       # Logique Google Auth
│   ├── jobs/
│   │   ├── contentGenerator.cron.js  # Cron Smart Fetcher
│   │   └── notificationSender.cron.js # Cron notifications
│   ├── utils/
│   │   ├── logger.js            # Winston logger
│   │   └── validators.js        # Validation Joi/Zod
│   └── index.js                 # Point d'entrée
├── .env
├── package.json
└── README.md
```

## 🛣️ Routes API

### Auth Routes (`/api/auth`)
- `POST /api/auth/google` - Callback Google OAuth, crée/met à jour le profil
- `POST /api/auth/refresh` - Refresh token JWT
- `GET /api/auth/me` - Récupère le profil utilisateur connecté

### Content Routes (`/api/content`)
- `GET /api/content/daily` - Contenu du jour personnalisé (Pref-Algo)
- `GET /api/content/:id` - Détail d'un contenu
- `POST /api/content/:id/interact` - Like/Dislike/Share
- `GET /api/content/history` - Historique des contenus vus

### User Routes (`/api/user`)
- `GET /api/user/profile` - Profil complet + stats
- `PUT /api/user/profile` - Mise à jour profil
- `GET /api/user/preferences` - Préférences thématiques
- `PUT /api/user/preferences` - Mise à jour préférences (onboarding)
- `POST /api/user/premium` - Activer premium (webhook Stripe/IAP)

### Notification Routes (`/api/notifications`)
- `POST /api/notifications/token` - Enregistrer token FCM
- `GET /api/notifications/settings` - Paramètres notification
- `PUT /api/notifications/settings` - Modifier heure/timezone
- `DELETE /api/notifications/token` - Supprimer token (logout)

### Admin Routes (`/api/admin`) - Protégé par clé API
- `POST /api/admin/generate-content` - Trigger manuel Smart Fetcher
- `GET /api/admin/stats` - Statistiques globales
- `POST /api/admin/send-notification` - Test notification

## 🔐 Middleware

### Auth Middleware
```javascript
// Vérifie le JWT Supabase dans le header Authorization
async function authMiddleware(req, res, next) {
  const token = req.headers.authorization?.split(' ')[1];
  const { data: { user }, error } = await supabase.auth.getUser(token);
  if (error) return res.status(401).json({ error: 'Unauthorized' });
  req.user = user;
  next();
}
```

### Rate Limit Middleware
```javascript
// Limite les appels API par utilisateur (Redis)
async function rateLimitMiddleware(req, res, next) {
  const key = `ratelimit:${req.user.id}`;
  const count = await redis.incr(key);
  if (count === 1) await redis.expire(key, 60); // 1 minute
  if (count > 100) return res.status(429).json({ error: 'Too many requests' });
  next();
}
```

## 📦 Dépendances nécessaires

```json
{
  "dependencies": {
    "express": "^4.18.2",
    "@supabase/supabase-js": "^2.39.0",
    "redis": "^4.6.12",
    "firebase-admin": "^12.0.0",
    "openai": "^4.28.0",
    "@google/generative-ai": "^0.2.1",
    "canvas": "^2.11.2",
    "node-cron": "^3.0.3",
    "cors": "^2.8.5",
    "dotenv": "^16.4.1",
    "helmet": "^7.1.0",
    "winston": "^3.11.0",
    "joi": "^17.12.0"
  },
  "devDependencies": {
    "nodemon": "^3.0.3"
  }
}
```

## 🔑 Variables d'environnement (.env)

```env
# Supabase
SUPABASE_URL=https://xxx.supabase.co
SUPABASE_SERVICE_ROLE_KEY=xxx
SUPABASE_ANON_KEY=xxx

# Redis
REDIS_URL=redis://localhost:6379

# Firebase
FIREBASE_PROJECT_ID=dibi-app
FIREBASE_PRIVATE_KEY=xxx
FIREBASE_CLIENT_EMAIL=xxx

# OpenAI
OPENAI_API_KEY=sk-xxx
OPENAI_MODEL=gpt-4o

# Gemini (alternative)
GEMINI_API_KEY=xxx

# Google OAuth
GOOGLE_CLIENT_ID=xxx.apps.googleusercontent.com
GOOGLE_CLIENT_SECRET=xxx

# App
PORT=3000
NODE_ENV=production
ADMIN_API_KEY=xxx

# Cron
CONTENT_GENERATION_CRON=0 2 * * * # 2h du matin
NOTIFICATION_CHECK_CRON=*/5 * * * * # Toutes les 5 minutes
```
