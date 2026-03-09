package com.example.dibi_android.ui.screens.onboarding

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dibi_android.data.model.Theme

/**
 * 🎯 ONBOARDING SCREEN - Sélection des thèmes préférés
 */
@Composable
fun OnboardingScreen(
    themes: List<Theme>,
    onComplete: (List<Int>) -> Unit
) {
    val TAG = "OnboardingScreen"
    var selectedThemes by remember { mutableStateOf(setOf<Int>()) }

    LaunchedEffect(Unit) {
        Log.d(TAG, "📱 OnboardingScreen affiché avec ${themes.size} thèmes")
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            // En-tête
            Text(
                text = "Bienvenue sur Dibi ! 🌍",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Choisis les thèmes qui t'intéressent pour personnaliser ton expérience",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Liste des thèmes
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(themes) { theme ->
                    ThemeCard(
                        theme = theme,
                        isSelected = selectedThemes.contains(theme.id),
                        onToggle = {
                            selectedThemes = if (selectedThemes.contains(theme.id)) {
                                Log.d(TAG, "❌ Thème désélectionné: ${theme.name}")
                                selectedThemes - theme.id
                            } else {
                                Log.d(TAG, "✅ Thème sélectionné: ${theme.name}")
                                selectedThemes + theme.id
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bouton Continuer
            Button(
                onClick = {
                    Log.d(TAG, "✅ Onboarding terminé avec ${selectedThemes.size} thèmes")
                    onComplete(selectedThemes.toList())
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = selectedThemes.isNotEmpty()
            ) {
                Text(
                    text = "Continuer (${selectedThemes.size} sélectionné${if (selectedThemes.size > 1) "s" else ""})",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun ThemeCard(
    theme: Theme,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onToggle,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) 
                MaterialTheme.colorScheme.primaryContainer 
            else 
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = theme.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) 
                        MaterialTheme.colorScheme.onPrimaryContainer 
                    else 
                        MaterialTheme.colorScheme.onSurface
                )
                
                theme.description?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = it,
                        fontSize = 14.sp,
                        color = if (isSelected) 
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        else 
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle() }
            )
        }
    }
}
