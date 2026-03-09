import express from 'express'
import { OAuth2Client } from 'google-auth-library'
import { supabase } from '../config/supabase.js'
import logger from '../utils/logger.js'
import crypto from 'crypto'
import { activeSessions } from '../index.js'

const router = express.Router()

// Stockage temporaire des codes de vérification (en production, utiliser Redis)
const verificationCodes = new Map()

// Client Google OAuth (gardé pour compatibilité)
const googleClient = new OAuth2Client(
  process.env.GOOGLE_CLIENT_ID,
  process.env.GOOGLE_CLIENT_SECRET
)

/**
 * POST /api/auth/phone/send
 * Envoie un code de vérification par SMS
 */
router.post('/phone/send', async (req, res) => {
  const { phoneNumber } = req.body

  logger.info(`📱 Demande code de vérification pour: ${phoneNumber}`)

  if (!phoneNumber) {
    return res.status(400).json({
      success: false,
      error: 'Numéro de téléphone requis'
    })
  }

  try {
    // Générer un code à 6 chiffres
    const code = Math.floor(100000 + Math.random() * 900000).toString()
    
    // Stocker le code temporairement (expire dans 5 minutes)
    verificationCodes.set(phoneNumber, {
      code,
      expiresAt: Date.now() + 5 * 60 * 1000,
      attempts: 0
    })

    // En développement, logger le code
    if (process.env.NODE_ENV === 'development') {
      logger.info(`🔐 Code de vérification pour ${phoneNumber}: ${code}`)
    }

    // TODO: En production, envoyer le SMS via Twilio/AWS SNS
    // await sendSMS(phoneNumber, `Votre code Dibi: ${code}`)

    logger.info(`✅ Code généré pour ${phoneNumber}`)

    res.json({
      success: true,
      message: 'Code de vérification envoyé'
    })

  } catch (error) {
    logger.error('❌ Erreur envoi code de vérification', { error })
    res.status(500).json({
      success: false,
      error: 'Erreur serveur'
    })
  }
})

/**
 * POST /api/auth/phone/verify
 * Vérifie le code et authentifie l'utilisateur
 */
router.post('/phone/verify', async (req, res) => {
  const { phoneNumber, verificationCode } = req.body

  logger.info(`🔐 Vérification code pour: ${phoneNumber}`)

  if (!phoneNumber || !verificationCode) {
    return res.status(400).json({
      success: false,
      error: 'Numéro et code requis'
    })
  }

  try {
    // Vérifier le code
    const storedData = verificationCodes.get(phoneNumber)
    
    logger.info(`🔍 Données stockées pour ${phoneNumber}:`, storedData ? 'trouvées' : 'non trouvées')
    
    if (!storedData) {
      logger.warn(`⚠️ Code non trouvé pour ${phoneNumber}`)
      return res.status(400).json({
        success: false,
        error: 'Code expiré ou inexistant'
      })
    }

    if (Date.now() > storedData.expiresAt) {
      logger.warn(`⚠️ Code expiré pour ${phoneNumber}`)
      verificationCodes.delete(phoneNumber)
      return res.status(400).json({
        success: false,
        error: 'Code expiré'
      })
    }

    if (storedData.attempts >= 3) {
      logger.warn(`⚠️ Trop de tentatives pour ${phoneNumber}`)
      verificationCodes.delete(phoneNumber)
      return res.status(400).json({
        success: false,
        error: 'Trop de tentatives'
      })
    }

    if (storedData.code !== verificationCode) {
      logger.warn(`⚠️ Code invalide pour ${phoneNumber}. Attendu: ${storedData.code}, Reçu: ${verificationCode}`)
      storedData.attempts++
      return res.status(400).json({
        success: false,
        error: 'Code invalide'
      })
    }

    // Code valide, supprimer de la mémoire
    verificationCodes.delete(phoneNumber)
    logger.info(`✅ Code valide pour ${phoneNumber}`)

    // Créer ou mettre à jour l'utilisateur avec upsert
    logger.info(`💾 Upsert utilisateur: ${phoneNumber}`)
    
    const userId = crypto.randomUUID()
    const now = new Date().toISOString()
    
    const { data: user, error: upsertError } = await supabase
      .from('profiles')
      .upsert({
        phone_number: phoneNumber,
        last_login_at: now,
        updated_at: now
      }, {
        onConflict: 'phone_number',
        ignoreDuplicates: false
      })
      .select()
      .single()

    if (upsertError) {
      logger.error('❌ Erreur upsert profil', { error: upsertError, details: upsertError.details, message: upsertError.message })
      return res.status(500).json({
        success: false,
        error: 'Erreur création/mise à jour utilisateur'
      })
    }

    if (!user) {
      logger.error('❌ Pas de données utilisateur retournées')
      return res.status(500).json({
        success: false,
        error: 'Erreur création utilisateur'
      })
    }

    logger.info(`✅ Utilisateur créé/mis à jour: ${user.id}`)

    // Générer un token de session simple
    const sessionToken = crypto.randomBytes(32).toString('hex')
    
    // Stocker le token en mémoire (en production, utiliser Redis avec expiration)
    activeSessions.set(sessionToken, user.id)
    logger.info(`🔑 Token créé et stocké pour user: ${user.id}`)

    logger.info(`✅ Authentification réussie pour: ${phoneNumber}`)

    res.json({
      success: true,
      user: {
        id: user.id,
        phone_number: user.phone_number,
        full_name: user.full_name,
        is_premium: user.is_premium || false,
        onboarding_completed: user.onboarding_completed || false
      },
      token: sessionToken
    })

  } catch (error) {
    logger.error('❌ Erreur vérification code', { error })
    res.status(500).json({
      success: false,
      error: 'Erreur serveur'
    })
  }
})

