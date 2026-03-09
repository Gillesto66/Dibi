import { supabase } from '../config/supabase.js'
import redis from '../config/redis.js'

/**
 * 🎯 PREF-ALGO - Algorithme de scoring personnalisé
 * 
 * Calcule un score pour chaque contenu basé sur :
 * - Les préférences thématiques de l'utilisateur (poids)
 * - L'historique d'interactions (likes/dislikes)
 * - La fraîcheur du contenu
 * - La diversité (éviter de montrer toujours le même thème)
 */

const CACHE_TTL = 3600 // 1 heure

/**
 * Récupère le contenu du jour personnalisé pour un utilisateur
 */
export async function getDailyContentForUser(userId) {
  // 1. Vérifier le cache Redis
  const cacheKey = `daily_content:${userId}:${new Date().toISOString().split('T')[0]}`
  const cached = await redis.get(cacheKey)
  
  if (cached) {
    console.log(`✅ Cache hit pour user ${userId}`)
    return JSON.parse(cached)
  }

  console.log(`🔍 Calcul du contenu personnalisé pour user ${userId}`)

  // 2. Récupérer les préférences utilisateur
  const { data: preferences } = await supabase
    .from('user_preferences')
    .select('theme_id, weight')
    .eq('user_id', userId)

  const preferenceMap = new Map(
    preferences?.map(p => [p.theme_id, p.weight]) || []
  )

  // 3. Récupérer les contenus déjà vus
  const { data: viewedContents } = await supabase
    .from('content_delivery_log')
    .select('content_id')
    .eq('user_id', userId)

  const viewedIds = new Set(viewedContents?.map(v => v.content_id) || [])

  // 4. Récupérer les interactions passées (pour le scoring)
  const { data: interactions } = await supabase
    .from('interactions')
    .select('content_id, liked, created_at')
    .eq('user_id', userId)
    .order('created_at', { ascending: false })
    .limit(50)

  // 5. Récupérer les contenus récents (derniers 7 jours)
  const sevenDaysAgo = new Date()
  sevenDaysAgo.setDate(sevenDaysAgo.getDate() - 7)

  const { data: contents } = await supabase
    .from('contents')
    .select('id, theme_id, title, body, summary, source, difficulty_level, estimated_read_time, created_at')
    .gte('created_at', sevenDaysAgo.toISOString())
    .order('created_at', { ascending: false })

  if (!contents || contents.length === 0) {
    return null
  }

  // 6. Calculer le score pour chaque contenu
  const scoredContents = contents
    .filter(content => !viewedIds.has(content.id)) // Exclure les déjà vus
    .map(content => ({
      ...content,
      score: calculateContentScore(content, preferenceMap, interactions)
    }))
    .sort((a, b) => b.score - a.score)

  // 7. Sélectionner le meilleur contenu
  const selectedContent = scoredContents[0]

  if (!selectedContent) {
    return null
  }

  // 8. Logger la livraison
  await supabase.from('content_delivery_log').insert({
    user_id: userId,
    content_id: selectedContent.id
  })

  // 9. Mettre en cache
  await redis.setEx(cacheKey, CACHE_TTL, JSON.stringify(selectedContent))

  console.log(`✨ Contenu sélectionné : "${selectedContent.title}" (score: ${selectedContent.score.toFixed(2)})`)

  return selectedContent
}

/**
 * Calcule le score d'un contenu pour un utilisateur
 * 
 * Formule : Score = (ThemeWeight × 10) + FreshnessBonus + InteractionBonus - DiversityPenalty
 */
function calculateContentScore(content, preferenceMap, interactions) {
  let score = 0

  // 1. Poids thématique (0-20 points)
  const themeWeight = preferenceMap.get(content.theme_id) || 1.0
  score += themeWeight * 10

  // 2. Bonus de fraîcheur (0-10 points)
  const ageInDays = (Date.now() - new Date(content.created_at)) / (1000 * 60 * 60 * 24)
  const freshnessBonus = Math.max(0, 10 - ageInDays)
  score += freshnessBonus

  // 3. Bonus d'interaction (analyse des likes passés sur ce thème)
  const themeInteractions = interactions.filter(i => {
    // On devrait joindre avec contents pour avoir le theme_id, simplifié ici
    return i.liked === true
  })
  const interactionBonus = Math.min(themeInteractions.length * 0.5, 5)
  score += interactionBonus

  // 4. Pénalité de diversité (si l'utilisateur a vu beaucoup de ce thème récemment)
  // Simplifié : on pourrait analyser les 5 derniers contenus vus
  const diversityPenalty = 0 // À implémenter si nécessaire

  score -= diversityPenalty

  return score
}

/**
 * Met à jour les préférences utilisateur après une interaction
 */
export async function updatePreferencesAfterInteraction(userId, contentId, liked) {
  // Récupérer le thème du contenu
  const { data: content } = await supabase
    .from('contents')
    .select('theme_id')
    .eq('id', contentId)
    .single()

  if (!content) return

  // Ajuster le poids (le trigger SQL le fait déjà, mais on peut aussi le faire ici)
  const adjustment = liked ? 0.1 : -0.05

  const { data: currentPref } = await supabase
    .from('user_preferences')
    .select('weight')
    .eq('user_id', userId)
    .eq('theme_id', content.theme_id)
    .single()

  const newWeight = Math.max(0.5, Math.min(2.0, (currentPref?.weight || 1.0) + adjustment))

  await supabase
    .from('user_preferences')
    .upsert({
      user_id: userId,
      theme_id: content.theme_id,
      weight: newWeight
    })

  // Invalider le cache
  const cacheKey = `daily_content:${userId}:${new Date().toISOString().split('T')[0]}`
  await redis.del(cacheKey)

  console.log(`🎯 Préférence mise à jour : thème ${content.theme_id}, nouveau poids ${newWeight.toFixed(2)}`)
}

/**
 * Initialise les préférences par défaut pour un nouvel utilisateur
 */
export async function initializeUserPreferences(userId, selectedThemeIds) {
  const preferences = selectedThemeIds.map(themeId => ({
    user_id: userId,
    theme_id: themeId,
    weight: 1.2 // Légèrement favorisé car choisi à l'onboarding
  }))

  await supabase.from('user_preferences').insert(preferences)
  
  console.log(`✅ Préférences initialisées pour user ${userId}`)
}
