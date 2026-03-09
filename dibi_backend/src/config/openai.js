import OpenAI from 'openai'

export const openai = new OpenAI({
  apiKey: process.env.OPENAI_API_KEY
})

export const CONTENT_GENERATION_PROMPT = `Tu es un expert en histoire et culture de l'Afrique de l'Ouest.

Génère un contenu éducatif court (200-300 mots) sur le thème suivant : {THEME}

Le contenu doit :
- Être factuel et sourcé
- Être accessible à un public général
- Inclure des anecdotes intéressantes
- Être engageant et inspirant

Réponds UNIQUEMENT avec un JSON valide au format suivant :
{
  "title": "Titre accrocheur",
  "body": "Contenu complet en markdown",
  "summary": "Résumé en 1 phrase (max 100 caractères)",
  "source": "Source principale",
  "difficulty_level": 1-3,
  "estimated_read_time": 3
}`
