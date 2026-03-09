import cron from 'node-cron'
import { sendDailyNotifications } from '../services/notificationService.js'
import logger from '../utils/logger.js'

/**
 * ⏰ CRON JOB - Envoi des notifications quotidiennes
 * 
 * S'exécute toutes les 5 minutes pour vérifier les utilisateurs à notifier
 * Configurable via NOTIFICATION_CHECK_CRON
 */
export function startNotificationSenderCron() {
  const cronExpression = process.env.NOTIFICATION_CHECK_CRON || '*/5 * * * *'
  
  logger.info(`⏰ Cron Notifications programmé : ${cronExpression}`)
  logger.info(`   Vérification toutes les 5 minutes`)

  cron.schedule(cronExpression, async () => {
    try {
      const result = await sendDailyNotifications()
      
      if (result.sent > 0) {
        logger.info(`📲 ${result.sent} notifications envoyées sur ${result.total} utilisateurs`)
      } else {
        logger.debug(`📲 Aucune notification à envoyer (${result.total} utilisateurs actifs)`)
      }
    } catch (error) {
      logger.error('💥 Erreur envoi notifications', { error })
    }
  })

  logger.info('✅ Cron Notifications démarré')
  
  // En développement, info sur le test
  if (process.env.NODE_ENV !== 'production') {
    logger.info('💡 Pour tester les notifications: npm run test:notifications')
  }
}

