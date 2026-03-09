package com.example.dibi_android.ui.screens.auth

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.dibi_android.data.remote.ApiClient
import com.example.dibi_android.data.remote.PhoneAuthRequest
import com.example.dibi_android.data.local.SessionManager

/**
 * 📱 PHONE AUTH SCREEN - Authentification par numéro de téléphone
 */

enum class AuthStep {
    PHONE_INPUT,
    CODE_VERIFICATION,
    LOADING
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneAuthScreen(
    onLoginSuccess: () -> Unit,
    onBack: () -> Unit
) {
    val TAG = "PhoneAuthScreen"
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessionManager = remember { SessionManager(context) }
    
    var authStep by remember { mutableStateOf(AuthStep.PHONE_INPUT) }
    var phoneNumber by remember { mutableStateOf("") }
    var verificationCode by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var countdown by remember { mutableStateOf(0) }

    // Fonction pour envoyer le code de vérification
    suspend fun sendVerificationCode(phone: String): Boolean {
        return try {
            Log.d(TAG, "📱 Envoi code de vérification à: $phone")
            
            val response = ApiClient.authService.sendPhoneVerification(PhoneAuthRequest(phone))
            
            if (response.isSuccessful) {
                Log.d(TAG, "✅ Code envoyé avec succès")
                true
            } else {
                Log.e(TAG, "❌ Erreur envoi code: ${response.code()} - ${response.message()}")
                errorMessage = "Erreur serveur: ${response.code()}"
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erreur réseau lors de l'envoi", e)
            errorMessage = "Erreur de connexion: ${e.message}"
            false
        }
    }

    // Fonction pour vérifier le code
    suspend fun verifyCode(phone: String, code: String): Boolean {
        return try {
            Log.d(TAG, "🔐 Vérification code: $code pour $phone")
            errorMessage = null // Reset error avant l'appel
            
            val response = ApiClient.authService.verifyPhoneCode(PhoneAuthRequest(phone, code))
            
            Log.d(TAG, "📡 Réponse reçue: code=${response.code()}, success=${response.isSuccessful}")
            
            if (response.isSuccessful && response.body()?.success == true) {
                Log.d(TAG, "✅ Code vérifié avec succès")
                
                // Sauvegarder la session
                val authResponse = response.body()!!
                if (authResponse.user != null && authResponse.token != null) {
                    sessionManager.saveSession(authResponse.token, authResponse.user)
                    Log.d(TAG, "💾 Session sauvegardée")
                }
                
                true
            } else {
                val errorMsg = response.body()?.error ?: "Code invalide"
                Log.e(TAG, "❌ Vérification échouée: $errorMsg")
                errorMessage = errorMsg
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erreur vérification", e)
            errorMessage = "Erreur de connexion: ${e.message}"
            false
        }
    }

    // Countdown pour renvoyer le code
    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000)
            countdown--
        }
    }

    LaunchedEffect(Unit) {
        Log.d(TAG, "📱 PhoneAuthScreen affiché")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Connexion par téléphone") },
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

            Text(
                text = "Découvre l'Afrique de l'Ouest",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            when (authStep) {
                AuthStep.PHONE_INPUT -> {
                    // Étape 1: Saisie du numéro
                    Text(
                        text = "Connecte-toi avec ton numéro",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { 
                            phoneNumber = it.filter { char -> char.isDigit() || char == '+' }
                            errorMessage = null
                        },
                        label = { Text("Numéro de téléphone") },
                        placeholder = { Text("+33 6 12 34 56 78") },
                        leadingIcon = {
                            Icon(Icons.Default.Phone, contentDescription = null)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (phoneNumber.length >= 10) {
                                scope.launch {
                                    isLoading = true
                                    errorMessage = null
                                    
                                    val success = sendVerificationCode(phoneNumber)
                                    
                                    if (success) {
                                        authStep = AuthStep.CODE_VERIFICATION
                                        countdown = 60
                                    } else {
                                        errorMessage = "Erreur d'envoi du code"
                                    }
                                    
                                    isLoading = false
                                }
                            } else {
                                errorMessage = "Numéro de téléphone invalide"
                            }
                        },
                        enabled = !isLoading && phoneNumber.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("Envoyer le code", fontSize = 16.sp)
                        }
                    }
                }

                AuthStep.CODE_VERIFICATION -> {
                    // Étape 2: Vérification du code
                    Text(
                        text = "Code de vérification",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Nous avons envoyé un code à\n$phoneNumber",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    OutlinedTextField(
                        value = verificationCode,
                        onValueChange = { 
                            verificationCode = it.filter { char -> char.isDigit() }
                            errorMessage = null
                        },
                        label = { Text("Code de vérification") },
                        placeholder = { Text("123456") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            Log.d(TAG, "🔘 Bouton Vérifier cliqué - code: $verificationCode")
                            if (verificationCode.length == 6) {
                                scope.launch {
                                    isLoading = true
                                    errorMessage = null
                                    
                                    Log.d(TAG, "🚀 Lancement vérification...")
                                    val success = verifyCode(phoneNumber, verificationCode)
                                    
                                    if (success) {
                                        Log.d(TAG, "✅ Vérification réussie, navigation...")
                                        onLoginSuccess()
                                    } else {
                                        Log.e(TAG, "❌ Vérification échouée")
                                        // errorMessage est déjà défini dans verifyCode
                                    }
                                    
                                    isLoading = false
                                }
                            } else {
                                Log.w(TAG, "⚠️ Code invalide: ${verificationCode.length} chiffres")
                                errorMessage = "Le code doit contenir 6 chiffres"
                            }
                        },
                        enabled = !isLoading && verificationCode.length == 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("Vérifier", fontSize = 16.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Bouton renvoyer le code
                    TextButton(
                        onClick = {
                            if (countdown == 0) {
                                scope.launch {
                                    val success = sendVerificationCode(phoneNumber)
                                    if (success) {
                                        countdown = 60
                                    }
                                }
                            }
                        },
                        enabled = countdown == 0
                    ) {
                        Text(
                            if (countdown > 0) "Renvoyer dans ${countdown}s" else "Renvoyer le code"
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Bouton retour
                    TextButton(
                        onClick = {
                            authStep = AuthStep.PHONE_INPUT
                            verificationCode = ""
                            errorMessage = null
                        }
                    ) {
                        Text("Modifier le numéro")
                    }
                }

                AuthStep.LOADING -> {
                    CircularProgressIndicator()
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