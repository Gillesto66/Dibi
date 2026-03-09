package com.example.dibi_android.data.remote

import android.content.Context
import android.util.Log
import com.example.dibi_android.BuildConfig
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

/**
 * 🌐 API CLIENT - Client Retrofit singleton optimisé pour ngrok
 */

// Data class pour la réponse health
data class HealthResponse(
    val status: String,
    val timestamp: String
)

// Interface pour le health check
interface HealthApiService {
    @GET("health")
    suspend fun checkHealth(): Response<HealthResponse>
}

object ApiClient {
    private const val TAG = "ApiClient"
    private var appContext: Context? = null
    
    /**
     * Initialiser ApiClient avec le contexte de l'application
     * À appeler depuis MainActivity.onCreate()
     */
    fun init(context: Context) {
        appContext = context.applicationContext
        Log.d(TAG, "🔧 ApiClient initialisé avec contexte")
    }
    
    // Client OkHttp optimisé pour ngrok
    private val okHttpClient: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor { message ->
            Log.d(TAG, message)
        }.apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        
        OkHttpClient.Builder()
            // ⚡ FORCER HTTP/1.1 pour éviter les problèmes HTTP/2 avec ngrok
            .protocols(listOf(Protocol.HTTP_1_1))
            
            // 🔒 Configuration de sécurité compatible avec ngrok
            .connectionSpecs(listOf(
                ConnectionSpec.MODERN_TLS,
                ConnectionSpec.COMPATIBLE_TLS
            ))
            
            // ⏱️ Timeouts augmentés pour la latence ngrok
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            
            // 🔄 Retry automatique
            .retryOnConnectionFailure(true)
            
            // 📝 Logging
            .addInterceptor(loggingInterceptor)
            
            // 🔧 Intercepteur pour ajouter les headers ngrok et le token d'authentification
            .addInterceptor { chain ->
                val requestBuilder = chain.request().newBuilder()
                    .addHeader("ngrok-skip-browser-warning", "true")
                    .addHeader("User-Agent", "Dibi-Android/${BuildConfig.VERSION_NAME}")
                
                // Ajouter le token si disponible
                appContext?.let { ctx ->
                    val token = ctx.getSharedPreferences("dibi_session", Context.MODE_PRIVATE)
                        .getString("auth_token", null)
                    
                    if (token != null) {
                        requestBuilder.addHeader("Authorization", "Bearer $token")
                        Log.d(TAG, "🔑 Token ajouté aux headers")
                    }
                }
                
                val request = requestBuilder.build()
                
                try {
                    val response = chain.proceed(request)
                    Log.d(TAG, "✅ Requête réussie: ${request.url} - Status: ${response.code}")
                    response
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Erreur requête: ${request.url}", e)
                    throw e
                }
            }
            
            .build()
    }
    
    // Instance Retrofit pour les API (/api/*)
    private val retrofit: Retrofit by lazy {
        val baseUrl = BuildConfig.API_BASE_URL.let {
            if (it.endsWith("/")) it else "$it/"
        }
        Log.d(TAG, "🔧 Initialisation Retrofit avec URL: ${baseUrl}api/")
        
        Retrofit.Builder()
            .baseUrl("${baseUrl}api/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    
    // Instance Retrofit pour le health check (racine)
    private val retrofitRoot: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    
    // Service d'authentification
    val authService: AuthApiService by lazy {
        retrofit.create(AuthApiService::class.java)
    }
    
    // Service Dibi (pour les contenus)
    val dibiService: DibiApiService by lazy {
        retrofit.create(DibiApiService::class.java)
    }
    
    // Service Health (pour le splash screen)
    val healthService: HealthApiService by lazy {
        retrofitRoot.create(HealthApiService::class.java)
    }
}
