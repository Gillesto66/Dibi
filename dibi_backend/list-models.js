import dotenv from 'dotenv';
import { GoogleGenerativeAI } from '@google/generative-ai';
dotenv.config();

async function list() {
  try {
    const genAI = new GoogleGenerativeAI(process.env.GEMINI_API_KEY);
    // On utilise l'endpoint par défaut
    const response = await fetch(`https://generativelanguage.googleapis.com/v1/models?key=${process.env.GEMINI_API_KEY}`);
    const data = await response.json();
    
    console.log("📋 Modèles disponibles pour votre clé :");
    if (data.models) {
      data.models.forEach(m => console.log(`- ${m.name}`));
    } else {
      console.log("Aucun modèle trouvé ou erreur de clé :", data);
    }
  } catch (e) {
    console.error("Erreur réseau :", e.message);
  }
}
list();