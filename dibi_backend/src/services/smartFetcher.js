import { supabase } from '../config/supabase.js'
import logger from '../utils/logger.js'

// Importer le bon provider selon la config
const AI_PROVIDER = process.env.AI_PROVIDER || 'openai'

let aiClient, CONTENT_GENERATION_PROMPT

if (AI_PROVIDER === 'gemini') {
  const geminiModule = await import('../config/gemini.js')
  aiClient = geminiModule.gemini
  CONTENT_GENERATION_PROMPT = geminiModule.CONTENT_GENERATION_PROMPT
  logger.info('🤖 Utilisation de Gemini AI')
} else {
  const openaiModule = await import('../config/openai.js')
  aiClient = openaiModule.openai
  CONTENT_GENERATION_PROMPT = openaiModule.CONTENT_GENERATION_PROMPT
  logger.info('🤖 Utilisation d\'OpenAI')
}

/**
 * 🤖 SMART FETCHER - Génération automatique de contenu via IA
 * 
 * Appelé chaque nuit par un cron job pour générer du contenu frais
 * sur tous les thèmes disponibles.
 */
export async function generateDailyContent() {
  logger.info('🚀 Smart Fetcher démarré')
  
  const startTime = Date.now()
  let totalGenerated = 0
  let totalTokens = 0
  let errors = []

  try {
    // 1. Récupérer tous les thèmes actifs
    logger.info('📚 Récupération des thèmes...')
    const { data: themes, error: themesError } = await supabase
      .from('themes')
      .select('id, name, description')
    
    if (themesError) {
      logger.error('❌ Erreur récupération thèmes', { error: themesError })
      throw themesError
    }

    logger.info(`📚 ${themes.length} thèmes trouvés`)

    // 2. Générer 1-2 contenus par thème
    for (const theme of themes) {
      try {
        const contentsToGenerate = Math.random() > 0.5 ? 2 : 1 // Variabilité
        
        for (let i = 0; i < contentsToGenerate; i++) {
          const content = await generateContentForTheme(theme)
          
          if (content) {
            // 3. Insérer en base
            const { error: insertError } = await supabase
              .from('contents')
              .insert({
                theme_id: theme.id,
                title: content.title,
                body: content.body,
                summary: content.summary,
                source: content.source,
                difficulty_level: content.difficulty_level,
                estimated_read_time: content.estimated_read_time,
                metadata: {
                  generated_by: 'openai',
                  model: process.env.OPENAI_MODEL || 'gpt-4o',
                  prompt_version: '1.0'
                }
              })
            
            if (insertError) {
              logger.error(`❌ Erreur insertion thème ${theme.name}`, { error: insertError })
              errors.push({ theme: theme.name, error: insertError.message })
            } else {
              totalGenerated++
              logger.info(`✅ Contenu généré pour "${theme.name}": ${content.title}`)
            }
          }
        }
      } catch (themeError) {
        logger.error(`❌ Erreur génération thème ${theme.name}`, { error: themeError })
        errors.push({ theme: theme.name, error: themeError.message })
      }
    }

    // 4. Logger les statistiques
    const duration = Date.now() - startTime
    await logGenerationStats({
      provider: AI_PROVIDER,
      model: AI_PROVIDER === 'gemini' ? 'gemini-pro' : (process.env.OPENAI_MODEL || 'gpt-4o'),
      contents_generated: totalGenerated,
      total_tokens: totalTokens,
      duration_ms: duration,
      status: errors.length > 0 ? 'partial_success' : 'success',
      errors: errors.length > 0 ? JSON.stringify(errors) : null
    })

    logger.info(`✨ Smart Fetcher terminé : ${totalGenerated} contenus générés en ${duration}ms`, {
      generated: totalGenerated,
      errors: errors.length,
      duration
    })
    
    return {
      success: true,
      generated: totalGenerated,
      errors: errors.length,
      duration
    }

  } catch (error) {
    logger.error('💥 Erreur critique Smart Fetcher', { error })
    
    await logGenerationStats({
      provider: AI_PROVIDER,
      model: AI_PROVIDER === 'gemini' ? 'gemini-pro' : (process.env.OPENAI_MODEL || 'gpt-4o'),
      contents_generated: totalGenerated,
      status: 'error',
      error_message: error.message
    })
    
    throw error
  }
}

/**
 * Génère un contenu pour un thème spécifique via IA (OpenAI ou Gemini)
 */
async function generateContentForTheme(theme) {
  const prompt = CONTENT_GENERATION_PROMPT.replace('{THEME}', 
    `${theme.name} - ${theme.description || ''}`)

  try {
    let responseText

    if (AI_PROVIDER === 'gemini') {
      // Utiliser Gemini
      const result = await aiClient.generateContent(prompt)
      const response = await result.response
      responseText = response.text()
      
      // Nettoyer la réponse (enlever les ```json si présents)
      responseText = responseText.replace(/```json\n?/g, '').replace(/```\n?/g, '').trim()
      
    } else {
      // Utiliser OpenAI
      const completion = await aiClient.chat.completions.create({
        model: process.env.OPENAI_MODEL || 'gpt-4o',
        messages: [
          {
            role: 'system',
            content: 'Tu es un historien spécialisé en Afrique de l\'Ouest. Tu génères du contenu éducatif précis et engageant.'
          },
          {
            role: 'user',
            content: prompt
          }
        ],
        temperature: 0.8,
        max_tokens: 800,
        response_format: { type: 'json_object' }
      })
      responseText = completion.choices[0].message.content
    }

    const content = JSON.parse(responseText)

    // Validation basique
    if (!content.title || !content.body || !content.summary) {
      throw new Error('Réponse IA incomplète')
    }

    return content

  } catch (error) {
    logger.error(`❌ Erreur génération IA pour ${theme.name}`, { error })
    return null
  }
}

/**
 * Log les statistiques de génération dans Supabase
 */
async function logGenerationStats(stats) {
  await supabase.from('ai_generation_logs').insert(stats)
}

/**
 * Fonction utilitaire pour tester manuellement la génération
 */
export async function testGeneration(themeName = 'Histoire précoloniale') {
  const { data: theme } = await supabase
    .from('themes')
    .select('*')
    .eq('name', themeName)
    .single()
  
  if (!theme) {
    console.error('Thème non trouvé')
    return
  }

  console.log(`🧪 Test de génération pour "${theme.name}"...`)
  const content = await generateContentForTheme(theme)
  console.log('📄 Résultat:', JSON.stringify(content, null, 2))
  
  return content
}
