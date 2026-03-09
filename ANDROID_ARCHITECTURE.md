# 📱 ARCHITECTURE ANDROID DIBI

## 📁 Structure de dossiers

```
dibi_android/app/src/main/java/com/example/dibi_android/
├── data/
│   ├── model/
│   │   ├── Content.kt
│   │   ├── Theme.kt
│   │   ├── User.kt
│   │   └── Interaction.kt
│   ├── repository/
│   │   ├── ContentRepository.kt
│   │   ├── UserRepository.kt
│   │   └── AuthRepository.kt
│   ├── remote/
│   │   ├── DibiApiService.kt
│   │   └── SupabaseAuthClient.kt
│   └── local/
│       ├── PreferencesManager.kt
│       └── DibiDatabase.kt (Room - optionnel)
├── ui/
│   ├── theme/
│   │   ├── Color.kt
│   │   ├── Theme.kt
│   │   └── Type.kt
│   ├── navigation/
│   │   └── NavGraph.kt
│   ├── screens/
│   │   ├── splash/
│   │   │   ├── SplashScreen.kt
│   │   │   └── SplashViewModel.kt
│   │   ├── auth/
│   │   │   ├── LoginScreen.kt
│   │   │   └── AuthViewModel.kt
│   │   ├── onboarding/
│   │   │   ├── OnboardingScreen.kt
│   │   │   ├── ThemeSelectionScreen.kt
│   │   │   ├── NotificationTimeScreen.kt
│   │   │   └── OnboardingViewModel.kt
│   │   ├── home/
│   │   │   ├── HomeScreen.kt
│   │   │   └── HomeViewModel.kt
│   │   ├── content/
│   │   │   ├── ContentDetailScreen.kt
│   │   │   └── ContentViewModel.kt
│   │   ├── profile/
│   │   │   ├── ProfileScreen.kt
│   │   │   ├── StatsScreen.kt
│   │   │   └── ProfileViewModel.kt
│   │   └── premium/
│   │       ├── PremiumScreen.kt
│   │       └── PremiumViewModel.kt
│   └── components/
│       ├── ContentCard.kt
│       ├── ThemeChip.kt
│       ├── AdBanner.kt
│       └── LoadingIndicator.kt
├── service/
│   ├── DibiFirebaseMessagingService.kt
│   └── NotificationHelper.kt
├── util/
│   ├── Constants.kt
│   ├── Extensions.kt
│   └── AdManager.kt
└── MainActivity.kt
```

## 🔧 Dépendances (build.gradle.kts)

```kotlin
dependencies {
    // Core Android
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    
    // Compose
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    
    // Navigation
    implementation("androidx.navigation:navigation-compose:2.7.6")
    
    // ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    
    // Retrofit + OkHttp
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    
    // Coil (images)
    implementation("io.coil-kt:coil-compose:2.5.0")
    
    // Firebase
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    implementation("com.google.firebase:firebase-messaging-ktx")
    implementation("com.google.firebase:firebase-analytics-ktx")
    
    // Google Auth
    implementation("com.google.android.gms:play-services-auth:20.7.0")
    implementation("androidx.credentials:credentials:1.2.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.2.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.0")
    
    // AdMob
    implementation("com.google.android.gms:play-services-ads:22.6.0")
    
    // DataStore (préférences)
    implementation("androidx.datastore:datastore-preferences:1.0.0")
    
    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")
    
    // Accompanist (permissions, etc.)
    implementation("com.google.accompanist:accompanist-permissions:0.34.0")
    
    // Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.02.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
```

## 🔑 Configuration AndroidManifest.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <application
        android:name=".DibiApplication"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.Dibi"
        android:usesCleartextTraffic="false">
        
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.Dibi">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
            
            <!-- Deep links pour les notifications -->
            <intent-filter android:autoVerify="true">
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.BROWSABLE" />
                <data
                    android:scheme="https"
                    android:host="dibi.app"
                    android:pathPrefix="/content" />
            </intent-filter>
        </activity>

        <!-- Firebase Messaging Service -->
        <service
            android:name=".service.DibiFirebaseMessagingService"
            android:exported="false">
            <intent-filter>
                <action android:name="com.google.firebase.MESSAGING_EVENT" />
            </intent-filter>
        </service>

        <!-- AdMob App ID -->
        <meta-data
            android:name="com.google.android.gms.ads.APPLICATION_ID"
            android:value="ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY" />
    </application>

</manifest>
```

## 🎨 Écrans principaux

### 1. SplashScreen
- Vérification de l'authentification
- Redirection vers Login ou Home

### 2. LoginScreen
- Bouton "Continuer avec Google"
- Google One Tap Sign-In

### 3. OnboardingScreen (3 étapes)
- Étape 1 : Bienvenue + explication
- Étape 2 : Sélection des thèmes préférés
- Étape 3 : Choix de l'heure de notification

### 4. HomeScreen
- Contenu du jour (carte principale)
- Boutons Like/Dislike/Partage
- Navigation vers Profil
- Bannière AdMob (si non premium)

### 5. ContentDetailScreen
- Titre + thème
- Contenu complet (Markdown)
- Source
- Temps de lecture
- Actions (Like/Partage)
- Interstitiel AdMob après 3 contenus (si non premium)

### 6. ProfileScreen
- Avatar + nom
- Statistiques (contenus vus, likés, partagés)
- Paramètres de notification
- Bouton "Passer Premium"
- Déconnexion

### 7. PremiumScreen
- Avantages du premium
- Prix
- Bouton d'achat (Google Play Billing)

## 🔔 Notifications Push

### DibiFirebaseMessagingService
- Réception des notifications FCM
- Affichage de la notification
- Gestion du clic (deep link vers le contenu)
- Envoi du token au backend

### NotificationHelper
- Création du canal de notification
- Demande de permission (Android 13+)
- Planification locale (optionnel)

## 💰 Monétisation AdMob

### AdManager
- Initialisation AdMob
- Chargement des bannières
- Chargement des interstitiels
- Logique `if (!isPremium) { showAd() }`

## 🔐 Authentification Google

### AuthRepository
- Google Sign-In avec Credential Manager
- Échange du token Google contre un JWT Supabase
- Stockage du token dans DataStore
- Refresh automatique du token

## 📊 Architecture MVVM

- **Model** : Data classes (Content, User, Theme)
- **View** : Composables (Screens)
- **ViewModel** : Logique métier + états UI
- **Repository** : Abstraction de la source de données (API + local)

## 🌐 Gestion de l'état

- **StateFlow** pour les états UI
- **SharedFlow** pour les événements one-shot
- **collectAsStateWithLifecycle()** dans les Composables
