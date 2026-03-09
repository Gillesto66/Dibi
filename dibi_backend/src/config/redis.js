import { createClient } from 'redis'
import logger from '../utils/logger.js'

let redis = null
let isRedisAvailable = false

try {
  redis = createClient({
    url: process.env.REDIS_URL || 'redis://localhost:6379',
    socket: {
      connectTimeout: 5000,
      reconnectStrategy: (retries) => {
        if (retries > 3) {
          logger.warn('⚠️ Redis: Trop de tentatives, désactivation')
          isRedisAvailable = false
          return false // Arrêter les tentatives
        }
        return Math.min(retries * 100, 3000)
      }
    }
  })

  redis.on('error', (err) => {
    logger.error('❌ Redis Client Error', err)
    isRedisAvailable = false
  })

  redis.on('connect', () => {
    logger.info('✅ Redis connecté')
    isRedisAvailable = true
  })

  redis.on('ready', () => {
    logger.info('✅ Redis prêt')
    isRedisAvailable = true
  })

  await redis.connect()
} catch (error) {
  logger.warn('⚠️ Redis non disponible, mode sans cache', { error: error.message })
  isRedisAvailable = false
  redis = null
}

// Wrapper pour gérer l'absence de Redis
const redisWrapper = {
  async get(key) {
    if (!isRedisAvailable || !redis) return null
    try {
      return await redis.get(key)
    } catch (error) {
      logger.warn('⚠️ Redis get error', { error: error.message })
      return null
    }
  },
  
  async setEx(key, ttl, value) {
    if (!isRedisAvailable || !redis) return
    try {
      await redis.setEx(key, ttl, value)
    } catch (error) {
      logger.warn('⚠️ Redis setEx error', { error: error.message })
    }
  },
  
  async del(key) {
    if (!isRedisAvailable || !redis) return
    try {
      await redis.del(key)
    } catch (error) {
      logger.warn('⚠️ Redis del error', { error: error.message })
    }
  },
  
  async quit() {
    if (redis) {
      try {
        await redis.quit()
      } catch (error) {
        logger.warn('⚠️ Redis quit error', { error: error.message })
      }
    }
  }
}

export default redisWrapper

