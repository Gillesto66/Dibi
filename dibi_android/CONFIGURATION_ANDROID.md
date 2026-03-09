# 📱 CONFIGURATION ANDROID - GUIDE RAPIDE

## 🔑 Clés à configurer dans Android

### 1. build.gradle.kts (app/build.gradle.kts)

Modifier ces lignes :

```kotlin
buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:3000\"")
buildConfigField("String", "SUPABASE_URL", "\"https://gsnbuvrgxnvrdnjyddvv.supabase.co\"")
buildConfigField("String", "SUPABASE_ANON_KEY", "\"VOTRE_CLE_ANON_ICI\"")
```

**Où obtenir SUPABASE_ANON_KEY :**
- Supabase Dashboard → Settings → API → anon / public key

**API_BASE_URL :**
- Développement (émulateur) : `http://10.0.2.2:3000`
- Développement (appareil réel) : `http://VOTRE_IP_LOCAL:3000`
- Production : `https://votre-backend.com`

---

## 🔐 2. Google OAuth (Android)

### Étape 1 : Obtenir le SHA-1
```bash
cd dibi_android
./gradlew signingReport

# Copier le SHA-1 de "Variant: debug"
# Exemple : A1:B2:C3:D4:E5:F6:G7:H8:I9:J0:K1:L2:M3:N4:O5:P6:Q7:R8:S9:T0
```

### Étape 2 : Créer OAuth Client ID Android
1. Google Cloud Console → APIs & Services → Credentials
2. Create Credentials → OAuth 2.0 Client ID
3. Application type : **Android**
4. Package name : `com.example.dibi_android`
5. SHA-1 : Coller le SHA-1 obtenu
6. Copier le Client ID généré

### Étape 3 : Ajouter dans Supabase
1. Supabase → Authentication → Providers → Google
2. Authorized Client IDs : Ajouter le Client ID Android

### Étape 4 : Créer strings.xml
Créer `app/src/main/res/values/secrets.xml` :

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="google_client_id">VOTRE_ANDROID_CLIENT_ID.apps.googleusercontent.com</string>
    <string name="supabase_anon_key">VOTRE_SUPABASE_ANON_KEY</string>
</resources>
```

**⚠️ Ajouter à .gitignore :**
```
app/src/main/res/values/secrets.xml
```

---

## 📢 3. AdMob Configuration

### Étape 1 : Ajouter l'App ID dans AndroidManifest.xml

Modifier `app/src/main/AndroidManifest.xml` :

```xml
<application>
    <!-- ... -->
    
    <!-- AdMob App ID -->
    <meta-data
        android:name="com.google.android.gms.ads.APPLICATION_ID"
        android:value="ca-app-pub-3940256099942544~3347511713" />
        <!-- ⚠️ Remplacer par votre vrai ID en production -->
</application>
```

### Étape 2 : Mettre à jour AdManager.kt

Modifier `util/AdManager.kt` :

```kotlin
companion object {
    // IDs de test (développement)
    private const val BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    private const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    
    // IDs de production (à activer plus tard)
    // private const val BANNER_AD_UNIT_ID = "ca-app-pub-XXXXXXXX/YYYYYYYYYY"
    // private const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-XXXXXXXX/ZZZZZZZZZZ"
}
```

---

## 🗄️ 4. Supabase Realtime (remplace Firebase)

### Créer SupabaseClient.kt

Créer `app/src/main/java/com/example/dibi_android/data/remote/SupabaseClient.kt` :

```kotlin
package com.example.dibi_android.data.remote

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime

object SupabaseClient {
    val client = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY
    ) {
        install(Postgrest)
        install(Realtime)
    }
}
```

### Écouter les notifications

```kotlin
// Dans un ViewModel ou Repository
suspend fun listenToNotifications(userId: String) {
    val channel = SupabaseClient.client.realtime.channel("notifications")
    
    channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
        table = "notifications"
        filter = "user_id=eq.$userId"
    }.collect { notification ->
        // Afficher la notification
        Log.d("Notifications", "Nouvelle notification: ${notification.record}")
    }
    
    channel.subscribe()
}
```

---

## 📝 Fichier local.properties

Ajouter dans `local.properties` (déjà ignoré par git) :

```properties
sdk.dir=/Users/votre-nom/Library/Android/sdk

# Clés sensibles
supabase.anon.key=VOTRE_CLE_ANON
google.client.id=VOTRE_CLIENT_ID.apps.googleusercontent.com
```

---

## ✅ CHECKLIST ANDROID

### Configuration de base
- [ ] Modifier `API_BASE_URL` dans build.gradle.kts
- [ ] Ajouter `SUPABASE_ANON_KEY` dans build.gradle.kts
- [ ] Créer `secrets.xml` avec les clés sensibles
- [ ] Ajouter `secrets.xml` au .gitignore

### Google OAuth
- [ ] Obtenir SHA-1 avec `./gradlew signingReport`
- [ ] Créer OAuth Client ID Android dans Google Cloud
- [ ] Ajouter Client ID dans Supabase
- [ ] Tester la connexion Google

### AdMob
- [ ] Ajouter App ID dans AndroidManifest.xml
- [ ] Utiliser les IDs de test pendant le développement
- [ ] Tester l'affichage des bannières
- [ ] Tester l'affichage des interstitiels

### Supabase Realtime
- [ ] Créer SupabaseClient.kt
- [ ] Implémenter l'écoute des notifications
- [ ] Tester la réception des notifications

---

## 🚀 COMMANDES UTILES

### Obtenir le SHA-1
```bash
./gradlew signingReport
```

### Nettoyer le build
```bash
./gradlew clean
```

### Sync Gradle
```bash
./gradlew --refresh-dependencies
```

### Lancer l'app
```bash
./gradlew installDebug
```

---

## 🆘 PROBLÈMES COURANTS

### Erreur : "API_BASE_URL not found"
→ Sync Gradle après avoir modifié build.gradle.kts

### Erreur : "Google Sign-In failed"
→ Vérifier que le SHA-1 est correct et que le Client ID est dans Supabase

### Erreur : "AdMob initialization failed"
→ Vérifier que l'App ID est dans AndroidManifest.xml

### Notifications ne fonctionnent pas
→ Vérifier que Supabase Realtime est bien configuré et que l'utilisateur est authentifié
