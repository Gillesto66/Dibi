import cron from 'node-cron'
import { generateDailyContent } from '../services/smartFetcher.js'
import logger from '../utils/logger.js'

/**
 * ⏰ CRON JOB - Génération automatique de contenu
 * 
 * S'exécute chaque nuit à 2h du matin (UTC) par défaut
 * Configurable via CONTENT_GENERATION_CRON
 */
export function startContentGeneratorCron() {
  const cronExpression = process.env.CONTENT_GENERATION_CRON || '0 2 * * *'
  
  logger.info(`⏰ Cron Smart Fetcher programmé : ${cronExpression}`)
  logger.info(`   Prochaine exécution : ${getNextCronTime(cronExpression)}`)

  cron.schedule(cronExpression, async () => {
    logger.info('🌙 Démarrage génération nocturne de contenu...')
    
    try {
      const result = await generateDailyContent()
      logger.info(`✅ Génération terminée : ${result.generated} contenus créés`, {
        generated: result.generated,
        errors: result.errors,
        duration: result.duration
      })
    } catch (error) {
      logger.error('💥 Erreur génération nocturne', { error })
      // TODO: Envoyer une alerte (email, Slack, etc.)
    }
  })

  logger.info('✅ Cron Smart Fetcher démarré')
  
  // En développement, proposer de générer immédiatement
  if (process.env.NODE_ENV !== 'production') {
    logger.info('💡 Pour générer du contenu maintenant: POST /api/content/generate')
  }
}

/**
 * Calcule la prochaine exécution du cron
 */
function getNextCronTime(cronExpression) {
  try {
    const parts = cronExpression.split(' ')
    if (parts.length >= 2) {
      const minute = parts[0]
      const hour = parts[1]
      
      if (minute === '*/5') {
        return 'Toutes les 5 minutes'
      }
      
      if (minute === '*') {
        return 'Chaque minute'
      }
      
      return `Tous les jours à ${hour}:${minute.padStart(2, '0')} UTC`
    }
  } catch (e) {
    // Ignore
  }
  return 'Voir expression cron'
}

