package com.example.dibi_android.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.dibi_android.data.model.User
import com.google.gson.Gson

/**
 * 🔐 SESSION MANAGER - Gestion des sessions utilisateur
 */
class SessionManager(context: Context) {
    
    companion object {
        private const val PREF_NAME = "dibi_session"
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_USER = "user_data"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val TAG = "SessionManager"
    }
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    
    /**
     * Sauvegarder la session utilisateur
     */
    fun saveSession(token: String, user: User) {
        Log.d(TAG, "💾 Sauvegarde session pour: ${user.phoneNumber ?: user.email}")
        
        prefs.edit().apply {
            putString(KEY_TOKEN, token)
            putString(KEY_USER, gson.toJson(user))
            putBoolean(KEY_IS_LOGGED_IN, true)
            apply()
        }
        
        Log.d(TAG, "✅ Session sauvegardée")
    }
    
    /**
     * Récupérer le token d'authentification
     */
    fun getToken(): String? {
        return prefs.getString(KEY_TOKEN, null)
    }
    
    /**
     * Récupérer les données utilisateur
     */
    fun getUser(): User? {
        val userJson = prefs.getString(KEY_USER, null)
        return if (userJson != null) {
            try {
                gson.fromJson(userJson, User::class.java)
            } catch (e: Exception) {
                Log.e(TAG, "❌ Erreur parsing user data", e)
                null
            }
        } else {
            null
        }
    }
    
    /**
     * Vérifier si l'utilisateur est connecté
     */
    fun isLoggedIn(): Boolean {
        val isLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
        val token = getToken()
        val user = getUser()
        
        return isLoggedIn && token != null && user != null
    }
    
    /**
     * Déconnexion - Supprimer toutes les données de session
     */
    fun logout() {
        Log.d(TAG, "🚪 Déconnexion utilisateur")
        
        prefs.edit().apply {
            remove(KEY_TOKEN)
            remove(KEY_USER)
            putBoolean(KEY_IS_LOGGED_IN, false)
            apply()
        }
        
        Log.d(TAG, "✅ Session supprimée")
    }
    
    /**
     * Mettre à jour les données utilisateur
     */
    fun updateUser(user: User) {
        Log.d(TAG, "🔄 Mise à jour données utilisateur")
        
        prefs.edit().apply {
            putString(KEY_USER, gson.toJson(user))
            apply()
        }
    }
    
    /**
     * Vérifier si l'onboarding est terminé
     */
    fun isOnboardingCompleted(): Boolean {
        return getUser()?.onboardingCompleted ?: false
    }
    
    /**
     * Marquer l'onboarding comme complété
     */
    fun setOnboardingCompleted(completed: Boolean) {
        val user = getUser()
        if (user != null) {
            val updatedUser = user.copy(onboardingCompleted = completed)
            updateUser(updatedUser)
            Log.d(TAG, "✅ Onboarding marqué comme: $completed")
        }
    }
    
    /**
     * Récupérer l'ID utilisateur
     */
    fun getUserId(): String? {
        return getUser()?.id
    }
    
    /**
     * Vérifier si l'utilisateur est premium
     */
    fun isPremium(): Boolean {
        return getUser()?.isPremium ?: false
    }
}