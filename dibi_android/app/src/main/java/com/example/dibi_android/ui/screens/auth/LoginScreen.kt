package com.example.dibi_android.ui.screens.auth

import android.app.Activity
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import com.example.dibi_android.data.remote.ApiClient
import com.example.dibi_android.data.remote.GoogleAuthRequest

/**
 * Fonction pour authentifier avec le backend
 */
private suspend fun authenticateWithBackend(idToken: String): com.example.dibi_android.data.remote.AuthResponse {
    val response = ApiClient.authService.authenticateWithGoogle(GoogleAuthRequest(idToken))
    
    return if (response.isSuccessful) {
        response.body() ?: com.example.dibi_android.data.remote.AuthResponse(
            success = false,
            user = null,
            token = null,
            error = "Réponse vide du serveur"
        )
    } else {
        com.example.dibi_android.data.remote.AuthResponse(
            success = false,
            user = null,
            token = null,
            error = "Erreur serveur: ${response.code()}"
        )
    }
}

/**
 * 🔐 LOGIN SCREEN - Écran de connexion avec Google
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onBack: () -> Unit
) {
    val TAG = "LoginScreen"
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    // Configuration Google Sign-In
    val googleSignInOptions = remember {
        GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken("412727482680-te2t23nurhdrh99lt7bntj0k0cid1mti.apps.googleusercontent.com")
            .requestEmail()
            .build()
    }
    
    val googleSignInClient = remember {
        GoogleSignIn.getClient(context, googleSignInOptions)
    }
    
    // Launcher pour Google Sign-In
    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                val idToken = account.idToken
                
                Log.d(TAG, "✅ Google Sign-In réussi: ${account.email}")
                Log.d(TAG, "🔑 ID Token: ${idToken?.take(50)}...")
                
                if (idToken != null) {
                    // Envoyer le token au backend
                    scope.launch {
                        try {
                            isLoading = true
                            
                            // Appel API backend
                            val response = authenticateWithBackend(idToken)
                            
                            if (response.success && response.user != null) {
                                Log.d(TAG, "✅ Authentification backend réussie: ${response.user.fullName}")
                                // TODO: Stocker le token et les infos user
                                onLoginSuccess()
                            } else {
                                Log.e(TAG, "❌ Erreur backend: ${response.error}")
                                errorMessage = response.error ?: "Erreur d'authentification"
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "❌ Erreur authentification backend", e)
                            errorMessage = "Erreur de connexion au serveur"
                        } finally {
                            isLoading = false
                        }
                    }
                } else {
                    Log.e(TAG, "❌ Pas d'ID token reçu")
                    errorMessage = "Erreur d'authentification Google"
                }
            } catch (e: ApiException) {
                Log.e(TAG, "❌ Google Sign-In échoué", e)
                errorMessage = "Connexion Google échouée"
                isLoading = false
            }
        } else {
            Log.d(TAG, "🚫 Google Sign-In annulé")
            isLoading = false
        }
    }
    
    LaunchedEffect(Unit) {
        Log.d(TAG, "📱 LoginScreen affiché")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Connexion Google") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retour"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            color = MaterialTheme.colorScheme.background
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Logo
            Text(
                text = "🌍",
                fontSize = 80.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Titre
            Text(
                text = "DIBI",
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Sous-titre
            Text(
                text = "Découvre l'Afrique de l'Ouest",
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Description
            Text(
                text = "Chaque jour, une nouvelle histoire, une nouvelle découverte sur la culture et l'histoire de l'Afrique de l'Ouest.",
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Bouton Google Sign-In
            Button(
                onClick = {
                    Log.d(TAG, "🔐 Tentative de connexion Google")
                    isLoading = true
                    errorMessage = null
                    
                    val signInIntent = googleSignInClient.signInIntent
                    googleSignInLauncher.launch(signInIntent)
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        // Icon Google (à remplacer par une vraie icône)
                        Text(text = "G", fontSize = 24.sp, modifier = Modifier.padding(end = 12.dp))
                        Text(
                            text = "Continuer avec Google",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Message d'erreur
            errorMessage?.let { message ->
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Conditions d'utilisation
            Text(
                text = "En continuant, tu acceptes nos Conditions d'utilisation et notre Politique de confidentialité",
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    }
    }
}
