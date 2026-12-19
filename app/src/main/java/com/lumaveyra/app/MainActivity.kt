package com.lumaveyra.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                LumaveyraHome(
                    onOpenAccessibility = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                )
            }
        }
    }
}

private data class VisionProfile(
    val title: String,
    val summary: String,
    val size: Int,
    val contrast: Boolean,
    val spacing: Int
)

private val profiles = listOf(
    VisionProfile("Comfort", "A calmer, easier-reading layout.", 19, false, 1),
    VisionProfile("Large & clear", "Larger text with stronger separation.", 22, true, 2),
    VisionProfile("High contrast", "Sharper contrast for improved distinction.", 18, true, 1),
    VisionProfile("Reduced clutter", "More breathing room between elements.", 18, false, 3)
)

@Composable
private fun LumaveyraHome(onOpenAccessibility: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(0) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var assistantEnabled by rememberSaveable { mutableStateOf(false) }
    val profile = profiles[selected]

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF5F7FB)) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("LUMAVEYRA", color = Color(0xFF3157A4), fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Text("Your Screen. Your Vision. Your Way.", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Accessibility that adapts around you.", color = Color(0xFF526078))

            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your vision profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Choose a starting point. You can preview each option before applying it.")
                    profiles.forEachIndexed { index, item ->
                        OutlinedButton(
                            onClick = { selected = index; preview = false },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, if (selected == index) Color(0xFF3157A4) else Color.LightGray)
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text((if (selected == index) "✓  " else "") + item.title, fontWeight = FontWeight.SemiBold)
                                Text(item.summary, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { preview = true }, modifier = Modifier.weight(1f)) { Text("Preview") }
                        OutlinedButton(onClick = { preview = false }, modifier = Modifier.weight(1f)) { Text("Reset preview") }
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (preview) "Live preview — ${profile.title}" else "Example screen", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Make reading feel easier",
                        fontSize = (if (preview) profile.size else 18).sp,
                        fontWeight = FontWeight.Bold,
                        color = if (preview && profile.contrast) Color.Black else Color(0xFF3157A4)
                    )
                    Text(
                        "This sample shows how your chosen text size, contrast and spacing can change the reading experience.",
                        fontSize = (if (preview) profile.size - 3 else 15).sp,
                        lineHeight = (if (preview) profile.size + 8 else 22).sp,
                        color = if (preview && profile.contrast) Color.Black else Color(0xFF526078)
                    )
                    Text("Spacing: ${if (preview) profile.spacing else 1}  •  Contrast: ${if (preview && profile.contrast) "High" else "Standard"}", style = MaterialTheme.typography.labelLarge)
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Screen assistant", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Optional Android accessibility access lets Lumaveyra notice when you move between screens. This beta does not read screen text or send screen content anywhere.")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Enable accessibility assistant", modifier = Modifier.weight(1f))
                        Switch(checked = assistantEnabled, onCheckedChange = { assistantEnabled = it })
                    }
                    if (assistantEnabled) {
                        Button(onClick = onOpenAccessibility, modifier = Modifier.fillMaxWidth()) {
                            Text("Open Android accessibility settings")
                        }
                        Text("Find Lumaveyra in Installed apps/services and switch it on. Android will show its own confirmation.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Text("Lumanate Your Vision.", color = Color(0xFF3157A4), fontWeight = FontWeight.SemiBold)
            Text("Beta 0.1.0 • Your choices stay on this device.", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            Spacer(Modifier.height(12.dp))
        }
    }
}
