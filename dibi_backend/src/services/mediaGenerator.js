// ⚠️ CANVAS DÉSACTIVÉ TEMPORAIREMENT SUR WINDOWS
// Canvas nécessite GTK+ qui est complexe à installer sur Windows
// Pour l'instant, on désactive la génération d'images

import { supabase } from '../config/supabase.js'
import logger from '../utils/logger.js'

/**
 * 🎨 MEDIA GENERATOR - Génération d'images de partage
 * 
 * ⚠️ TEMPORAIREMENT DÉSACTIVÉ (Canvas non disponible sur Windows)
 */

/**
 * Génère une image de partage pour un contenu
 * ⚠️ Désactivé temporairement
 */
export async function generateShareImage(contentId) {
  logger.warn('⚠️ Génération d\'image désactivée (Canvas non disponible)')
  
  // Retourner une URL placeholder
  return 'https://via.placeholder.com/1080x1920/1a1a2e/ffffff?text=Dibi'
}

/**
 * Génère les images pour tous les contenus qui n'en ont pas
 * ⚠️ Désactivé temporairement
 */
export async function generateMissingImages_c() {
  logger.warn('⚠️ Génération d\'images désactivée (Canvas non disponible)')
  return
}

/* 
// CODE CANVAS ORIGINAL (à réactiver plus tard sur Linux/Mac ou WSL2)

import { createCanvas, loadImage, registerFont } from 'canvas'
import { supabase } from './supabase.js'
import fs from 'fs/promises'
import path from 'path'

/**
 * 🎨 MEDIA GENERATOR - Génération d'images de partage
 * 
 * Crée une image "Story" avec le contenu pour le partage social
 */

const CANVAS_WIDTH = 1080
const CANVAS_HEIGHT = 1920
const PADDING = 80

/**
 * Génère une image de partage pour un contenu
 */
export async function generateShareImage_c(contentId) {
  console.log(`🎨 Génération image pour contenu ${contentId}`)

  // 1. Récupérer le contenu
  const { data: content, error } = await supabase
    .from('contents')
    .select('*, themes(name)')
    .eq('id', contentId)
    .single()

  if (error || !content) {
    throw new Error('Contenu non trouvé')
  }

  // 2. Créer le canvas
  const canvas = createCanvas(CANVAS_WIDTH, CANVAS_HEIGHT)
  const ctx = canvas.getContext('2d')

  // 3. Fond dégradé
  const gradient = ctx.createLinearGradient(0, 0, 0, CANVAS_HEIGHT)
  gradient.addColorStop(0, '#1a1a2e')
  gradient.addColorStop(1, '#16213e')
  ctx.fillStyle = gradient
  ctx.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT)

  // 4. Motif décoratif (optionnel - motifs africains)
  drawAfricanPattern(ctx)

  // 5. Logo Dibi en haut
  ctx.fillStyle = '#ffffff'
  ctx.font = 'bold 60px Arial'
  ctx.textAlign = 'center'
  ctx.fillText('DIBI', CANVAS_WIDTH / 2, 150)

  // 6. Badge thème
  ctx.fillStyle = '#f39c12'
  ctx.font = '32px Arial'
  ctx.fillText(content.themes?.name || 'Culture', CANVAS_WIDTH / 2, 220)

  // 7. Titre du contenu
  ctx.fillStyle = '#ffffff'
  ctx.font = 'bold 56px Arial'
  ctx.textAlign = 'center'
  const titleLines = wrapText(ctx, content.title, CANVAS_WIDTH - PADDING * 2, 56)
  let yPosition = 400
  titleLines.forEach(line => {
    ctx.fillText(line, CANVAS_WIDTH / 2, yPosition)
    yPosition += 70
  })

  // 8. Extrait du contenu (première phrase)
  ctx.fillStyle = '#e0e0e0'
  ctx.font = '36px Arial'
  const excerpt = content.summary || content.body.substring(0, 150) + '...'
  const excerptLines = wrapText(ctx, excerpt, CANVAS_WIDTH - PADDING * 2, 36)
  yPosition += 80
  excerptLines.slice(0, 4).forEach(line => {
    ctx.fillText(line, CANVAS_WIDTH / 2, yPosition)
    yPosition += 50
  })

  // 9. Call-to-action en bas
  ctx.fillStyle = '#f39c12'
  ctx.font = 'bold 40px Arial'
  ctx.fillText('Découvre l\'histoire de l\'Afrique', CANVAS_WIDTH / 2, CANVAS_HEIGHT - 200)
  
  ctx.fillStyle = '#ffffff'
  ctx.font = '32px Arial'
  ctx.fillText('Télécharge Dibi sur Google Play', CANVAS_WIDTH / 2, CANVAS_HEIGHT - 140)

  // 10. Convertir en buffer
  const buffer = canvas.toBuffer('image/png')

  // 11. Upload vers Supabase Storage
  const fileName = `share-${contentId}-${Date.now()}.png`
  const { data: uploadData, error: uploadError } = await supabase.storage
    .from('content-images')
    .upload(fileName, buffer, {
      contentType: 'image/png',
      cacheControl: '3600'
    })

  if (uploadError) {
    console.error('❌ Erreur upload image:', uploadError)
    throw uploadError
  }

  // 12. Récupérer l'URL publique
  const { data: { publicUrl } } = supabase.storage
    .from('content-images')
    .getPublicUrl(fileName)

  // 13. Mettre à jour le contenu avec l'URL de l'image
  await supabase
    .from('contents')
    .update({ image_url: publicUrl })
    .eq('id', contentId)

  console.log(`✅ Image générée : ${publicUrl}`)

  return publicUrl
}

/**
 * Dessine un motif décoratif africain simplifié
 */
function drawAfricanPattern(ctx) {
  ctx.strokeStyle = 'rgba(243, 156, 18, 0.1)'
  ctx.lineWidth = 3

  // Motif géométrique simple
  for (let i = 0; i < 10; i++) {
    const y = i * 200
    ctx.beginPath()
    ctx.moveTo(0, y)
    ctx.lineTo(CANVAS_WIDTH, y + 100)
    ctx.stroke()
  }
}

/**
 * Découpe un texte en lignes pour qu'il tienne dans une largeur donnée
 */
function wrapText(ctx, text, maxWidth, fontSize) {
  const words = text.split(' ')
  const lines = []
  let currentLine = ''

  words.forEach(word => {
    const testLine = currentLine + word + ' '
    const metrics = ctx.measureText(testLine)
    
    if (metrics.width > maxWidth && currentLine !== '') {
      lines.push(currentLine.trim())
      currentLine = word + ' '
    } else {
      currentLine = testLine
    }
  })
  
  if (currentLine) {
    lines.push(currentLine.trim())
  }

  return lines
}


// FIN DU CODE CANVAS DÉSACTIVÉ

/**
 * Génère les images pour tous les contenus qui n'en ont pas
 */
export async function generateMissingImages() {
  const { data: contents } = await supabase
    .from('contents')
    .select('id')
    .is('image_url', null)
    .limit(10)

  if (!contents || contents.length === 0) {
    console.log('✅ Toutes les images sont générées')
    return
  }

  console.log(`🎨 Génération de ${contents.length} images manquantes...`)

  for (const content of contents) {
    try {
      await generateShareImage(content.id)
    } catch (error) {
      console.error(`❌ Erreur génération image ${content.id}:`, error)
    }
  }

  console.log('✨ Génération d\'images terminée')
}
