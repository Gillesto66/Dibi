import { supabase } from '../src/config/supabase.js'
import logger from '../src/utils/logger.js'

async function seedContent() {
  logger.info('🌱 Début du seeding de contenu...')

  const themes = [
    { id: 1, name: 'Histoire',e l\'Ouest' },
    { id: 2, name: 'Culture', description: 'Culture et traditions' },
, name: 'Personnalités', description: 'Grandes figures africaines' }
  ]

  for (const theme of themes) {
    const { error } = await supabase.from('themes').upsert(theme, { onConflict: 'id' })
    if (error) logger.error(`❌ Erreur thème ${theme.name}`, { error })
    else logger.info(`✅ Thème: ${theme.name}`)
  }

ntents = [
    {
      theme_id: 1,
      title: 'L\'Empire du Mali',
      summary: 'L\'un des plus grands empi,
    régna de 1312 à 1337, est considéré comme l\'un des hommes les plus riches de l\'histoire.',
      source: 'Histoire d\'Afrique',
      difficulty_level: 2,
      estimated_read_time: 5
    },
    {
      theme_id: 2,
      title: 'Le Kente : Tissu royal du Ghana',
      summary: 'Tissu traditionnel ghanéen aux motifs colorés.',
      body: 'Le Kente est un tissu traditionnel originaire du peuple Akan au Ghana. Chaque motif et couleur a une signification particulière.',
      source: 'Culture Akan',
      difficulty_level: 1,
      estimated_read_time: 3
    },
    {
      theme_id: 3,
      title: 'Thomas Sankara',
ent du Burkina Faso.',
      body: 'Thomas Sankara fut président du Burkina Faso de 1983 à 1987. Il mena une révolution qui transforma profondément son pays.',
      source: 'Biographies',
      difficulty_level: 2,
      estimated_read_time: 4
    }
  ]

  for (const content of contents) {
    const { data, error } = await supabase.from('contents').insert(content).select().single()
    if (error) logger.error(`❌ Erreur contenu`, { error })
    else logger.info(`✅ Contenu créé: ${data.title}`)
  }

  logger.info('✅ Seeding terminé!')
  process.exit(0)
}

seedContent().catch(error => {
  logger.error('❌ Erreur seeding', { error })
  process.exit(1)
})
