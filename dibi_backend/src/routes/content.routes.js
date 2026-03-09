import express from 'express'
import { supabase } from '../config/supabase.js'
import { getDailyContentForUser } from '../services/prefAlgo.js'
import { generateShareImage } from '../services/mediaGenerator.js'
import logger from '../utils/logger.js'

const router = express.Router()

/**
 * GET /api/content/daily
 * Récupère le contenu du jour personnalisé
 */
router.get('/daily', async (req, res) => {
  try {
    logger.info('📰 GET /api/content/daily')
    logger.info(`📰 User authentifié: ${req.user?.id}`)
    
    const userId = req.user?.id || req.query.userId || req.headers['x-user-id']
    
    if (!userId) {
      logger.warn('⚠️ Aucun userId fourni, retour contenu aléatoire')
      // Retourner un contenu aléatoire si pas d'userId
      const { data, error } = await supabase
        .from('contents')
        .select('*, themes(id, name, description)')
        .order('created_at', { ascending: false })
        .limit(1)
        .single()
      
      if (error) {
        logger.error('❌ Erreur récupération contenu aléatoire', { error })
        return res.status(404).json({ error: 'Aucun contenu disponible' })
      }
      
      logger.info('✅ Contenu aléatoire retourné', { data })
      logger.info('📤 Réponse envoyée:', data)
      return res.json(data)
    }
    
    logger.info(`📰 Récupération contenu quotidien pour: ${userId}`)
    let content = await getDailyContentForUser(userId)

    // Si aucun contenu personnalisé, retourner le plus récent
    if (!content) {
      logger.warn('⚠️ Aucun contenu personnalisé, retour du plus récent')
      const { data, error } = await supabase
        .from('contents')
        .select('*, themes(id, name, description)')
        .order('created_at', { ascending: false })
        .limit(1)
        .single()
      
      if (error || !data) {
        logger.error('❌ Aucun contenu disponible dans la base')
        return res.status(404).json({ 
          error: 'Aucun contenu disponible',
          message: 'Veuillez créer du contenu dans la base de données'
        })
      }
      
      content = data
    }

    logger.info('✅ Contenu quotidien récupéré avec succès', { content })
    logger.info('📤 Réponse envoyée:', content)
    res.json(content)
  } catch (error) {
    logger.error('❌ Erreur GET /api/content/daily', { error })
    res.status(500).json({ error: error.message })
  }
})

/**
 * GET /api/content/:id
 * Récupère un contenu spécifique
 */
router.get('/:id', async (req, res) => {
  try {
    const { data, error } = await supabase
      .from('contents')
      .select('*, themes(name, description)')
      .eq('id', req.params.id)
      .single()

    if (error) throw error

    res.json(data)
  } catch (error) {
    res.status(404).json({ error: 'Contenu non trouvé' })
  }
})

/**
 * POST /api/content/:id/interact
 * Enregistre une interaction (like/dislike/share)
 */
router.post('/:id/interact', async (req, res) => {
  try {
    const userId = req.user.id
    const contentId = req.params.id
    const { liked, shared } = req.body

    const { error } = await supabase
      .from('interactions')
      .upsert({
        user_id: userId,
        content_id: contentId,
        liked,
        shared: shared || false,
        viewed: true
      })

    if (error) throw error

    res.json({ success: true })
  } catch (error) {
    res.status(500).json({ error: error.message })
  }
})

/**
 * GET /api/content/history
 * Historique des contenus vus
 */
router.get('/history', async (req, res) => {
  try {
    const userId = req.user.id
    const { data, error } = await supabase
      .from('interactions')
      .select('content_id, liked, created_at, contents(*)')
      .eq('user_id', userId)
      .order('created_at', { ascending: false })
      .limit(50)

    if (error) throw error

    res.json(data)
  } catch (error) {
    res.status(500).json({ error: error.message })
  }
})

/**
 * POST /api/content/:id/share-image
 * Génère une image de partage
 */
router.post('/:id/share-image', async (req, res) => {
  try {
    const imageUrl = await generateShareImage(req.params.id)
    res.json({ imageUrl })
  } catch (error) {
    res.status(500).json({ error: error.message })
  }
})

/**
 * POST /api/content/generate
 * Génère du contenu manuellement (admin ou dev)
 */
router.post('/generate', async (req, res) => {
  try {
    logger.info('🤖 POST /api/content/generate - Génération manuelle')
    
    const { generateDailyContent } = await import('../services/smartFetcher.js')
    
    logger.info('🚀 Démarrage génération de contenu...')
    const result = await generateDailyContent()
    
    logger.info('✅ Génération terminée', { result })
    res.json({
      success: true,
      message: `${result.generated} contenus générés`,
      ...result
    })
  } catch (error) {
    logger.error('❌ Erreur génération contenu', { error })
    res.status(500).json({ 
      success: false,
      error: error.message 
    })
  }
})

export default router
