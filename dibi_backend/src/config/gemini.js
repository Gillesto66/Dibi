import { GoogleGenerativeAI } from '@google/generative-ai'
import logger from '../utils/logger.js'

/**
 * 🤖 GEMINI AI CLIENT - Alternative gratuite à OpenAI
 */

const genAI = new GoogleGenerativeAI(process.env.GEMINI_API_KEY)

// Utiliser gemini-pro (modèle stable et disponible)
export const gemini = genAI.getGenerativeModel({ 
  model: process.env.AI_PROVIDER,
  generationConfig: {
    temperature: 0.8,
    maxOutputTokens: 800,
    responseMimeType: "application/json" // FORCE la sortie en JSON pur
  }
})

export const CONTENT_GENERATION_PROMPT = `Tu es un expert en histoire et culture de l'Afrique de l'Ouest.

Génère un contenu éducatif court (200-300 mots) sur le thème suivant : {THEME}

Le contenu doit :
- Être factuel et sourcé
- Être accessible à un public général
- Inclure des anecdotes intéressantes
- Être engageant et inspirant

Réponds UNIQUEMENT avec un JSON valide au format suivant (sans markdown, sans \`\`\`json) :
{
  "title": "Titre accrocheur",
  "body": "Contenu complet en markdown",
  "summary": "Résumé en 1 phrase (max 100 caractères)",
  "source": "Source principale",
  "difficulty_level": 1,
  "estimated_read_time": 3
}`

logger.info('✅ Gemini AI client initialisé (modèle: gemini-pro)')

