package com.lumaveyra.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ink = Color(0xFF17243B)
private val blue = Color(0xFF16B8B0)
private val pale = Color(0xFFF3F7FA)
private val midnight = Color(0xFF101B30)
private val eyePalettes = listOf(
    "Dark brown" to Color(0xFF4A2B1A), "Brown" to Color(0xFF795238),
    "Light brown" to Color(0xFFAD8050), "Hazel" to Color(0xFF9A8B45),
    "Green" to Color(0xFF4E8665), "Blue" to Color(0xFF568BB9),
    "Grey" to Color(0xFF8799A8), "Amber" to Color(0xFFC58A32)
)

private data class AssessmentQuestion(val title: String, val options: List<String>)
private val questions = listOf(
    AssessmentQuestion("What is hardest when using your phone?", listOf("Reading small text", "Distinguishing colours", "Glare or brightness", "Too much information on screen")),
    AssessmentQuestion("How does reading feel after a while?", listOf("My eyes feel tired", "I lose my place", "Text seems to blur", "Usually comfortable")),
    AssessmentQuestion("Which text size feels best?", listOf("Standard", "A little larger", "Much larger")),
    AssessmentQuestion("Which screen appearance helps most?", listOf("Soft, warm appearance", "Strong contrast", "Natural colours", "Not sure yet")),
    AssessmentQuestion("What is most distracting?", listOf("Crowded layouts", "Animations and movement", "Low contrast", "Nothing in particular")),
    AssessmentQuestion("How do you prefer information arranged?", listOf("More space between lines", "Compact, less scrolling", "Clear sections and headings")),
    AssessmentQuestion("When is screen use most difficult?", listOf("Bright daylight", "Dim rooms or at night", "Long reading sessions", "It varies")),
    AssessmentQuestion("What would you most like Lumaveyra to improve?", listOf("Reading comfort", "Clarity and contrast", "Focus and less clutter", "A bit of everything"))
)

private data class VisionSettings(val text: Int = 18, val spacing: Int = 1, val contrast: Int = 1, val warmth: Int = 0, val motion: Boolean = false, val definition: Int = 1, val tracking: Int = 0) {
    fun encode() = "$text,$spacing,$contrast,$warmth,$motion,$definition,$tracking"
    companion object {
        fun decode(raw: String?): VisionSettings = try {
            val p = raw!!.split(",")
            VisionSettings(p[0].toInt(), p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toBoolean(), p.getOrNull(5)?.toInt() ?: 1, p.getOrNull(6)?.toInt() ?: 0)
        } catch (_: Exception) { VisionSettings() }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                LumaveyraApp(
                    context = this,
                    onOpenAccessibility = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                )
            }
        }
    }
}

