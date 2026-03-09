import dotenv from 'dotenv'
import { GoogleGenerativeAI } from '@google/generative-ai'

dotenv.config()

/**
 * 🧪 SCRIPT DE TEST GEMINI
 * Teste la connexion et la génération avec Gemini
 */

process.env.NODE_TLS_REJECT_UNAUTHORIZED = "0";

async function testGemini() {
  console.log('🧪 Test de Gemini AI...\n')

  if(!process.env.AI_PROVIDER){
    console.error('❌ AI_provider manquante dans .env')
    process.exit(1)
  }

  // Vérifier la clé API
  if (!process.env.GEMINI_API_KEY) {
    console.error('❌ GEMINI_API_KEY manquante dans .env')
    process.exit(1)
  }

  console.log('✅ GEMINI_API_KEY trouvée')
  console.log(`📝 Clé : ${process.env.GEMINI_API_KEY.substring(0, 20)}...\n`)

  try {
    // Initialiser Gemini
    const genAI = new GoogleGenerativeAI(process.env.GEMINI_API_KEY)
    const model = genAI.getGenerativeModel({ 
      model: process.env.AI_PROVIDER,
      generationConfig: {
        temperature: 0.8,
        maxOutputTokens: 800,
      }
    })

    console.log('🤖 Modèle Gemini initialisé : gemini-2.0-flash\n')

    // Test de génération
    const prompt = `Tu es un expert en histoire et culture de l'Afrique de l'Ouest.

Génère un contenu éducatif court (200-300 mots) sur le thème suivant : Histoire précoloniale - Royaumes, empires et civilisations avant la colonisation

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

    console.log('📤 Envoi de la requête à Gemini...\n')

    const result = await model.generateContent(prompt)
    const response = await result.response
    let text = response.text()

    console.log('✅ Réponse reçue !\n')
    console.log('📄 Réponse brute :')
    console.log('─'.repeat(80))
    console.log(text)
    console.log('─'.repeat(80))
    console.log()

    // Nettoyer et parser
    text = text.replace(/```json\n?/g, '').replace(/```\n?/g, '').trim()

    try {
      const content = JSON.parse(text)
      
      console.log('✅ JSON valide !\n')
      console.log('📊 Contenu généré :')
      console.log('─'.repeat(80))
      console.log(`Titre : ${content.title}`)
      console.log(`Résumé : ${content.summary}`)
      console.log(`Difficulté : ${content.difficulty_level}`)
      console.log(`Temps de lecture : ${content.estimated_read_time} min`)
      console.log(`Source : ${content.source}`)
      console.log(`\nContenu (${content.body.length} caractères) :`)
      console.log(content.body.substring(0, 200) + '...')
      console.log('─'.repeat(80))
      console.log()

      console.log('🎉 Test réussi ! Gemini fonctionne parfaitement.\n')
      console.log('💡 Vous pouvez maintenant lancer le backend avec : npm run dev')

    } catch (parseError) {
      console.error('❌ Erreur de parsing JSON')
      console.error('La réponse n\'est pas un JSON valide')
      console.error('Erreur :', parseError.message)
      process.exit(1)
    }

  } catch (error) {
    console.error('❌ Erreur lors du test Gemini')
    console.error('Message :', error.message)
    
    if (error.message.includes('API key')) {
      console.error('\n💡 Vérifiez que votre GEMINI_API_KEY est correcte')
      console.error('Obtenez-en une sur : https://makersuite.google.com/app/apikey')
    }
    
    process.exit(1)
  }
}

testGemini()
