package com.example.dibi_android.ui.screens.splash

import android.util.Log
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.dibi_android.BuildConfig
import com.example.dibi_android.data.remote.ApiClient
import com.example.dibi_android.data.remote.ReconnectRequest
import com.example.dibi_android.data.local.SessionManager

/**
 * 🚀 SPLASH SCREEN - Écran de démarrage avec vérification backend et reconnexion automatique
 */

enum class ConnectionState {
    CHECKING,
    RECONNECTING,
    CONNECTED,
    ERROR,
    RETRY
}

@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit = {}
) {
    val TAG = "SplashScreen"
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    
    var connectionState by remember { mutableStateOf(ConnectionState.CHECKING) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryCount by remember { mutableStateOf(0) }
    
    // Animation pour le logo
    val infiniteTransition = rememberInfiniteTransition(label = "splash_animation")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_scale"
    )
    
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_alpha"
    )

    // Fonction pour vérifier la santé du backend
    suspend fun checkBackendHealth(): Boolean {
        return try {
            Log.d(TAG, "🔍 Vérification connexion backend...")
            
            val response = ApiClient.healthService.checkHealth()
            
            if (response.isSuccessful) {
                val healthData = response.body()
                Log.d(TAG, "✅ Backend connecté: ${healthData?.status}")
                Log.d(TAG, "⏰ Timestamp: ${healthData?.timestamp}")
                true
            } else {
                Log.e(TAG, "❌ Backend erreur HTTP: ${response.code()}")
                errorMessage = "Erreur serveur: ${response.code()}"
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erreur connexion backend", e)
            errorMessage = "Erreur de connexion: ${e.message}"
            false
        }
    }
    
    // Fonction pour tenter une reconnexion automatique
    suspend fun tryAutoReconnect(): Boolean {
        val user = sessionManager.getUser()
        if (user == null) {
            Log.d(TAG, "⚠️ Pas de session sauvegardée")
            return false
        }
        
        return try {
            Log.d(TAG, "🔄 Tentative reconnexion automatique...")
            connectionState = ConnectionState.RECONNECTING
            
            val response = ApiClient.authService.reconnect(
                ReconnectRequest(
                    phoneNumber = user.phoneNumber,
                    email = user.email
                )
            )
            
            if (response.isSuccessful && response.body()?.success == true) {
                val authResponse = response.body()!!
                if (authResponse.user != null && authResponse.token != null) {
                    sessionManager.saveSession(authResponse.token, authResponse.user)
                    Log.d(TAG, "✅ Reconnexion automatique réussie")
                    true
                } else {
                    Log.e(TAG, "❌ Données de reconnexion invalides")
                    false
                }
            } else {
                Log.e(TAG, "❌ Reconnexion échouée: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erreur reconnexion", e)
            false
        }
    }

    // Effet pour vérifier la connexion au démarrage
    LaunchedEffect(retryCount) {
        Log.d(TAG, "🚀 SplashScreen démarré (tentative ${retryCount + 1})")
        connectionState = ConnectionState.CHECKING
        errorMessage = null
        
        // Délai minimum pour voir le splash
        delay(1500)
        
        val isConnected = checkBackendHealth()
        
        if (isConnected) {
            // Backend connecté, vérifier si on peut se reconnecter automatiquement
            if (sessionManager.isLoggedIn()) {
                val reconnected = tryAutoReconnect()
                if (reconnected) {
                    connectionState = ConnectionState.CONNECTED
                    Log.d(TAG, "✅ Reconnexion OK, navigation vers Home")
                    delay(500)
                    onNavigateToHome()
                    return@LaunchedEffect
                }
            }
            
            // Pas de session ou reconnexion échouée, aller au login
            connectionState = ConnectionState.CONNECTED
            Log.d(TAG, "✅ Connexion backend OK, navigation vers Login")
            delay(500)
            onNavigateToLogin()
        } else {
            connectionState = ConnectionState.ERROR
            errorMessage = "Impossible de se connecter au serveur"
            Log.e(TAG, "❌ Connexion backend échouée")
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            
            // Logo animé
            Text(
                text = "🌍",
                fontSize = 120.sp,
                modifier = Modifier
                    .scale(scale)
                    .alpha(alpha)
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Titre
            Text(
                text = "DIBI",
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "Découvre l'Afrique de l'Ouest",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            // État de la connexion
            when (connectionState) {
                ConnectionState.CHECKING -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Connexion au serveur...",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                ConnectionState.RECONNECTING -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Reconnexion en cours...",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                ConnectionState.CONNECTED -> {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Connecté",
                        tint = Color.Green,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Serveur connecté ✅",
                        fontSize = 14.sp,
                        color = Color.Green,
                        fontWeight = FontWeight.Medium
                    )
                }
                
                ConnectionState.ERROR -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Erreur",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(48.dp)
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text(
                            text = "Connexion échouée",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        errorMessage?.let { message ->
                            Text(
                                text = message,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text(
                            text = "Vérifiez que le backend est démarré\net que ngrok fonctionne",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        Button(
                            onClick = {
                                Log.d(TAG, "🔄 Retry connexion backend")
                                retryCount++
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("Réessayer")
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        OutlinedButton(
                            onClick = {
                                Log.d(TAG, "⏭️ Continuer sans backend (mode offline)")
                                onNavigateToLogin()
                            }
                        ) {
                            Text("Continuer quand même")
                        }
                    }
                }
                
                ConnectionState.RETRY -> {
                    // État intermédiaire pour futures évolutions
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            // Informations de debug en bas
            Text(
                text = "Backend: ${BuildConfig.API_BASE_URL}",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}
