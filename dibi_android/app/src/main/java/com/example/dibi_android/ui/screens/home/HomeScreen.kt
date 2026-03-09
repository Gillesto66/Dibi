package com.example.dibi_android.ui.screens.home

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dibi_android.data.model.Content

/**
 * 🏠 HOME SCREEN - Écran principal avec le contenu du jour
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    content: Content?,
    isLoading: Boolean,
    isPremium: Boolean,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onShare: () -> Unit,
    onRefresh: () -> Unit,
    onProfileClick: () -> Unit,
    onContentClick: () -> Unit,
    onReconnect: (() -> Unit)? = null
) {
    val TAG = "HomeScreen"

    LaunchedEffect(content) {
        content?.let {
            Log.d(TAG, "📱 Contenu affiché: ${it.title}")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "DIBI",
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                },
                actions = {
                    if (isPremium) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Premium",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                    IconButton(onClick = {
                        Log.d(TAG, "👤 Profil cliqué")
                        onProfileClick()
                    }) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profil"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                content != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        // Badge thème
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = content.themes?.name ?: "Culture",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Titre
                        Text(
                            text = content.title,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 36.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Métadonnées
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "📖 ${content.estimatedReadTime} min",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "⭐ Niveau ${content.difficultyLevel}",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Résumé
                        content.summary?.let {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Text(
                                    text = it,
                                    modifier = Modifier.padding(16.dp),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        // Bouton "Lire la suite"
                        Button(
                            onClick = {
                                Log.d(TAG, "📖 Lecture du contenu complet")
                                onContentClick()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Lire la suite")
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            // Like
                            IconButton(
                                onClick = {
                                    Log.d(TAG, "👍 Like")
                                    onLike()
                                }
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.ThumbUp,
                                        contentDescription = "J'aime",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text("J'aime", fontSize = 12.sp)
                                }
                            }

                            // Dislike
                            IconButton(
                                onClick = {
                                    Log.d(TAG, "👎 Dislike")
                                    onDislike()
                                }
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.ThumbDown,
                                        contentDescription = "Je n'aime pas"
                                    )
                                    Text("Pas pour moi", fontSize = 12.sp)
                                }
                            }

                            // Share
                            IconButton(
                                onClick = {
                                    Log.d(TAG, "📤 Partage")
                                    onShare()
                                }
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Partager"
                                    )
                                    Text("Partager", fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Bannière AdMob (si non premium)
                        if (!isPremium) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "📢 Publicité",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = "Erreur",
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Erreur de connexion",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Impossible de charger le contenu",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = {
                            Log.d(TAG, "🔄 Rafraîchissement")
                            onRefresh()
                        }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Réessayer")
                        }
                        
                        // Bouton de reconnexion si disponible
                        onReconnect?.let { reconnect ->
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(onClick = {
                                Log.d(TAG, "🔄 Reconnexion manuelle")
                                reconnect()
                            }) {
                                Text("Reconnecter le compte")
                            }
                        }
                    }
                }
            }
        }
    }
}
