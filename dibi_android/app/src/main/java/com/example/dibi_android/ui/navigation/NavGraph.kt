package com.example.dibi_android.ui.navigation

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import kotlinx.coroutines.launch
import com.example.dibi_android.data.local.SessionManager
import com.example.dibi_android.data.remote.ApiClient
import com.example.dibi_android.data.remote.UpdatePreferencesRequest
import com.example.dibi_android.data.model.NotificationSettings
import com.example.dibi_android.ui.screens.auth.LoginChoiceScreen
import com.example.dibi_android.ui.screens.auth.LoginScreen
import com.example.dibi_android.ui.screens.auth.PhoneAuthScreen
import com.example.dibi_android.ui.screens.home.HomeScreen
import com.example.dibi_android.ui.screens.onboarding.OnboardingScreen
import com.example.dibi_android.ui.screens.onboarding.NotificationTimeScreen
import com.example.dibi_android.ui.screens.profile.ProfileScreen
import com.example.dibi_android.ui.screens.content.ContentDetailScreen
import com.example.dibi_android.ui.screens.splash.SplashScreen

/**
 * 🗺️ NAVIGATION GRAPH - Gestion de la navigation
 */

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object LoginChoice : Screen("login_choice")
    object LoginGoogle : Screen("login_google")
    object LoginPhone : Screen("login_phone")
    object Onboarding : Screen("onboarding")
    object NotificationTime : Screen("notification_time")
    object Home : Screen("home")
    object ContentDetail : Screen("content_detail")
    object Profile : Screen("profile")
}

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Splash.route
) {
    val TAG = "NavGraph"

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Splash Screen
        composable(Screen.Splash.route) {
            Log.d(TAG, "📍 Navigation: Splash")
            SplashScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.LoginChoice.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        // Login Choice - Choix de la méthode de connexion
        composable(Screen.LoginChoice.route) {
            Log.d(TAG, "📍 Navigation: LoginChoice")
            LoginChoiceScreen(
                onGoogleSignIn = {
                    navController.navigate(Screen.LoginGoogle.route)
                },
                onPhoneSignIn = {
                    navController.navigate(Screen.LoginPhone.route)
                }
            )
        }

        // Login avec Google
        composable(Screen.LoginGoogle.route) {
            Log.d(TAG, "📍 Navigation: LoginGoogle")
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Onboarding.route) {
                        popUpTo(Screen.LoginChoice.route) { inclusive = true }
                    }
                },
                onGoogleSignIn = {
                    Log.d(TAG, "🔐 Google Sign-In déclenché")
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // Login avec téléphone
        composable(Screen.LoginPhone.route) {
            Log.d(TAG, "📍 Navigation: LoginPhone")
            PhoneAuthScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Onboarding.route) {
                        popUpTo(Screen.LoginChoice.route) { inclusive = true }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // Onboarding - Sélection thèmes
        composable(Screen.Onboarding.route) {
            Log.d(TAG, "📍 Navigation: Onboarding")
            val context = LocalContext.current
            val sessionManager = remember { SessionManager(context) }
            val scope = rememberCoroutineScope()
            
            // TODO: Récupérer les thèmes depuis le ViewModel
            val mockThemes = listOf(
                com.example.dibi_android.data.model.Theme(1, "Histoire", "Découvre l'histoire de l'Afrique de l'Ouest", null),
                com.example.dibi_android.data.model.Theme(2, "Culture", "Explore la richesse culturelle", null),
                com.example.dibi_android.data.model.Theme(3, "Personnalités", "Rencontre les grandes figures", null)
            )
            
            OnboardingScreen(
                themes = mockThemes,
                onComplete = { selectedThemes ->
                    Log.d(TAG, "✅ Thèmes sélectionnés: $selectedThemes")
                    // Sauvegarder temporairement les thèmes
                    scope.launch {
                        try {
                            val userId = sessionManager.getUserId()
                            if (userId != null) {
                                val response = ApiClient.dibiService.updateUserPreferences(
                                    UpdatePreferencesRequest(selectedThemes)
                                )
                                if (response.isSuccessful) {
                                    Log.d(TAG, "✅ Préférences sauvegardées")
                                } else {
                                    Log.e(TAG, "❌ Erreur sauvegarde préférences: ${response.code()}")
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "❌ Erreur sauvegarde préférences", e)
                        }
                    }
                    navController.navigate(Screen.NotificationTime.route)
                }
            )
        }

        // Onboarding - Heure notification
        composable(Screen.NotificationTime.route) {
            Log.d(TAG, "📍 Navigation: NotificationTime")
            val context = LocalContext.current
            val sessionManager = remember { SessionManager(context) }
            val scope = rememberCoroutineScope()
            
            NotificationTimeScreen(
                onComplete = { hour, minute ->
                    Log.d(TAG, "✅ Heure configurée: $hour:$minute")
                    // Sauvegarder les paramètres de notification et marquer onboarding comme complété
                    scope.launch {
                        try {
                            val userId = sessionManager.getUserId()
                            if (userId != null) {
                                val response = ApiClient.dibiService.updateNotificationSettings(
                                    NotificationSettings(
                                        userId = userId,
                                        enabled = true,
                                        preferredHour = hour,
                                        preferredMinute = minute
                                    )
                                )
                                if (response.isSuccessful) {
                                    Log.d(TAG, "✅ Paramètres notification sauvegardés")
                                    // Marquer l'onboarding comme complété
                                    sessionManager.setOnboardingCompleted(true)
                                } else {
                                    Log.e(TAG, "❌ Erreur sauvegarde notification: ${response.code()}")
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "❌ Erreur sauvegarde notification", e)
                        }
                    }
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.LoginChoice.route) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        // Home
        composable(Screen.Home.route) {
            Log.d(TAG, "📍 Navigation: Home")
            val context = LocalContext.current
            val sessionManager = remember { SessionManager(context) }
            val scope = rememberCoroutineScope()
            
            var content by remember { mutableStateOf<com.example.dibi_android.data.model.Content?>(null) }
            var isLoading by remember { mutableStateOf(true) }
            
            // Charger le contenu au démarrage
            LaunchedEffect(Unit) {
                scope.launch {
                    try {
                        Log.d(TAG, "📥 Chargement contenu quotidien...")
                        val response = ApiClient.dibiService.getDailyContent()
                        if (response.isSuccessful) {
                            content = response.body()
                            Log.d(TAG, "✅ Contenu chargé: ${content?.title}")
                        } else {
                            Log.e(TAG, "❌ Erreur chargement contenu: ${response.code()}")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "❌ Erreur réseau contenu", e)
                    } finally {
                        isLoading = false
                    }
                }
            }
            
            HomeScreen(
                content = content,
                isLoading = isLoading,
                isPremium = sessionManager.isPremium(),
                onLike = {
                    Log.d(TAG, "👍 Like depuis Home")
                    content?.let { c ->
                        scope.launch {
                            try {
                                val response = ApiClient.dibiService.interactWithContent(
                                    c.id,
                                    com.example.dibi_android.data.remote.InteractionRequest(liked = true)
                                )
                                if (response.isSuccessful) {
                                    Log.d(TAG, "✅ Like enregistré")
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "❌ Erreur like", e)
                            }
                        }
                    }
                },
                onDislike = {
                    Log.d(TAG, "👎 Dislike depuis Home")
                    content?.let { c ->
                        scope.launch {
                            try {
                                val response = ApiClient.dibiService.interactWithContent(
                                    c.id,
                                    com.example.dibi_android.data.remote.InteractionRequest(liked = false)
                                )
                                if (response.isSuccessful) {
                                    Log.d(TAG, "✅ Dislike enregistré")
                                    // Charger un nouveau contenu
                                    isLoading = true
                                    val newResponse = ApiClient.dibiService.getDailyContent()
                                    if (newResponse.isSuccessful) {
                                        content = newResponse.body()
                                    }
                                    isLoading = false
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "❌ Erreur dislike", e)
                                isLoading = false
                            }
                        }
                    }
                },
                onShare = {
                    Log.d(TAG, "📤 Partage depuis Home")
                    content?.let { c ->
                        scope.launch {
                            try {
                                val response = ApiClient.dibiService.interactWithContent(
                                    c.id,
                                    com.example.dibi_android.data.remote.InteractionRequest(liked = null, shared = true)
                                )
                                if (response.isSuccessful) {
                                    Log.d(TAG, "✅ Partage enregistré")
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "❌ Erreur partage", e)
                            }
                        }
                    }
                },
                onRefresh = {
                    Log.d(TAG, "🔄 Rafraîchissement depuis Home")
                    scope.launch {
                        isLoading = true
                        try {
                            val response = ApiClient.dibiService.getDailyContent()
                            if (response.isSuccessful) {
                                content = response.body()
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "❌ Erreur rafraîchissement", e)
                        } finally {
                            isLoading = false
                        }
                    }
                },
                onProfileClick = {
                    navController.navigate(Screen.Profile.route)
                },
                onContentClick = {
                    navController.navigate(Screen.ContentDetail.route)
                },
                onReconnect = {
                    Log.d(TAG, "🔄 Reconnexion manuelle depuis Home")
                    scope.launch {
                        try {
                            val user = sessionManager.getUser()
                            if (user != null) {
                                val response = ApiClient.authService.reconnect(
                                    com.example.dibi_android.data.remote.ReconnectRequest(
                                        phoneNumber = user.phoneNumber,
                                        email = user.email
                                    )
                                )
                                if (response.isSuccessful && response.body()?.success == true) {
                                    val authResponse = response.body()!!
                                    if (authResponse.user != null && authResponse.token != null) {
                                        sessionManager.saveSession(authResponse.token, authResponse.user)
                                        Log.d(TAG, "✅ Reconnexion réussie, rechargement contenu")
                                        // Recharger le contenu
                                        isLoading = true
                                        val contentResponse = ApiClient.dibiService.getDailyContent()
                                        if (contentResponse.isSuccessful) {
                                            content = contentResponse.body()
                                        }
                                        isLoading = false
                                    }
                                } else {
                                    Log.e(TAG, "❌ Reconnexion échouée")
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "❌ Erreur reconnexion", e)
                        }
                    }
                }
            )
        }

        // Content Detail
        composable(Screen.ContentDetail.route) {
            Log.d(TAG, "📍 Navigation: ContentDetail")
            // TODO: Récupérer le contenu depuis le ViewModel
            // ContentDetailScreen(...)
        }

        // Profile
        composable(Screen.Profile.route) {
            Log.d(TAG, "📍 Navigation: Profile")
            val context = LocalContext.current
            val sessionManager = remember { SessionManager(context) }
            val scope = rememberCoroutineScope()
            
            var userStats by remember { mutableStateOf<com.example.dibi_android.data.model.UserStats?>(null) }
            var isLoading by remember { mutableStateOf(true) }
            
            // Charger les stats au démarrage
            LaunchedEffect(Unit) {
                scope.launch {
                    try {
                        Log.d(TAG, "📥 Chargement stats utilisateur...")
                        val response = ApiClient.dibiService.getUserProfile()
                        if (response.isSuccessful) {
                            userStats = response.body()
                            Log.d(TAG, "✅ Stats chargées")
                        } else {
                            Log.e(TAG, "❌ Erreur chargement stats: ${response.code()}")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "❌ Erreur réseau stats", e)
                    } finally {
                        isLoading = false
                    }
                }
            }
            
            ProfileScreen(
                userStats = userStats,
                isLoading = isLoading,
                onBack = {
                    navController.popBackStack()
                },
                onPremiumClick = {
                    Log.d(TAG, "⭐ Premium cliqué depuis Profile")
                    // TODO: Implémenter l'achat Premium
                },
                onNotificationSettingsClick = {
                    Log.d(TAG, "🔔 Paramètres notifications depuis Profile")
                    // TODO: Naviguer vers écran paramètres notifications
                },
                onLogout = {
                    Log.d(TAG, "🚪 Déconnexion depuis Profile")
                    sessionManager.logout()
                    navController.navigate(Screen.LoginChoice.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
