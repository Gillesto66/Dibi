package com.example.dibi_android.ui.screens.onboarding

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ⏰ NOTIFICATION TIME SCREEN - Choix de l'heure de notification
 */
@Composable
fun NotificationTimeScreen(
    onComplete: (Int, Int) -> Unit
) {
    val TAG = "NotificationTimeScreen"
    var selectedHour by remember { mutableStateOf(9) }
    var selectedMinute by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        Log.d(TAG, "📱 NotificationTimeScreen affiché")
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            // Icône
            Text(
                text = "🔔",
                fontSize = 80.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Titre
            Text(
                text = "À quelle heure veux-tu recevoir ton Dibi ?",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Choisis le moment idéal pour découvrir ton contenu quotidien",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Sélecteur d'heure
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = String.format("%02d:%02d", selectedHour, selectedMinute),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Slider pour l'heure
                    Text(
                        text = "Heure : $selectedHour h",
                        fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Slider(
                        value = selectedHour.toFloat(),
                        onValueChange = { 
                            selectedHour = it.toInt()
                            Log.d(TAG, "⏰ Heure sélectionnée: $selectedHour")
                        },
                        valueRange = 0f..23f,
                        steps = 22
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Slider pour les minutes
                    Text(
                        text = "Minutes : $selectedMinute min",
                        fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Slider(
                        value = selectedMinute.toFloat(),
                        onValueChange = { 
                            selectedMinute = it.toInt()
                            Log.d(TAG, "⏰ Minutes sélectionnées: $selectedMinute")
                        },
                        valueRange = 0f..59f,
                        steps = 58
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bouton Terminer
            Button(
                onClick = {
                    Log.d(TAG, "✅ Heure de notification configurée: $selectedHour:$selectedMinute")
                    onComplete(selectedHour, selectedMinute)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "Terminer",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(
                onClick = {
                    Log.d(TAG, "⏭️ Notification ignorée")
                    onComplete(9, 0) // Heure par défaut
                }
            ) {
                Text("Passer cette étape")
            }
        }
    }
}