/**
 * POST /api/auth/google
 * Authentication with Google ID Token
 */
router.post('/google', async (req, res) => {
  const { idToken } = req.body

  logger.info('🔐 Tentative d\'authentification Google')

  if (!idToken) {
    return res.status(400).json({
      success: false,
      error: 'ID Token requis'
    })
  }

  try {
    // 1. Vérifier le token Google
    const ticket = await googleClient.verifyIdToken({
      idToken,
      audience: [
        process.env.GOOGLE_CLIENT_ID,
        process.env.GOOGLE_ANDROID_CLIENT_ID
      ]
    })

    const payload = ticket.getPayload()
    const { sub: googleId, email, name, picture } = payload

    logger.info(`✅ Token Google valide pour: ${email}`)

    // 2. Créer ou récupérer l'utilisateur dans Supabase
    const { data: existingUser, error: fetchError } = await supabase
      .from('profiles')
      .select('*')
      .eq('email', email)
      .single()

    let user

    if (fetchError && fetchError.code === 'PGRST116') {
      // Utilisateur n'existe pas, le créer
      logger.info(`👤 Création nouvel utilisateur: ${email}`)

      // Créer dans auth.users d'abord
      const { data: authUser, error: authError } = await supabase.auth.admin.createUser({
        email,
        email_confirm: true,
        user_metadata: {
          full_name: name,
          avatar_url: picture,
          google_id: googleId
        }
      })

      if (authError) {
        logger.error('❌ Erreur création auth user', { error: authError })
        throw authError
      }

      // Créer le profil
      const { data: newProfile, error: profileError } = await supabase
        .from('profiles')
        .insert({
          id: authUser.user.id,
          email,
          full_name: name,
          avatar_url: picture,
          google_id: googleId,
          onboarding_completed: false
        })
        .select()
        .single()

      if (profileError) {
        logger.error('❌ Erreur création profil', { error: profileError })
        throw profileError
      }

      user = newProfile
      logger.info(`✅ Utilisateur créé: ${user.id}`)

    } else if (fetchError) {
      throw fetchError
    } else {
      // Utilisateur existe, mettre à jour les infos
      logger.info(`👤 Utilisateur existant: ${email}`)

      const { data: updatedProfile, error: updateError } = await supabase
        .from('profiles')
        .update({
          full_name: name,
          avatar_url: picture,
          last_login_at: new Date().toISOString()
        })
        .eq('id', existingUser.id)
        .select()
        .single()

      if (updateError) {
        logger.error('❌ Erreur mise à jour profil', { error: updateError })
        throw updateError
      }

      user = updatedProfile
    }

    // 3. Générer un JWT Supabase pour l'utilisateur
    const { data: session, error: sessionError } = await supabase.auth.admin.generateLink({
      type: 'magiclink',
      email: user.email
    })

    if (sessionError) {
      logger.error('❌ Erreur génération session', { error: sessionError })
      throw sessionError
    }

    logger.info(`✅ Authentification réussie pour: ${user.email}`)

    res.json({
      success: true,
      user: {
        id: user.id,
        email: user.email,
        full_name: user.full_name,
        avatar_url: user.avatar_url,
        is_premium: user.is_premium || false,
        onboarding_completed: user.onboarding_completed || false
      },
      // Note: En production, utiliser un JWT personnalisé ou session Supabase
      token: session.properties?.access_token || 'temp_token_' + user.id
    })

  } catch (error) {
    logger.error('❌ Erreur authentification Google', { error })
    
    if (error.message?.includes('Invalid token')) {
      return res.status(401).json({
        success: false,
        error: 'Token Google invalide'
      })
    }

    res.status(500).json({
      success: false,
      error: 'Erreur serveur lors de l\'authentification'
    })
  }
})

