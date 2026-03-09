package com.example.dibi_android.ui.screens.content

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dibi_android.data.model.Content
import com.example.dibi_android.data.remote.DibiApiService
import com.example.dibi_android.data.remote.InteractionRequest
import com.example.dibi_android.util.AdManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 🎯 CONTENT VIEWMODEL - Gestion de l'affichage du contenu
 * 
 * Responsabilités :
 * - Charger le contenu du jour
 * - Gérer les interactions (like/dislike/share)
 * - Afficher les publicités (si non premium)
 * - Générer l'image de partage
 */
class ContentViewModel(
    private val apiService: DibiApiService,
    private val adManager: AdManager,
    private val isPremium: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow<ContentUiState>(ContentUiState.Loading)
    val uiState: StateFlow<ContentUiState> = _uiState.asStateFlow()

    private var contentViewCount = 0

    init {
        loadDailyContent()
    }

    /**
     * Charge le contenu du jour personnalisé
     */
    fun loadDailyContent() {
        viewModelScope.launch {
            _uiState.value = ContentUiState.Loading

            try {
                val response = apiService.getDailyContent()

                if (response.isSuccessful && response.body() != null) {
                    val content = response.body()!!
                    _uiState.value = ContentUiState.Success(content)
                    
                    // Incrémenter le compteur de vues
                    contentViewCount++
                    
                    // Afficher un interstitiel tous les 3 contenus (si non premium)
                    if (!isPremium && contentViewCount % 3 == 0) {
                        adManager.showInterstitial()
                    }
                } else {
                    _uiState.value = ContentUiState.Error("Aucun contenu disponible")
                }
            } catch (e: Exception) {
                _uiState.value = ContentUiState.Error(e.message ?: "Erreur réseau")
            }
        }
    }

    /**
     * Enregistre un like/dislike
     */
    fun onLikeDislike(contentId: String, liked: Boolean) {
        viewModelScope.launch {
            try {
                val response = apiService.interactWithContent(
                    contentId,
                    InteractionRequest(liked = liked)
                )

                if (response.isSuccessful) {
                    // Mettre à jour l'état local
                    val currentState = _uiState.value
                    if (currentState is ContentUiState.Success) {
                        _uiState.value = currentState.copy(
                            userLiked = liked
                        )
                    }
                }
            } catch (e: Exception) {
                // Gérer l'erreur silencieusement ou afficher un toast
            }
        }
    }

    /**
     * Génère une image de partage et lance l'intent de partage
     */
    fun onShare(contentId: String, onImageReady: (String) -> Unit) {
        viewModelScope.launch {
            try {
                // Enregistrer l'interaction de partage
                apiService.interactWithContent(
                    contentId,
                    InteractionRequest(liked = null, shared = true)
                )

                // Générer l'image (ou utiliser celle existante)
                val response = apiService.generateShareImage(contentId)
                
                if (response.isSuccessful && response.body() != null) {
                    val imageUrl = response.body()!!.imageUrl
                    onImageReady(imageUrl)
                }
            } catch (e: Exception) {
                // Fallback : partager le texte uniquement
                onImageReady("")
            }
        }
    }

    /**
     * Charge le contenu suivant
     */
    fun loadNextContent() {
        loadDailyContent()
    }
}

/**
 * États UI possibles
 */
sealed class ContentUiState {
    object Loading : ContentUiState()
    data class Success(
        val content: Content,
        val userLiked: Boolean? = null
    ) : ContentUiState()
    data class Error(val message: String) : ContentUiState()
}