@Composable
private fun LumaveyraApp(context: Context, onOpenAccessibility: () -> Unit) {
    val prefs = remember { context.getSharedPreferences("lumaveyra_beta", Context.MODE_PRIVATE) }
    var settings by remember { mutableStateOf(VisionSettings.decode(prefs.getString("settings", null))) }
    var lastApp by remember { mutableStateOf(prefs.getString("last_app", "Not detected yet") ?: "Not detected yet") }
    var questionIndex by rememberSaveable { mutableIntStateOf(0) }
    val answers = remember { mutableStateListOf<Int>() }
    var assessmentDone by rememberSaveable { mutableStateOf(prefs.getBoolean("assessment_done", false)) }
    var recommendation by remember { mutableStateOf(prefs.getString("recommendation", "Complete the assessment to receive a starting recommendation.") ?: "") }
    var profileName by rememberSaveable { mutableStateOf("") }
    var rightSph by rememberSaveable { mutableStateOf(prefs.getString("rx_right_sph", "") ?: "") }
    var rightCyl by rememberSaveable { mutableStateOf(prefs.getString("rx_right_cyl", "") ?: "") }
    var rightAxis by rememberSaveable { mutableStateOf(prefs.getString("rx_right_axis", "") ?: "") }
    var leftSph by rememberSaveable { mutableStateOf(prefs.getString("rx_left_sph", "") ?: "") }
    var leftCyl by rememberSaveable { mutableStateOf(prefs.getString("rx_left_cyl", "") ?: "") }
    var leftAxis by rememberSaveable { mutableStateOf(prefs.getString("rx_left_axis", "") ?: "") }
    var nearAdd by rememberSaveable { mutableStateOf(prefs.getString("rx_add", "") ?: "") }
    var savedProfile by remember { mutableStateOf(prefs.getString("custom_profile", null)) }
    var aiQuestion by rememberSaveable { mutableStateOf("") }
    var aiReply by remember { mutableStateOf("Hi, I’m Lumaveyra Guide. Ask me about reading comfort, contrast, spacing, glare or the settings in this beta. This guidance works offline; live online AI is not connected yet.") }
    var showAssessment by rememberSaveable { mutableStateOf(false) }
    var assistantEnabled by remember { mutableStateOf(prefs.getBoolean("assistant_requested", false)) }
    var androidApplyStatus by remember { mutableStateOf("Android-wide text size has not been applied yet.") }
    var selectedEyePalette by remember { mutableIntStateOf(prefs.getInt("eye_palette", 1).coerceIn(0, eyePalettes.lastIndex)) }
    val accent = eyePalettes[selectedEyePalette].second

    LaunchedEffect(settings) { prefs.edit().putString("settings", settings.encode()).apply() }

    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, (settings.text / 18f).coerceIn(0.8f, 1.8f))) {
    Surface(Modifier.fillMaxSize(), color = pale) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = midnight), shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    androidx.compose.foundation.Image(painter = painterResource(id = R.drawable.ic_lumaveyra_logo), contentDescription = "Lumaveyra eye logo", modifier = Modifier.height(66.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("LUMAVEYRA", color = Color.White, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
                        Text("Your Screen. Your Vision. Your Way.", color = Color(0xFFDCE8F5), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("BUILD 9  •  0.5.0 BETA", color = accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    }
                }
            }
            SectionCard("1. Your eye-colour theme", "Choose a natural eye-colour palette. This changes Lumaveyra's accent colour; it does not identify or diagnose eye colour.") {
                Text("Selected palette: ${eyePalettes[selectedEyePalette].first}", color = ink, fontWeight = FontWeight.SemiBold)
                eyePalettes.forEachIndexed { index, item ->
                    if (index % 2 == 0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(index, (index + 1).coerceAtMost(eyePalettes.lastIndex)).distinct().forEach { paletteIndex ->
                                OutlinedButton(onClick = {
                                    selectedEyePalette = paletteIndex
                                    prefs.edit().putInt("eye_palette", paletteIndex).apply()
                                }, modifier = Modifier.weight(1f), border = BorderStroke(if (selectedEyePalette == paletteIndex) 2.dp else 1.dp, eyePalettes[paletteIndex].second)) {
                                    Text("●  ${eyePalettes[paletteIndex].first}", color = eyePalettes[paletteIndex].second)
                                }
                            }
                        }
                    }
                }
            }

            SectionCard("2. Your vision assessment", "Answer eight questions. Your answers create a practical starting profile; you can change everything afterwards.") {
                if (showAssessment) {
                    Text("Question ${questionIndex + 1} of ${questions.size}", color = blue, fontWeight = FontWeight.Bold)
                    Text(questions[questionIndex].title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    questions[questionIndex].options.forEachIndexed { index, option ->
                        OutlinedButton(
                            onClick = {
                                if (answers.size > questionIndex) answers[questionIndex] = index else answers.add(index)
                                if (questionIndex < questions.lastIndex) questionIndex++ else {
                                    val result = buildRecommendation(answers.toList())
                                    recommendation = result
                                    prefs.edit().putString("recommendation", result).putBoolean("assessment_done", true).apply()
                                    assessmentDone = true
                                    showAssessment = false
                                    questionIndex = 0
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, if (answers.getOrNull(questionIndex) == index) blue else Color.LightGray)
                        ) { Text(option, modifier = Modifier.fillMaxWidth()) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { if (questionIndex > 0) questionIndex-- else showAssessment = false }) { Text("Back") }
                        OutlinedButton(onClick = { answers.clear(); questionIndex = 0; showAssessment = false }) { Text("Cancel") }
                    }
                } else {
                    Text(if (assessmentDone) "Assessment completed. You can repeat it at any time." else "Not completed yet.")
                    Button(onClick = { answers.clear(); questionIndex = 0; showAssessment = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (assessmentDone) "Retake assessment" else "Start assessment")
                    }
                    Text(recommendation, color = ink)
                }
            }

            SectionCard("3. Your prescription profile", "Optionally enter the values from your current glasses prescription. These details are stored only on this device and are used as profile information, not to calculate a medical correction.") {
                Text("Right eye (OD)", fontWeight = FontWeight.Bold, color = ink)
                OutlinedTextField(rightSph, { rightSph = it }, label = { Text("SPH – sphere") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(rightCyl, { rightCyl = it }, label = { Text("CYL – cylinder") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(rightAxis, { rightAxis = it }, label = { Text("AXIS – degrees") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text("Left eye (OS)", fontWeight = FontWeight.Bold, color = ink)
                OutlinedTextField(leftSph, { leftSph = it }, label = { Text("SPH – sphere") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(leftCyl, { leftCyl = it }, label = { Text("CYL – cylinder") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(leftAxis, { leftAxis = it }, label = { Text("AXIS – degrees") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(nearAdd, { nearAdd = it }, label = { Text("ADD – near addition (if prescribed)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(onClick = {
                    prefs.edit().putString("rx_right_sph", rightSph).putString("rx_right_cyl", rightCyl).putString("rx_right_axis", rightAxis)
                        .putString("rx_left_sph", leftSph).putString("rx_left_cyl", leftCyl).putString("rx_left_axis", leftAxis).putString("rx_add", nearAdd).apply()
                }, modifier = Modifier.fillMaxWidth()) { Text("Save prescription profile") }
                Text("Prescription values are optional. Keep wearing your prescribed glasses or contact lenses. Lumaveyra does not convert these numbers into an eyesight correction or replace an eye examination.", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
            }

            SectionCard("4. Live adjustment studio", "These controls immediately change the example below. They change Lumaveyra’s own screens, not every other app on Android.") {
                Text("Text size: ${settings.text} sp")
                Slider(settings.text.toFloat(), { settings = settings.copy(text = it.toInt()) }, valueRange = 14f..30f)
                Text("Line and content spacing: ${settings.spacing}")
                Slider(settings.spacing.toFloat(), { settings = settings.copy(spacing = it.toInt()) }, valueRange = 0f..4f, steps = 3)
                Text("Contrast: ${listOf("Soft", "Standard", "Strong", "Maximum")[settings.contrast]}")
                Slider(settings.contrast.toFloat(), { settings = settings.copy(contrast = it.toInt()) }, valueRange = 0f..3f, steps = 2)
                Text("Text definition: ${listOf("Soft", "Balanced", "Crisp", "Bold edges")[settings.definition]}")
                Slider(settings.definition.toFloat(), { settings = settings.copy(definition = it.toInt()) }, valueRange = 0f..3f, steps = 2)
                Text("Letter spacing: ${settings.tracking}")
                Slider(settings.tracking.toFloat(), { settings = settings.copy(tracking = it.toInt()) }, valueRange = 0f..4f, steps = 3)
                Text("Warmth: ${settings.warmth}%")
                Slider(settings.warmth.toFloat(), { settings = settings.copy(warmth = it.toInt()) }, valueRange = 0f..100f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Reduce animation in Lumaveyra preview", Modifier.weight(1f))
                    Switch(settings.motion, { settings = settings.copy(motion = it) })
                }
                PreviewPanel(settings)
                Button(onClick = {
                    val targetScale = (settings.text / 18f).coerceIn(0.8f, 1.8f)
                    if (Settings.System.canWrite(context)) {
                        val applied = Settings.System.putFloat(
                            context.contentResolver,
                            Settings.System.FONT_SCALE,
                            targetScale
                        )
                        androidApplyStatus = if (applied) {
                            "Android font-size setting updated to ${"%.2f".format(targetScale)}×. Some apps may not follow the system font setting."
                        } else {
                            "Android did not accept the font-size change. Check your phone's Display settings."
                        }
                    } else {
                        androidApplyStatus = "Allow Lumaveyra to modify system settings on the next screen, then return and tap Apply again."
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                        )
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Apply text size to Android") }
                Text(androidApplyStatus, color = ink, style = MaterialTheme.typography.bodySmall)
                Text("This requests Android's supported system font-size setting. Some apps may ignore it; it cannot force every app to resize.", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                OutlinedButton(onClick = { settings = VisionSettings() }, modifier = Modifier.fillMaxWidth()) { Text("Reset adjustments") }
            }

            SectionCard("5. Personal profiles", "Save your current settings under a name. The saved profile remains on this device.") {
                OutlinedTextField(profileName, { profileName = it }, label = { Text("Profile name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(onClick = {
                    if (profileName.isNotBlank()) {
                        savedProfile = profileName.trim() + "|" + settings.encode()
                        prefs.edit().putString("custom_profile", savedProfile).apply()
                        profileName = ""
                    }
                }, modifier = Modifier.fillMaxWidth(), enabled = profileName.isNotBlank()) { Text("Save current profile") }
                if (savedProfile != null) {
                    val parts = savedProfile!!.split("|", limit = 2)
                    Text("Saved: ${parts[0]}", fontWeight = FontWeight.Bold)
                    Button(onClick = { settings = VisionSettings.decode(parts.getOrNull(1)) }, modifier = Modifier.fillMaxWidth()) { Text("Apply saved profile") }
                    OutlinedButton(onClick = { savedProfile = null; prefs.edit().remove("custom_profile").apply() }, modifier = Modifier.fillMaxWidth()) { Text("Delete saved profile") }
                } else Text("No custom profile saved yet.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { settings = VisionSettings(20, 2, 2, 20, false) }, modifier = Modifier.weight(1f)) { Text("Comfort") }
                    OutlinedButton(onClick = { settings = VisionSettings(25, 3, 3, 0, false) }, modifier = Modifier.weight(1f)) { Text("Large & clear") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { settings = VisionSettings(18, 1, 3, 0, false) }, modifier = Modifier.weight(1f)) { Text("High contrast") }
                    OutlinedButton(onClick = { settings = VisionSettings(18, 4, 1, 15, true) }, modifier = Modifier.weight(1f)) { Text("Reduced clutter") }
                }
            }

            SectionCard("6. Lumaveyra Guide", "Ask for help choosing settings. Offline guidance is available now. Online generative AI requires a secure service connection and is not active in this build.") {
                Text("AI connection: Offline guidance available", color = blue, fontWeight = FontWeight.Bold)
                OutlinedTextField(aiQuestion, { aiQuestion = it }, label = { Text("Ask Lumaveyra Guide") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    if (aiQuestion.isNotBlank()) {
                        aiReply = offlineAnswer(aiQuestion, settings, recommendation)
                        aiQuestion = ""
                    }
                }, modifier = Modifier.fillMaxWidth(), enabled = aiQuestion.isNotBlank()) { Text("Ask guide") }
                Text(aiReply, color = ink)
            }

            SectionCard("7. Android accessibility assistant", "This service detects which app is in the foreground. It does not read screen text, tap controls, or send screen content anywhere.") {
                Text("Last detected app: $lastApp", color = ink)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("I want to enable the Android service", Modifier.weight(1f))
                    Switch(assistantEnabled, {
                        assistantEnabled = it
                        prefs.edit().putBoolean("assistant_requested", it).apply()
                    })
                }
                Button(onClick = onOpenAccessibility, modifier = Modifier.fillMaxWidth()) { Text("Open Android accessibility settings") }
                Text("On Samsung phones, if Android says “Restricted setting”, first open Settings > Apps > Lumaveyra > three-dot menu > Allow restricted settings. Then return to Accessibility > Installed apps, select Lumaveyra and switch the service on. Android requires this confirmation for some sideloaded apps; Lumaveyra cannot bypass it. Return here afterwards and tap Refresh detected app.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = {
                    lastApp = prefs.getString("last_app", "Not detected yet") ?: "Not detected yet"
                }, modifier = Modifier.fillMaxWidth()) { Text("Refresh detected app") }
            }

            SectionCard("8. Beta test checklist", "Use these checks to record what works on your Galaxy S22.") {
                Text("• Complete the assessment and retake it with different answers.")
                Text("• Change every slider and confirm the preview visibly changes.")
                Text("• Save a profile, change settings, then apply the saved profile.")
                Text("• Enable the accessibility service and switch between apps; return and refresh.")
                Text("• Try the guide with questions about text size, glare, contrast and spacing.")
                Text("• Compare Lumaveyra’s preview with WhatsApp, Facebook and HubSpot. This beta does not claim to rewrite those apps’ interfaces.")
            }
            Text("Lumanate Your Vision.", color = accent, fontWeight = FontWeight.Bold)
            Text("Beta test build • Settings and profile are stored locally on this device.", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            Spacer(Modifier.height(18.dp))
        }
    }
    }
}

@Composable
private fun SectionCard(title: String, description: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 3.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = blue)
            Text(description, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
            content()
        }
    }
}

@Composable
private fun PreviewPanel(s: VisionSettings) {
    val textColor = if (s.contrast >= 2) Color.Black else Color(0xFF42516A)
    val bg = if (s.warmth > 50) Color(0xFFFFF1D8) else if (s.contrast == 3) Color.White else Color(0xFFF7F9FD)
    Card(colors = CardDefaults.cardColors(containerColor = bg)) {
        Column(Modifier.padding((12 + s.spacing * 3).dp), verticalArrangement = Arrangement.spacedBy((4 + s.spacing * 3).dp)) {
            Text("Preview: reading sample", fontWeight = FontWeight.Bold, color = textColor)
            Text("Your screen, your way.", fontSize = s.text.sp, fontWeight = when (s.definition) { 0 -> FontWeight.Normal; 1 -> FontWeight.Medium; 2 -> FontWeight.SemiBold; else -> FontWeight.Bold }, letterSpacing = (s.tracking * 0.25f).sp, color = textColor, lineHeight = (s.text + 8).sp)
            Text("This sample changes as you adjust text size, spacing, contrast, warmth, definition and letter spacing. Compare the character shapes at your normal viewing distance.", fontSize = (s.text - 2).sp, fontWeight = when (s.definition) { 0 -> FontWeight.Normal; 1 -> FontWeight.Medium; 2 -> FontWeight.SemiBold; else -> FontWeight.Bold }, letterSpacing = (s.tracking * 0.25f).sp, color = textColor, lineHeight = (s.text + 8 + s.spacing * 2).sp)
            Text(if (s.motion) "Reduced motion preview is selected." else "Standard motion preview.", color = textColor, fontSize = 12.sp)
        }
    }
}

private fun buildRecommendation(a: List<Int>): String {
    if (a.size < questions.size) return "Complete all questions to create your recommendation."
    val largeText = a[0] == 0 || a[2] > 0
    val contrast = a[0] == 1 || a[3] == 1 || a[4] == 2
    val spacing = a[0] == 3 || a[5] == 0 || a[4] == 0
    val warmth = a[0] == 2 || a[3] == 0 || a[6] == 1
    return buildString {
        append("Your starting recommendation: ")
        append(if (largeText) "increase text size; " else "keep text near standard size; ")
        append(if (contrast) "try stronger contrast; " else "begin with standard contrast; ")
        append(if (spacing) "add more line spacing; " else "keep moderate spacing; ")
        append(if (warmth) "experiment with a warmer preview. " else "start with natural colours. ")
        append("These are suggestions, not a diagnosis. Adjust them until they feel comfortable.")
    }
}

private fun offlineAnswer(question: String, s: VisionSettings, recommendation: String): String {
    val q = question.lowercase()
    return when {
        "text" in q || "small" in q || "read" in q -> "Try increasing text size gradually using the text-size slider, then check the preview at your normal viewing distance. Your current setting is ${s.text} sp. ${recommendation}"
        "contrast" in q || "colour" in q || "color" in q -> "Try the contrast slider one step at a time. Stronger contrast can make edges clearer, but maximum contrast is not comfortable for everyone. Your current level is ${s.contrast}."
        "glare" in q || "bright" in q || "night" in q || "warm" in q -> "The warmth control changes this app's preview only. It does not currently apply a system-wide colour filter or control your phone brightness. You can also test your Samsung Display and Eye comfort shield settings."
        "space" in q || "spacing" in q || "crowd" in q || "clutter" in q -> "Increase spacing gradually and compare how much scrolling you need. Your current spacing level is ${s.spacing}. Saved profiles let you return to a setting you prefer."
        "whatsapp" in q || "facebook" in q || "hubspot" in q || "other app" in q -> "Android does not let an ordinary app freely redesign every other app. This beta's accessibility service only detects the foreground app package; it does not read or alter its contents."
        else -> "I can currently offer offline guidance about text size, contrast, glare, warmth, spacing and Android accessibility. Try asking about one of those areas. For personal settings, start with the assessment and adjust the live preview."
    }
}
