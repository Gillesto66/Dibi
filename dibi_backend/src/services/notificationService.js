import { supabase } from '../config/supabase.js'
import { getDailyContentForUser } from './prefAlgo.js'
import logger from '../utils/logger.js'

/**
 * 📲 NOTIFICATION SERVICE - Gestion des notifications via Supabase Realtime
 * 
 * Utilise Supabase au lieu de Firebase pour les notifications push
 */

/**
 * Envoie une notification à un utilisateur spécifique via Supabase
 */
export async function sendNotificationToUser(userId, content) {
  logger.info(`📲 Envoi notification à user ${userId}`)
  
  try {
    // Insérer une notification dans la table Supabase
    const { error } = await supabase
      .from('notifications')
      .insert({
        user_id: userId,
        title: '🌍 Ton Dibi du jour est arrivé !',
        body: content.summary || content.title,
        content_id: content.id,
        image_url: content.image_url,
        type: 'daily_content',
        read: false
      })

    if (error) {
      logger.error('❌ Erreur envoi notification', { userId, error })
      return { success: false, reason: 'insert_error' }
    }

    logger.info(`✅ Notification envoyée à user ${userId}`)
    return { success: true }

  } catch (error) {
    logger.error('❌ Erreur sendNotificationToUser', { userId, error })
    return { success: false, reason: error.message }
  }
}

/**
 * Envoie les notifications quotidiennes à tous les utilisateurs éligibles
 * Appelé par un cron toutes les 5 minutes
 */
export async function sendDailyNotifications() {
  logger.info('📲 Vérification des notifications à envoyer')

  const now = new Date()
  const currentHour = now.getUTCHours()
  const currentMinute = now.getUTCMinutes()

  try {
    // 1. Récupérer les utilisateurs qui doivent recevoir une notification maintenant
    const { data: users, error } = await supabase
      .from('notification_settings')
      .select('user_id, preferred_hour, preferred_minute, timezone, last_sent_at')
      .eq('enabled', true)

    if (error || !users || users.length === 0) {
      logger.info('⚠️ Aucun utilisateur à notifier')
      return { sent: 0, total: 0 }
    }

    logger.info(`👥 ${users.length} utilisateurs avec notifications activées`)

    let sentCount = 0

    for (const user of users) {
      try {
        // 2. Vérifier si l'utilisateur doit recevoir une notification maintenant
        if (!shouldSendNotificationNow(user, currentHour, currentMinute)) {
          continue
        }

        // 3. Récupérer le contenu personnalisé
        const content = await getDailyContentForUser(user.user_id)

        if (!content) {
          logger.warn(`⚠️ Pas de contenu disponible pour user ${user.user_id}`)
          continue
        }

        // 4. Envoyer la notification
        const result = await sendNotificationToUser(user.user_id, content)

        if (result.success) {
          // 5. Mettre à jour last_sent_at
          await supabase
            .from('notification_settings')
            .update({ last_sent_at: now.toISOString() })
            .eq('user_id', user.user_id)

          sentCount++
        }

      } catch (error) {
        logger.error(`❌ Erreur notification user ${user.user_id}`, { error })
      }
    }

    logger.info(`✨ ${sentCount} notifications envoyées`, { sent: sentCount, total: users.length })

    return { sent: sentCount, total: users.length }

  } catch (error) {
    logger.error('❌ Erreur sendDailyNotifications', { error })
    throw error
  }
}

/**
 * Détermine si une notification doit être envoyée maintenant
 */
function shouldSendNotificationNow(user, currentHour, currentMinute) {
  // Vérifier si déjà envoyé aujourd'hui
  if (user.last_sent_at) {
    const lastSent = new Date(user.last_sent_at)
    const today = new Date()
    if (lastSent.toDateString() === today.toDateString()) {
      return false
    }
  }

  const targetHour = user.preferred_hour
  const targetMinute = user.preferred_minute

  // Fenêtre de 5 minutes
  const hourMatch = currentHour === targetHour
  const minuteMatch = Math.abs(currentMinute - targetMinute) < 5

  return hourMatch && minuteMatch
}

/**
 * Marque une notification comme lue
 */
export async function markNotificationAsRead(notificationId) {
  const { error } = await supabase
    .from('notifications')
    .update({ read: true, read_at: new Date().toISOString() })
    .eq('id', notificationId)

  if (error) {
    logger.error('❌ Erreur markNotificationAsRead', { notificationId, error })
  }
}

/**
 * Récupère les notifications d'un utilisateur
 */
export async function getUserNotifications(userId, limit = 20) {
  const { data, error } = await supabase
    .from('notifications')
    .select('*')
    .eq('user_id', userId)
    .order('created_at', { ascending: false })
    .limit(limit)

  if (error) {
    logger.error('❌ Erreur getUserNotifications', { userId, error })
    return []
  }

  return data
}
