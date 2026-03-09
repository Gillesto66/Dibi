import express from 'express'
import cors from 'cors'
import helmet from 'helmet'
import dotenv from 'dotenv'
import { supabase } from './config/supabase.js'
import redis from './config/redis.js'
import logger from './utils/logger.js'

// Routes
import contentRoutes from './routes/content.routes.js'
import userRoutes from './routes/user.routes.js'
import notificationRoutes from './routes/notification.routes.js'
import authRoutes from './routes/auth.routes.js'

// Cron jobs
import { startContentGeneratorCron } from './jobs/contentGenerator.cron.js'
import { startNotificationSenderCron } from './jobs/notificationSender.cron.js'

dotenv.config()

const app = express()

// Middleware
app.use(helmet())
app.use(cors())
app.use(express.json())

// Logger middleware
app.use((req, res, next) => {
  logger.info(`${req.method} ${req.path}`, {
    ip: req.ip,
    userAgent: req.get('user-agent')
  })
  next()
})

// Stockage des sessions en mémoire (en production, utiliser Redis)
const activeSessions = new Map()

// Auth middleware
async function authMiddleware(req, res, next) {
  const token = req.headers.authorization?.split(' ')[1]
  
  if (!token) {
    logger.warn('❌ Tentative accès sans token', { path: req.path, ip: req.ip })
    return res.status(401).json({ error: 'Token manquant' })
  }

  // Vérifier si c'est un token de session simple
  const sessionUserId = activeSessions.get(token)
  
  if (sessionUserId) {
    // Token valide, récupérer l'utilisateur
    const { data: profile, error } = await supabase
      .from('profiles')
      .select('*')
      .eq('id', sessionUserId)
      .single()
    
    if (error || !profile) {
      logger.warn('❌ Utilisateur non trouvé pour token', { error, ip: req.ip })
      activeSessions.delete(token) // Nettoyer le token invalide
      return res.status(401).json({ error: 'Session invalide' })
    }
    
    req.user = { id: profile.id, ...profile }
    logger.debug(`✅ User authentifié via session: ${profile.id}`)
    return next()
  }
  
  // Sinon, essayer comme token Supabase (pour Google Auth)
  const { data: { user }, error } = await supabase.auth.getUser(token)
  
  if (error || !user) {
    logger.warn('❌ Token invalide', { error, ip: req.ip })
    return res.status(401).json({ error: 'Token invalide' })
  }

  req.user = user
  logger.debug(`✅ User authentifié via Supabase: ${user.id}`)
  next()
}

// Exporter activeSessions pour l'utiliser dans auth.routes.js
export { activeSessions }

// Routes publiques
app.get('/health', (req, res) => {
  res.json({ 
    status: 'Dibi backend running',
    timestamp: new Date().toISOString()
  })
})

// Routes d'authentification (publiques)
app.use('/api/auth', authRoutes)

app.get('/api/themes', async (req, res) => {
  try {
    logger.info('📚 Récupération des thèmes')
    const { data, error } = await supabase
      .from('themes')
      .select('*')
      .order('name')

    if (error) {
      logger.error('❌ Erreur récupération thèmes', { error })
      return res.status(500).json({ error: error.message })
    }
    
    logger.info(`✅ ${data.length} thèmes récupérés`)
    res.json(data)
  } catch (error) {
    logger.error('❌ Erreur /api/themes', { error })
    res.status(500).json({ error: error.message })
  }
})

// Routes protégées
app.use('/api/content', authMiddleware, contentRoutes)
app.use('/api/user', authMiddleware, userRoutes)
app.use('/api/notifications', authMiddleware, notificationRoutes)

// Gestion des erreurs
app.use((err, req, res, next) => {
  logger.error('💥 Erreur non gérée', { 
    error: err,
    path: req.path,
    method: req.method
  })
  res.status(500).json({ error: 'Erreur serveur interne' })
})

// Démarrage du serveur
const PORT = process.env.PORT || 3000

app.listen(PORT, () => {
  logger.info(`🚀 Backend Dibi démarré sur le port ${PORT}`)
  logger.info(`🌍 Environnement: ${process.env.NODE_ENV || 'development'}`)
  
  // Démarrer les cron jobs (en dev et prod)
  const enableCrons = process.env.ENABLE_CRONS !== 'false'
  
  if (enableCrons) {
    logger.info('⏰ Démarrage des cron jobs...')
    startContentGeneratorCron()
    startNotificationSenderCron()
    logger.info('✅ Cron jobs démarrés')
  } else {
    logger.warn('⚠️ Cron jobs désactivés (ENABLE_CRONS=false)')
  }
})

// Graceful shutdown
process.on('SIGTERM', async () => {
  logger.info('🛑 Arrêt du serveur...')
  await redis.quit()
  process.exit(0)
})