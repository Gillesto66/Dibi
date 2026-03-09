import express from 'express'
import { supabase } from '../config/supabase.js'
import { initializeUserPreferences } from '../services/prefAlgo.js'
import logger from '../utils/logger.js'

const router = express.Router()

/**
 * GET /api/user/profile
 * Récupère le profil complet avec statistiques
 */
router.get('/profile', async (req, res) => {
  try {
    logger.info('📊 GET /api/user/profile')
    logger.info(`📊 User authentifié: ${req.user?.id}`)
    
    const userId = req.user?.id || req.query.userId || req.headers['x-user-id']
    
    if (!userId) {
      logger.warn('⚠️ Aucun userId fourni')
      return res.status(401).json({ error: 'Authentification requise' })
    }
    
    logger.info(`📊 Récupération profil pour: ${userId}`)

    // Essayer d'abord avec la vue user_stats
    let { data, error } = await supabase
      .from('user_stats')
      .select('*')
      .eq('user_id', userId)
      .single()

    // Si la vue n'existe pas ou erreur, construire les stats manuellement
    if (error) {
      logger.warn('⚠️ Vue user_stats non disponible, construction manuelle', { 
        error: error.message,
        code: error.code 
      })
      
      // Récupérer le profil
      const { data: profile, error: profileError } = await supabase
        .from('profiles')
        .select('*')
        .eq('id', userId)
        .single()
      
      if (profileError) {
        logger.error('❌ Erreur récupération profil', { error: profileError })
        return res.status(500).json({ error: 'Erreur récupération profil' })
      }
      
      if (!profile) {
        logger.error('❌ Profil non trouvé')
        return res.status(404).json({ error: 'Profil non trouvé' })
      }
      
      // Compter les interactions
      const { count: viewedCount } = await supabase
        .from('interactions')
        .select('*', { count: 'exact', head: true })
        .eq('user_id', userId)
        .eq('viewed', true)
      
      const { count: likedCount } = await supabase
        .from('interactions')
        .select('*', { count: 'exact', head: true })
        .eq('user_id', userId)
        .eq('liked', true)
      
      const { count: sharedCount } = await supabase
        .from('interactions')
        .select('*', { count: 'exact', head: true })
        .eq('user_id', userId)
        .eq('shared', true)
      
      // Construire l'objet stats
      data = {
        user_id: profile.id,
        full_name: profile.full_name,
        email: profile.email,
        phone_number: profile.phone_number,
        avatar_url: profile.avatar_url,
        is_premium: profile.is_premium || false,
        onboarding_completed: profile.onboarding_completed || false,
        contents_viewed: viewedCount || 0,
        contents_liked: likedCount || 0,
        contents_shared: sharedCount || 0,
        current_streak: 0,
        longest_streak: 0,
        total_read_time: 0
      }
      
      logger.info('✅ Stats construites manuellement', { data })
    } else {
      logger.info('✅ Profil récupéré depuis vue user_stats', { data })
    }
    
    logger.info('📤 Réponse envoyée:', data)
    res.json(data)
  } catch (error) {
    logger.error('❌ Erreur GET /api/user/profile', { error })
    res.status(500).json({ error: error.message })
  }
})

/**
 * PUT /api/user/profile
 * Met à jour le profil
 */
router.put('/profile', async (req, res) => {
  try {
    const userId = req.user.id
    const { full_name, avatar_url } = req.body

    const { data, error } = await supabase
      .from('profiles')
      .update({ full_name, avatar_url, updated_at: new Date().toISOString() })
      .eq('id', userId)
      .select()
      .single()

    if (error) throw error

    res.json(data)
  } catch (error) {
    res.status(500).json({ error: error.message })
  }
})

/**
 * GET /api/user/preferences
 * Récupère les préférences thématiques
 */
router.get('/preferences', async (req, res) => {
  try {
    const userId = req.user.id

    const { data, error } = await supabase
      .from('user_preferences')
      .select('*, themes(name, description)')
      .eq('user_id', userId)

    if (error) throw error

    res.json(data)
  } catch (error) {
    res.status(500).json({ error: error.message })
  }
})

/**
 * PUT /api/user/preferences
 * Met à jour les préférences (onboarding)
 */
router.put('/preferences', async (req, res) => {
  try {
    logger.info('🎨 PUT /api/user/preferences')
    logger.info(`🎨 User authentifié: ${req.user?.id}`)
    logger.info(`🎨 Body reçu:`, req.body)
    
    const userId = req.user?.id || req.query.userId || req.headers['x-user-id']
    const { theme_ids } = req.body

    if (!userId) {
      logger.warn('⚠️ Aucun userId fourni')
      return res.status(401).json({ error: 'Authentification requise' })
    }

    if (!Array.isArray(theme_ids) || theme_ids.length === 0) {
      logger.warn('⚠️ theme_ids invalide')
      return res.status(400).json({ error: 'theme_ids requis' })
    }
    
    logger.info(`🎨 Mise à jour préférences pour: ${userId}`, { theme_ids })

    await initializeUserPreferences(userId, theme_ids)

    // Marquer l'onboarding comme terminé
    await supabase
      .from('profiles')
      .update({ onboarding_completed: true })
      .eq('id', userId)
    
    logger.info('✅ Préférences mises à jour avec succès')
    const response = { success: true }
    logger.info('📤 Réponse envoyée:', response)
    res.json(response)
  } catch (error) {
    logger.error('❌ Erreur PUT /api/user/preferences', { error })
    res.status(500).json({ error: error.message })
  }
})

/**
 * POST /api/user/premium
 * Active le statut premium
 */
router.post('/premium', async (req, res) => {
  try {
    const userId = req.user.id
    // TODO: Vérifier le paiement (webhook Stripe ou IAP Google)

    const { error } = await supabase
      .from('profiles')
      .update({ is_premium: true, updated_at: new Date().toISOString() })
      .eq('id', userId)

    if (error) throw error

    res.json({ success: true, is_premium: true })
  } catch (error) {
    res.status(500).json({ error: error.message })
  }
})

export default router
