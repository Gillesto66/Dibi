import express from 'express'
import { supabase } from '../config/supabase.js'
import { getUserNotifications, markNotificationAsRead } from '../services/notificationService.js'
import logger from '../utils/logger.js'

const router = express.Router()

/**
 * GET /api/notifications
 * Récupère les notifications de l'utilisateur
 */
router.get('/', async (req, res) => {
  try {
    const userId = req.user.id
    const limit = parseInt(req.query.limit) || 20

    logger.info(`📱 Récupération notifications pour user ${userId}`)

    const notifications = await getUserNotifications(userId, limit)

    res.json(notifications)
  } catch (error) {
    logger.error('❌ Erreur GET /notifications', { error })
    res.status(500).json({ error: error.message })
  }
})

/**
 * PUT /api/notifications/:id/read
 * Marque une notification comme lue
 */
router.put('/:id/read', async (req, res) => {
  try {
    const userId = req.user.id
    const notificationId = req.params.id

    logger.info(`📱 Marquage notification ${notificationId} comme lue`)

    // Vérifier que la notification appartient à l'utilisateur
    const { data: notification, error: fetchError } = await supabase
      .from('notifications')
      .select('user_id')
      .eq('id', notificationId)
      .single()

    if (fetchError || !notification) {
      return res.status(404).json({ error: 'Notification non trouvée' })
    }

    if (notification.user_id !== userId) {
      return res.status(403).json({ error: 'Accès non autorisé' })
    }

    await markNotificationAsRead(notificationId)

    res.json({ success: true })
  } catch (error) {
    logger.error('❌ Erreur PUT /notifications/:id/read', { error })
    res.status(500).json({ error: error.message })
  }
})

/**
 * GET /api/notifications/settings
 * Récupère les paramètres de notification
 */
router.get('/settings', async (req, res) => {
  try {
    const userId = req.user.id

    logger.info(`⚙️ Récupération paramètres notifications pour user ${userId}`)

    const { data, error } = await supabase
      .from('notification_settings')
      .select('*')
      .eq('user_id', userId)
      .single()

    if (error && error.code !== 'PGRST116') {
      throw error
    }

    // Si pas de settings, créer par défaut
    if (!data) {
      const { data: newSettings, error: insertError } = await supabase
        .from('notification_settings')
        .insert({
          user_id: userId,
          enabled: true,
          preferred_hour: 9,
          preferred_minute: 0,
          timezone: 'UTC'
        })
        .select()
        .single()

      if (insertError) throw insertError
      
      logger.info(`✅ Paramètres notifications créés pour user ${userId}`)
      return res.json(newSettings)
    }

    res.json(data)
  } catch (error) {
    logger.error('❌ Erreur GET /notifications/settings', { error })
    res.status(500).json({ error: error.message })
  }
})

/**
 * PUT /api/notifications/settings
 * Met à jour les paramètres de notification
 */
router.put('/settings', async (req, res) => {
  try {
    logger.info('🔔 PUT /api/notifications/settings')
    logger.info(`🔔 User authentifié: ${req.user?.id}`)
    logger.info(`🔔 Body reçu:`, req.body)
    
    const userId = req.user?.id || req.query.userId || req.headers['x-user-id']
    const { enabled, preferred_hour, preferred_minute, timezone, userId: bodyUserId } = req.body
    
    // Utiliser userId du body si fourni (pour l'onboarding)
    const finalUserId = bodyUserId || userId

    if (!finalUserId) {
      logger.warn('⚠️ Aucun userId fourni')
      return res.status(401).json({ error: 'Authentification requise' })
    }

    logger.info(`⚙️ Mise à jour paramètres notifications pour user ${finalUserId}`, {
      enabled,
      preferred_hour,
      preferred_minute,
      timezone
    })

    // Validation
    if (preferred_hour !== undefined && (preferred_hour < 0 || preferred_hour > 23)) {
      return res.status(400).json({ error: 'preferred_hour doit être entre 0 et 23' })
    }

    if (preferred_minute !== undefined && (preferred_minute < 0 || preferred_minute > 59)) {
      return res.status(400).json({ error: 'preferred_minute doit être entre 0 et 59' })
    }

    const { data, error } = await supabase
      .from('notification_settings')
      .upsert({
        user_id: finalUserId,
        enabled: enabled !== undefined ? enabled : true,
        preferred_hour: preferred_hour !== undefined ? preferred_hour : 9,
        preferred_minute: preferred_minute !== undefined ? preferred_minute : 0,
        timezone: timezone || 'UTC',
        updated_at: new Date().toISOString()
      })
      .select()
      .single()

    if (error) {
      logger.error('❌ Erreur upsert notification_settings', { error })
      return res.status(500).json({ error: error.message })
    }

    logger.info(`✅ Paramètres notifications mis à jour pour user ${finalUserId}`)
    logger.info('📤 Réponse envoyée:', data)

    res.json(data)
  } catch (error) {
    logger.error('❌ Erreur PUT /notifications/settings', { error })
    res.status(500).json({ error: error.message })
  }
})

/**
 * DELETE /api/notifications/:id
 * Supprime une notification
 */
router.delete('/:id', async (req, res) => {
  try {
    const userId = req.user.id
    const notificationId = req.params.id

    logger.info(`🗑️ Suppression notification ${notificationId}`)

    // Vérifier que la notification appartient à l'utilisateur
    const { data: notification, error: fetchError } = await supabase
      .from('notifications')
      .select('user_id')
      .eq('id', notificationId)
      .single()

    if (fetchError || !notification) {
      return res.status(404).json({ error: 'Notification non trouvée' })
    }

    if (notification.user_id !== userId) {
      return res.status(403).json({ error: 'Accès non autorisé' })
    }

    const { error } = await supabase
      .from('notifications')
      .delete()
      .eq('id', notificationId)

    if (error) throw error

    logger.info(`✅ Notification ${notificationId} supprimée`)

    res.json({ success: true })
  } catch (error) {
    logger.error('❌ Erreur DELETE /notifications/:id', { error })
    res.status(500).json({ error: error.message })
  }
})

export default router