/**
 * POST /api/auth/refresh
 * Rafraîchir le token d'authentification
 */
router.post('/refresh', async (req, res) => {
  const { refreshToken } = req.body

  if (!refreshToken) {
    return res.status(400).json({
      success: false,
      error: 'Refresh token requis'
    })
  }

  try {
    // TODO: Implémenter la logique de refresh token
    logger.info('🔄 Refresh token demandé')

    res.json({
      success: true,
      message: 'Refresh token à implémenter'
    })

  } catch (error) {
    logger.error('❌ Erreur refresh token', { error })
    res.status(500).json({
      success: false,
      error: 'Erreur serveur'
    })
  }
})

/**
 * POST /api/auth/reconnect
 * Reconnexion automatique avec numéro ou email
 */
router.post('/reconnect', async (req, res) => {
  const { phoneNumber, email } = req.body

  logger.info(`🔄 Tentative reconnexion: ${phoneNumber || email}`)

  if (!phoneNumber && !email) {
    return res.status(400).json({
      success: false,
      error: 'Numéro de téléphone ou email requis'
    })
  }

  try {
    // Chercher l'utilisateur
    let query = supabase.from('profiles').select('*')
    
    if (phoneNumber) {
      query = query.eq('phone_number', phoneNumber)
    } else {
      query = query.eq('email', email)
    }
    
    const { data: user, error } = await query.single()

    if (error || !user) {
      logger.warn(`⚠️ Utilisateur non trouvé: ${phoneNumber || email}`)
      return res.status(404).json({
        success: false,
        error: 'Utilisateur non trouvé'
      })
    }

    // Mettre à jour last_login_at
    await supabase
      .from('profiles')
      .update({ last_login_at: new Date().toISOString() })
      .eq('id', user.id)

    // Générer un nouveau token
    const sessionToken = crypto.randomBytes(32).toString('hex')
    activeSessions.set(sessionToken, user.id)
    
    logger.info(`✅ Reconnexion réussie pour: ${user.id}`)

    res.json({
      success: true,
      user: {
        id: user.id,
        phone_number: user.phone_number,
        email: user.email,
        full_name: user.full_name,
        is_premium: user.is_premium || false,
        onboarding_completed: user.onboarding_completed || false
      },
      token: sessionToken
    })

  } catch (error) {
    logger.error('❌ Erreur reconnexion', { error })
    res.status(500).json({
      success: false,
      error: 'Erreur serveur'
    })
  }
})

/**
 * POST /api/auth/logout
 * Déconnexion
 */
router.post('/logout', async (req, res) => {
  try {
    const token = req.headers.authorization?.split(' ')[1]
    const { userId } = req.body

    logger.info(`🚪 Déconnexion user: ${userId}`)

    // Invalider le token de session
    if (token && activeSessions.has(token)) {
      activeSessions.delete(token)
      logger.info(`🔑 Token invalidé: ${token.substring(0, 10)}...`)
    }
    
    res.json({
      success: true,
      message: 'Déconnexion réussie'
    })

  } catch (error) {
    logger.error('❌ Erreur déconnexion', { error })
    res.status(500).json({
      success: false,
      error: 'Erreur serveur'
    })
  }
})

export default router