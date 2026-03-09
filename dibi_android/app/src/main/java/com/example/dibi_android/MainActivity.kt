package com.example.dibi_android

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.dibi_android.data.remote.ApiClient
import com.example.dibi_android.ui.navigation.NavGraph
import com.example.dibi_android.ui.navigation.Screen
import com.example.dibi_android.ui.theme.Dibi_androidTheme

/**
 * 🚀 MAIN ACTIVITY - Point d'entrée de l'application
 */
class MainActivity : ComponentActivity() {
    
    companion object {
        private const val TAG = "MainActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        Log.d(TAG, "🚀 Application Dibi démarrée")
        
        // Initialiser ApiClient avec le contexte
        ApiClient.init(this)
        
        enableEdgeToEdge()
        
        setContent {
            Dibi_androidTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    
                    // Déterminer l'écran de départ
                    val startDestination = determineStartDestination()
                    
                    Log.d(TAG, "📍 Écran de départ: $startDestination")
                    
                    NavGraph(
                        navController = navController,
                        startDestination = startDestination
                    )
                }
            }
        }
    }

    /**
     * Détermine l'écran de départ en fonction de l'état de l'utilisateur
     */
    private fun determineStartDestination(): String {
        // TODO: Vérifier si l'utilisateur est connecté
        // TODO: Vérifier si l'onboarding est terminé
        
        // Toujours commencer par Splash pour vérifier la connexion backend
        return Screen.Splash.route
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "📱 onStart")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "📱 onResume")
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "📱 onPause")
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "📱 onStop")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "📱 onDestroy")
    }
}