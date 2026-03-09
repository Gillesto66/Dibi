import { supabase } from '../src/config/supabase.js'
import { generateDailyContent } from '../src/services/smartFetcher.js'
import logger from '../src/utils/logger.js'

/**
 * 🚀 Script d'initialisation du système Dibi
 * 
 * 1. Crée les thèmes de base
 * 2. Génère du contenu initial avec Gemini
 */

async function initSystem() {
  console.log('🚀 Initialisation du système Dibi...\n')

  try {
    // 1. Créer les thèmes
    console.log('📚 Création des thèmes...')
    
    const themes = [
      { 
        id: 1, 
        name: 'Histoire', 
        description: 'Histoire précoloniale, empires et royaumes d\'Afrique de l\'Ouest' 
      },
      { 
        id: 2, 
        name: 'Culture', 
        description: 'Traditions, arts, musique et artisanat ouest-africain' 
      },
      { 
        id: 3, 
        name: 'Personnalités', 
        description: 'Grandes figures historiques et contemporaines' 
      },
      { 
        id: 4, 
        name: 'Géographie', 
        description: 'Paysages, fleuves, climat et environnement' 
      },
      { 
        id: 5, 
        name: 'Économie', 
        description: 'Agriculture, commerce et développement économique' 
      }
    ]

    for (const theme of themes) {
      const { error } = await supabase
        .from('themes')
        .upsert(theme, { onConflict: 'id' })
      
      if (error) {
        console.error(`❌ Erreur thème ${theme.name}:`, error.message)
      } else {
        console.log(`✅ Thème créé: ${theme.name}`)
      }
    }

    console.log(`\n✅ ${themes.length} thèmes créés\n`)

    // 2. Générer du contenu initial
    console.log('🤖 Génération de contenu avec Gemini AI...')
    console.log('⏳ Cela peut prendre 1-2 minutes...\n')

    const result = await generateDailyContent()

    console.log('\n✨ Génération terminée!')
    console.log(`📊 Statistiques:`)
    console.log(`   - Contenus générés: ${result.generated}`)
    console.log(`   - Erreurs: ${result.errors}`)
    console.log(`   - Durée: ${(result.duration / 1000).toFixed(2)}s`)

    if (result.generated > 0) {
      console.log('\n✅ Système initialisé avec succès!')
      console.log('\n💡 Prochaines étapes:')
      console.log('   1. Lancez le backend: npm run dev')
      console.log('   2. Testez l\'app Android')
      console.log('   3. Les contenus seront personnalisés selon les préférences user')
    } else {
      console.log('\n⚠️ Aucun contenu généré')
      console.log('💡 Vérifiez:')
      console.log('   - Votre clé GEMINI_API_KEY dans .env')
      console.log('   - Testez avec: npm run test:gemini')
    }

  } catch (error) {
    console.error('\n❌ Erreur lors de l\'initialisation:', error.message)
    console.error('\n💡 Vérifiez:')
    console.error('   - La connexion à Supabase')
    console.error('   - La clé GEMINI_API_KEY')
    console.error('   - Les logs: logs/combined.log')
    process.exit(1)
  }

  process.exit(0)
}

// Lancer l'initialisation
initSystem()
