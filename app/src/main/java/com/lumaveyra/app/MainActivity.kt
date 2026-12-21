package com.lumaveyra.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val ink = Color(0xFFEAF4FF)
private val blue = Color(0xFF00D9FF)
private val pale = Color(0xFF050D1B)
private val midnight = Color(0xFF0B1B31)
private val irisAmber = Color(0xFFFFB84D)
private val irisGreen = Color(0xFF37D69A)
private val irisBlue = Color(0xFF31A8FF)
private val irisGrey = Color(0xFFB9D4E8)

private data class AssessmentQuestion(val title: String, val options: List<String>)
private val questions = listOf(
    AssessmentQuestion("Reading threshold", listOf("The smallest line is comfortable", "The second line is comfortable", "Only the larger lines are comfortable", "I need the largest line")),
    AssessmentQuestion("Character definition", listOf("All character groups look clear", "A few characters look similar", "Several characters are hard to distinguish")),
    AssessmentQuestion("Contrast preference", listOf("Dark text on a light background", "Light text on a dark background", "Very strong contrast", "Softer contrast is easier")),
    AssessmentQuestion("Colour separation", listOf("The colour samples look distinct", "Some colours look similar", "Several colours are difficult to distinguish")),
    AssessmentQuestion("Line tracking", listOf("I follow each line easily", "I sometimes lose my place", "I need more space between lines")),
    AssessmentQuestion("Character weight", listOf("Regular text feels clearest", "Medium weight feels clearest", "Bold text feels clearest", "No strong preference")),
    AssessmentQuestion("Line spacing", listOf("Compact lines are easiest", "Balanced spacing is easiest", "Wide spacing is easiest", "No strong preference")),
    AssessmentQuestion("Letter spacing", listOf("Tight spacing is clearest", "Balanced spacing is clearest", "Wider spacing is clearest", "No strong preference"))
)

private data class VisionSettings(
    val text: Int = 18, val spacing: Int = 1, val contrast: Int = 1, val warmth: Int = 0,
    val motion: Boolean = false, val definition: Int = 1, val tracking: Int = 0, val sharpness: Int = 1,
    val edgeBoost: Int = 2, val weightBoost: Int = 2, val characterGap: Int = 1,
    val lineGap: Int = 2, val focusMode: Boolean = false, val filterMode: Int = 0
) {
    fun encode() = "$text,$spacing,$contrast,$warmth,$motion,$definition,$tracking,$sharpness,$edgeBoost,$weightBoost,$characterGap,$lineGap,$focusMode,$filterMode"
    companion object {
        fun decode(raw: String?): VisionSettings = try {
            val p = raw!!.split(",")
            VisionSettings(
                p[0].toInt(), p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toBoolean(),
                p.getOrNull(5)?.toInt() ?: 1, p.getOrNull(6)?.toInt() ?: 0, p.getOrNull(7)?.toInt() ?: 1,
                p.getOrNull(8)?.toInt() ?: 2, p.getOrNull(9)?.toInt() ?: 2,
                p.getOrNull(10)?.toInt() ?: 1, p.getOrNull(11)?.toInt() ?: 2,
                p.getOrNull(12)?.toBoolean() ?: false, p.getOrNull(13)?.toInt() ?: 0
            )
        } catch (_: Exception) { VisionSettings() }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF00D9FF), secondary = Color(0xFFFFB84D), background = Color(0xFF050D1B), surface = Color(0xFF10243B), onPrimary = Color(0xFF03101D), onSecondary = Color(0xFF101B30), onBackground = Color(0xFFEAF7FF), onSurface = Color(0xFFEAF7FF))) {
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
    var savedProfile by remember { mutableStateOf(prefs.getString("custom_profile", null)) }
    var profileAiBusy by remember { mutableStateOf(false) }
    val aiScope = rememberCoroutineScope()
    var showAssessment by rememberSaveable { mutableStateOf(false) }
    var aiTextEnhancement by remember { mutableStateOf(prefs.getBoolean("ai_text_enhancement", true)) }
    var enhancementStrength by remember { mutableIntStateOf(prefs.getInt("ai_text_enhancement_strength", 70).coerceIn(0, 100)) }
    var assistantEnabled by remember { mutableStateOf(prefs.getBoolean("assistant_requested", false) && prefs.getBoolean("accessibility_disclosure_accepted", false)) }
    var showAccessibilityDisclosure by rememberSaveable { mutableStateOf(prefs.getBoolean("assistant_requested", false) && !prefs.getBoolean("accessibility_disclosure_accepted", false)) }
    var androidApplyStatus by remember { mutableStateOf("Android-wide text size has not been applied yet.") }
    var prescriptionAdjustment by remember { mutableStateOf(prefs.getFloat("generic_vision_adjustment", 0f).coerceIn(-5f, 5f)) }
    var testerName by remember { mutableStateOf(prefs.getString("beta_tester_name", "") ?: "") }
    var betaStartedAt by remember { mutableStateOf(prefs.getLong("beta_started_at", 0L)) }
    var betaFeedback by remember { mutableStateOf(prefs.getString("beta_feedback_draft", "") ?: "") }
    var betaRating by remember { mutableIntStateOf(prefs.getInt("beta_rating", 0)) }
    var betaFeedbackSaved by remember { mutableStateOf(prefs.getString("beta_feedback_saved", "") ?: "") }
    if (betaStartedAt == 0L) { betaStartedAt = System.currentTimeMillis(); prefs.edit().putLong("beta_started_at", betaStartedAt).apply() }
    val accent = blue

    LaunchedEffect(settings) { prefs.edit().putString("settings", settings.encode()).apply() }
    LaunchedEffect(prescriptionAdjustment) { prefs.edit().putFloat("generic_vision_adjustment", prescriptionAdjustment).apply() }
    LaunchedEffect(aiTextEnhancement, enhancementStrength) {
        prefs.edit().putBoolean("ai_text_enhancement", aiTextEnhancement)
            .putInt("ai_text_enhancement_strength", enhancementStrength).apply()
    }

    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, (settings.text / 18f).coerceIn(0.8f, 1.8f))) {
    Surface(Modifier.fillMaxSize(), color = pale) {
        Box(Modifier.fillMaxSize()) {
            AuroraBackdrop(reducedMotion = settings.motion, modifier = Modifier.fillMaxSize())
            Column(
            Modifier.fillMaxSize().background(Color(0xB8071020)).verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1B31)), shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), border = BorderStroke(1.dp, Color(0x9900D9FF))) {
                Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF07506A), Color(0xFF21154A), Color(0xFF102E50), Color(0xFF073D49)))).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    androidx.compose.foundation.Image(
                        painter = painterResource(id = R.drawable.lumaveyra_vision_core),
                        contentDescription = "Official LUMAVEYRA Vision Core company logo, original illuminated iris and wordmark",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(174.dp)
                    )
                    Text("NEON VISION  •  ADAPTIVE DISPLAY SYSTEM", color = Color(0xFF9AF4FF), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                    Text("Your Screen. Your Vision. Your Way.", color = Color(0xFFEAF8FF), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            SectionCard("1. ADAPTIVE VISION ENGINE", "Personalised on-screen readability calibration. Compare the visual samples at your normal reading distance and choose what is clearest and most comfortable. This is not a clinical eye test or diagnosis.") {
                if (showAssessment) {
                    Text("Question ${questionIndex + 1} of ${questions.size}", color = blue, fontWeight = FontWeight.Bold)
                    Text(questions[questionIndex].title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    when (questionIndex) {
                        0 -> Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("E F P T O Z", fontSize = 12.sp, color = Color.Black)
                                Text("L P E D F C", fontSize = 16.sp, color = Color.Black)
                                Text("P E C F D", fontSize = 20.sp, color = Color.Black)
                                Text("E D F P", fontSize = 26.sp, color = Color.Black)
                            }
                        }
                        1 -> Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("O 0 Q D", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Text("I  l  1  |  S  5  |  B  8", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Text("rn  m  |  cl  d  |  vv  w", fontSize = 22.sp, color = Color.Black)
                            }
                        }
                        2 -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(Color(0xFF777777), Color(0xFF333333), Color.Black, Color(0xFF111827)).forEachIndexed { i, shade ->
                                Card(colors = CardDefaults.cardColors(containerColor = shade)) {
                                    Text("Read this sample  •  ${i + 1}", Modifier.fillMaxWidth().padding(12.dp), color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        3 -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(Color(0xFFB54B55), Color(0xFF3F8C75), Color(0xFF477DB5), Color(0xFFB58A38)).forEach { shade ->
                                Card(Modifier.weight(1f).height(54.dp), colors = CardDefaults.cardColors(containerColor = shade)) { }
                            }
                        }
                        4 -> Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Text("Clear lines help you keep your place.\n\nEach line should feel distinct and easy to follow.", Modifier.padding(16.dp), color = Color.Black, lineHeight = 26.sp)
                        }
                        5 -> Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F4FA))) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Compare character definition", color = Color(0xFF17243B), fontWeight = FontWeight.Bold)
                                Text("Clear vision starts with comfortable detail.", color = Color(0xFF17243B), fontSize = 20.sp, fontWeight = FontWeight.Normal)
                                Text("Clear vision starts with comfortable detail.", color = Color(0xFF17243B), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                                Text("Clear vision starts with comfortable detail.", color = Color(0xFF17243B), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        6 -> Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F4FA))) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("Compare line spacing", color = Color(0xFF17243B), fontWeight = FontWeight.Bold)
                                Text("Read each line at your normal pace.\nThe next line should be easy to find.", color = Color(0xFF17243B), fontSize = 17.sp, lineHeight = 22.sp)
                                Text("Read each line at your normal pace.\nThe next line should be easy to find.", color = Color(0xFF17243B), fontSize = 17.sp, lineHeight = 31.sp)
                                Text("Read each line at your normal pace.\nThe next line should be easy to find.", color = Color(0xFF17243B), fontSize = 17.sp, lineHeight = 39.sp)
                            }
                        }
                        else -> Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F4FA))) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Text("Compare letter spacing", color = Color(0xFF17243B), fontWeight = FontWeight.Bold)
                                Text("minimum spacing  clarity  focus", color = Color(0xFF17243B), fontSize = 19.sp, letterSpacing = 0.sp)
                                Text("balanced spacing  clarity  focus", color = Color(0xFF17243B), fontSize = 19.sp, letterSpacing = 1.sp)
                                Text("wide spacing  clarity  focus", color = Color(0xFF17243B), fontSize = 19.sp, letterSpacing = 2.sp)
                            }
                        }
                    }
                    questions[questionIndex].options.forEachIndexed { index, option ->
                        OutlinedButton(
                            onClick = {
                                if (answers.size > questionIndex) answers[questionIndex] = index else answers.add(index)
                                if (questionIndex < questions.lastIndex) questionIndex++ else {
                                    val completedAnswers = answers.toList()
                                    val result = buildRecommendation(completedAnswers)
                                    settings = recommendedSettings(completedAnswers)
                                    recommendation = result
                                    prefs.edit().putString("recommendation", result).putBoolean("assessment_done", true).apply()
                                    assessmentDone = true
                                    showAssessment = false
                                    questionIndex = 0
                                    if (BuildConfig.AI_BASE_URL.isNotBlank()) {
                                        profileAiBusy = true
                                        recommendation = "$result\n\nLUMAVEYRA AI is creating your personalised starting profile…"
                                        aiScope.launch {
                                            try {
                                                val profile = AiClient.recommend(BuildConfig.AI_BASE_URL, completedAnswers)
                                                settings = VisionSettings(
                                                    profile.text, profile.spacing, profile.contrast, profile.warmth,
                                                    profile.motion, profile.definition, profile.tracking, profile.sharpness,
                                                    profile.edgeBoost, profile.weightBoost, profile.characterGap,
                                                    profile.lineGap, profile.focusMode, profile.filterMode
                                                )
                                                recommendation = "Your AI-personalised starting profile is ready. You can change every setting in the Personal Display Studio.\n\n${profile.explanation}\n\nThis is a reading-comfort preference profile, not an eyesight measurement or prescription."
                                            } catch (_: Exception) {
                                                recommendation = "$result\n\nLive AI profile generation was unavailable. Your on-device starting profile remains applied."
                                            } finally {
                                                prefs.edit().putString("recommendation", recommendation).apply()
                                                profileAiBusy = false
                                            }
                                        }
                                    }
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
                    if (profileAiBusy) {
                        Text("AI PERSONALISATION  •  CREATING YOUR PROFILE", color = blue, fontWeight = FontWeight.Bold)
                    } else if (BuildConfig.AI_BASE_URL.isBlank()) {
                        Text("Offline profile mode: your starting settings are calculated on this device. Connect the backend to enable AI-generated profiles.", color = ink, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(recommendation, color = ink)
                }
            }

            SectionCard("2. PERSONAL DISPLAY STUDIO", "Personalise how sample text is presented. Your generic vision adjustment is a comfort control, not an optical prescription.") {
                Text("GENERIC VISION ADJUSTMENT", color = blue, fontWeight = FontWeight.Bold)
                Text("Move towards minus or plus and watch the sample change immediately.")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("−  Minus", color = ink)
                    Text("${if (prescriptionAdjustment > 0f) "+" else ""}${"%.2f".format(prescriptionAdjustment)}", color = blue, fontWeight = FontWeight.Bold)
                    Text("Plus  +", color = ink)
                }
                Slider(value = prescriptionAdjustment, onValueChange = { prescriptionAdjustment = it }, valueRange = -5f..5f, steps = 39)
                val blurRadiusPx = if (prescriptionAdjustment < 0f) kotlin.math.abs(prescriptionAdjustment) * 0.48f else 0f
                val clarityLevel = (prescriptionAdjustment / 5f).coerceIn(0f, 1f)
                val softnessLevel = (-prescriptionAdjustment / 5f).coerceIn(0f, 1f)
                val sampleInk = when {
                    prescriptionAdjustment > 0f -> Color(
                        red = (16f * (1f - clarityLevel)).toInt().coerceIn(0, 16) / 255f,
                        green = (24f * (1f - clarityLevel)).toInt().coerceIn(0, 24) / 255f,
                        blue = (32f * (1f - clarityLevel)).toInt().coerceIn(0, 32) / 255f
                    )
                    prescriptionAdjustment < 0f -> Color(0xFF101820).copy(alpha = 1f - softnessLevel * 0.28f)
                    else -> Color(0xFF101820)
                }
                val edgeWeight = when {
                    prescriptionAdjustment >= 3f -> FontWeight.Medium
                    prescriptionAdjustment <= -3f -> FontWeight.Light
                    else -> FontWeight.Normal
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F9FD))) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("LIVE FOCUS SIMULATION • ADJUSTS WITH THE SLIDER", color = Color(0xFF087E9A), fontWeight = FontWeight.Bold)
                        Text(
                            "The quick brown fox jumps over the lazy dog. Clear, comfortable text can make everyday reading easier.",
                            modifier = Modifier.graphicsLayer {
                                renderEffect = if (Build.VERSION.SDK_INT >= 31 && blurRadiusPx > 0f) {
                                    android.graphics.RenderEffect.createBlurEffect(
                                        blurRadiusPx, blurRadiusPx, android.graphics.Shader.TileMode.DECAL
                                    ).asComposeRenderEffect()
                                } else null
                            },
                            color = sampleInk,
                            fontSize = 20.sp,
                            fontWeight = edgeWeight,
                            letterSpacing = (clarityLevel * 0.28f - softnessLevel * 0.08f).sp,
                            lineHeight = 30.sp
                        )
                        Text(
                            when {
                                prescriptionAdjustment <= -3f -> "SOFTER FOCUS  •  simulated optical defocus"
                                prescriptionAdjustment >= 3f -> "ENHANCED DEFINITION  •  stronger edge contrast and separation"
                                prescriptionAdjustment > 0f -> "GENTLE CLARITY  •  increased contrast and character separation"
                                prescriptionAdjustment < 0f -> "GENTLE SOFTENING  •  simulated loss of focus"
                                else -> "ORIGINAL FOCUS  •  neutral rendering"
                            },
                            color = Color(0xFF42516A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Text("Minus now applies a real blur effect to this LUMAVEYRA preview (Android 12 and newer); plus increases text contrast and character separation. This is a visual focus simulation, not a measurement or correction of eyesight. Android does not let an ordinary app rewrite the native text in every other app, so background enhancement remains limited to supported experiences.", style = MaterialTheme.typography.bodySmall)
                Text("Text size: ${settings.text} sp")
                Slider(settings.text.toFloat(), { settings = settings.copy(text = it.toInt()) }, valueRange = 14f..30f)
                Text("Line and content spacing: ${settings.spacing}")
                Slider(settings.spacing.toFloat(), { settings = settings.copy(spacing = it.toInt()) }, valueRange = 0f..4f, steps = 3)
                Text("Contrast: ${listOf("Soft", "Standard", "Strong", "Maximum")[settings.contrast]}")
                Slider(settings.contrast.toFloat(), { settings = settings.copy(contrast = it.toInt()) }, valueRange = 0f..3f, steps = 2)
                Text("Text definition: ${listOf("Soft", "Balanced", "Crisp", "Bold edges")[settings.definition]}")
                Slider(settings.definition.toFloat(), { settings = settings.copy(definition = it.toInt()) }, valueRange = 0f..3f, steps = 2)
                Text("Edge clarity: ${listOf("Natural", "Defined", "Crisp", "Maximum emphasis")[settings.sharpness]}")
                Slider(settings.sharpness.toFloat(), { settings = settings.copy(sharpness = it.toInt()) }, valueRange = 0f..3f, steps = 2)
                Text("Adjusts weight and contrast in LUMAVEYRA previews; it cannot sharpen pixels in other apps.", style = MaterialTheme.typography.bodySmall)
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


            SectionCard("3. AI TEXT CLARITY & FOCUS", "Personalise text presentation to make digital content more comfortable and easier to distinguish. LUMAVEYRA is not a glasses replacement, medical device, eyesight test or substitute for prescribed eyewear or professional eye care.") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("AI TEXT ENHANCEMENT", color = blue, fontWeight = FontWeight.Bold)
                        Text("Locally re-render supported text with adjustable definition, weight, spacing and contrast. Cross-app support is being developed carefully within Android limits.", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(aiTextEnhancement, { aiTextEnhancement = it })
                }
                Text("Enhancement strength: $enhancementStrength%")
                Slider(enhancementStrength.toFloat(), { enhancementStrength = it.toInt() }, valueRange = 0f..100f, steps = 19, enabled = aiTextEnhancement)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        aiTextEnhancement = true
                        enhancementStrength = 70
                        settings = settings.copy(weightBoost = maxOf(settings.weightBoost, 2), edgeBoost = maxOf(settings.edgeBoost, 2), characterGap = maxOf(settings.characterGap, 1), lineGap = maxOf(settings.lineGap, 2))
                    }, modifier = Modifier.weight(1f)) { Text("Auto optimise") }
                    OutlinedButton(onClick = { enhancementStrength = 0 }, modifier = Modifier.weight(1f)) { Text("Original style") }
                }
                val edgeBoost = settings.edgeBoost
                val weightBoost = settings.weightBoost
                val characterGap = settings.characterGap
                val lineGap = settings.lineGap
                val focusMode = settings.focusMode
                val filterMode = settings.filterMode
                LaunchedEffect(edgeBoost, weightBoost, characterGap, lineGap, focusMode, filterMode) {
                    prefs.edit().putInt("clarity_edge", edgeBoost).putInt("clarity_weight", weightBoost)
                        .putInt("clarity_character_gap", characterGap).putInt("clarity_line_gap", lineGap)
                        .putBoolean("clarity_focus", focusMode).putInt("clarity_filter", filterMode).apply()
                }
                Text("Edge emphasis: $edgeBoost / 4")
                Slider(edgeBoost.toFloat(), { settings = settings.copy(edgeBoost = it.toInt()) }, valueRange = 0f..4f, steps = 3)
                Text("Text weight: " + listOf("Light", "Regular", "Medium", "Semi-bold", "Bold")[weightBoost])
                Slider(weightBoost.toFloat(), { settings = settings.copy(weightBoost = it.toInt()) }, valueRange = 0f..4f, steps = 3)
                Text("Character separation: $characterGap")
                Slider(characterGap.toFloat(), { settings = settings.copy(characterGap = it.toInt()) }, valueRange = 0f..4f, steps = 3)
                Text("Reading line spacing: $lineGap")
                Slider(lineGap.toFloat(), { settings = settings.copy(lineGap = it.toInt()) }, valueRange = 0f..4f, steps = 3)
                Text("Visual filter")
                listOf("Neutral", "Warm", "Soft amber", "Cool blue", "Greyscale-style").forEachIndexed { index, label ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.RadioButton(selected = filterMode == index, onClick = { settings = settings.copy(filterMode = index) })
                        Text(label)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Reading focus guide", Modifier.weight(1f))
                    Switch(focusMode, { settings = settings.copy(focusMode = it) })
                }
                val sampleBackground = when (filterMode) {
                    1 -> Color(0xFFFFF0D8)
                    2 -> Color(0xFFFFE6B8)
                    3 -> Color(0xFFE5F1FF)
                    4 -> Color(0xFFE8E8E8)
                    else -> Color(0xFFF7F9FD)
                }
                Card(colors = CardDefaults.cardColors(containerColor = sampleBackground)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("LIVE CLARITY SAMPLE", color = Color(0xFF087E9A), fontWeight = FontWeight.Bold)
                        Text("Distinct characters. Comfortable reading. Focused lines.",
                            color = Color(0xFF101820), fontSize = settings.text.sp,
                            fontWeight = listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)[weightBoost],
                            letterSpacing = (characterGap * 0.35f).sp,
                            lineHeight = (settings.text + 8 + lineGap * 3).sp)
                        if (focusMode) {
                            Text("READING FOCUS  •  Keep your place one line at a time", color = Color(0xFF07506A), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text("LUMAVEYRA aims to improve perceived screen clarity beyond the standard options Android exposes, using personal display preferences and locally rendered text where supported. It cannot restore missing image detail, correct eyesight or replace glasses. It is not a medical device, diagnosis, eye test or substitute for prescribed eyewear or professional eye care.", style = MaterialTheme.typography.bodySmall)
            }

            SectionCard("5. PERSONAL VISION PROFILES", "Save your current settings under a name. The saved profile remains on this device.") {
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

            SectionCard("6. Android accessibility support", "Optional, user-enabled background support. LUMAVEYRA will only apply cross-app visual adjustments where Android exposes enough information to do so safely. If text position, background or interaction cannot be handled reliably, it will leave that content unchanged.") {
                Text("Last detected app: $lastApp", color = ink)
                Text("Visible text nodes detected: " + prefs.getInt("visible_text_nodes", 0), color = ink)
                Text("Privacy-first design: processing stays on this device; no screen text is sent to LUMAVEYRA AI by this accessibility feature.", color = Color(0xFF9AF4FF), style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("I want to enable the Android service", Modifier.weight(1f))
                    Switch(assistantEnabled, { enabled ->
                        if (enabled) {
                            if (prefs.getBoolean("accessibility_disclosure_accepted", false)) {
                                assistantEnabled = true
                                prefs.edit().putBoolean("assistant_requested", true).apply()
                            } else {
                                showAccessibilityDisclosure = true
                            }
                        } else {
                            assistantEnabled = false
                            prefs.edit().putBoolean("assistant_requested", false).apply()
                        }
                    })
                }
                Button(onClick = {
                    if (prefs.getBoolean("accessibility_disclosure_accepted", false)) onOpenAccessibility()
                    else showAccessibilityDisclosure = true
                }, modifier = Modifier.fillMaxWidth()) { Text("Review disclosure and open Android settings") }
                Text("On Samsung phones, if Android says “Restricted setting”, first open Settings > Apps > Lumaveyra > three-dot menu > Allow restricted settings. Then return to Accessibility > Installed apps, select Lumaveyra and switch the service on. Android requires this confirmation for some sideloaded apps; Lumaveyra cannot bypass it. Return here afterwards and tap Refresh detected app.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = {
                    lastApp = prefs.getString("last_app", "Not detected yet") ?: "Not detected yet"
                }, modifier = Modifier.fillMaxWidth()) { Text("Refresh detected app") }
            }

            if (showAccessibilityDisclosure) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showAccessibilityDisclosure = false },
                    title = { Text("Before enabling reading support") },
                    text = {
                        Text("LUMAVEYRA’s optional Android accessibility service can inspect text and content descriptions that supported apps expose while the service is enabled. Future cross-app visual adjustments may use carefully positioned accessibility overlays, but only where they can be aligned without obscuring controls or disrupting interaction. Some apps expose incomplete or no readable text, so support will vary and unsupported content will be left unchanged. Password fields are excluded. Screen text is processed locally and is not sent to LUMAVEYRA AI by this feature. You remain in control and can switch the service off at any time in Android Accessibility settings. LUMAVEYRA is not a glasses replacement or medical device and does not replace prescribed eyewear or professional eye care. Do you want to continue?")
                    },
                    confirmButton = {
                        Button(onClick = {
                            prefs.edit().putBoolean("accessibility_disclosure_accepted", true)
                                .putBoolean("assistant_requested", true).apply()
                            assistantEnabled = true
                            showAccessibilityDisclosure = false
                            onOpenAccessibility()
                        }) { Text("I understand — continue") }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = {
                            prefs.edit().putBoolean("assistant_requested", false).apply()
                            assistantEnabled = false
                            showAccessibilityDisclosure = false
                        }) { Text("Not now") }
                    }
                )
            }

            SectionCard("8. Beta test checklist", "Use these checks to record what works on your Galaxy S22.") {
                Text("• Complete the assessment and retake it with different answers.")
                Text("• Change every slider and confirm the preview visibly changes.")
                Text("• Save a profile, change settings, then apply the saved profile.")
                Text("• Enable the accessibility service and switch between supported apps; verify that unsupported screens remain untouched and no controls are covered.")
                Text("• Try all Text Clarity controls and compare the live sample.")
                Text("• Check that passwords and private screen text are not captured or uploaded.")
                Text("• Compare LUMAVEYRA’s preview with WhatsApp, Facebook and Chrome. Cross-app rendering is experimental and must never obstruct controls, links, typing or scrolling.")
            }
            SectionCard("9. FULL BETA TEST • 7 DAYS", "This installation keeps its own seven-day test period and feedback on this device. Install the same APK on each tester’s phone and enter a different tester name so feedback stays separate.") {
                val elapsedDays = ((System.currentTimeMillis() - betaStartedAt).coerceAtLeast(0L) / 86400000L).toInt() + 1
                val daysRemaining = (7 - elapsedDays).coerceAtLeast(0)
                Text("TEST DAY $elapsedDays OF 7", color = blue, fontWeight = FontWeight.Bold)
                Text(if (daysRemaining > 0) "$daysRemaining days remaining in this device’s beta period." else "The seven-day test period has ended. You can still review and save your feedback.")
                OutlinedTextField(value = testerName, onValueChange = { testerName = it; prefs.edit().putString("beta_tester_name", it).apply() }, label = { Text("Tester name (e.g. Ian or Faye)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text("Overall experience")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { score ->
                        OutlinedButton(onClick = { betaRating = score; prefs.edit().putInt("beta_rating", score).apply() }) { Text(if (betaRating == score) "★ $score" else "$score") }
                    }
                }
                OutlinedTextField(value = betaFeedback, onValueChange = { betaFeedback = it; prefs.edit().putString("beta_feedback_draft", it).apply() }, label = { Text("What worked well? What was unclear, uncomfortable or broken? Which apps did you test?") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
                Button(onClick = {
                    val stamp = java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.UK).format(java.util.Date())
                    val scoreText = if (betaRating == 0) "Not rated" else betaRating.toString()
                    val entry = "[$stamp] Tester: " + testerName.ifBlank { "Unnamed" } + " | Day $elapsedDays/7 | Rating: $scoreText/5\n" + betaFeedback
                    betaFeedbackSaved = if (betaFeedbackSaved.isBlank()) entry else betaFeedbackSaved + "\n\n" + entry
                    prefs.edit().putString("beta_feedback_saved", betaFeedbackSaved).putString("beta_feedback_draft", "").apply()
                    betaFeedback = ""
                }, modifier = Modifier.fillMaxWidth(), enabled = betaFeedback.isNotBlank()) { Text("Save this feedback on this phone") }
                if (betaFeedbackSaved.isNotBlank()) {
                    Text("Saved feedback is stored locally on this device. It is not automatically sent to us.", color = Color(0xFF9AF4FF), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { (context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("LUMAVEYRA beta feedback", betaFeedbackSaved)) }, modifier = Modifier.fillMaxWidth()) { Text("Copy saved feedback to share") }
                }
                Text("Test the same features independently on each phone: clarity slider, text size, contrast, character spacing, line spacing, profiles and Android accessibility behaviour. Record any flicker, misplaced text, blocked buttons, typing or scrolling problems immediately and switch the accessibility service off if it interferes with another app.", style = MaterialTheme.typography.bodySmall)
                Text("LUMAVEYRA is a screen-clarity and visual-comfort tool, not a glasses replacement, medical device, eyesight test or substitute for prescribed eyewear or professional eye care.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFD28A))
            }
            Text("LUMAVEYRA  •  LUMANATE YOUR VISION", color = Color(0xFF00D9FF), fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
            Text("Your visual preferences and profiles are stored locally on this device.", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9FB2C8))
            Spacer(Modifier.height(18.dp))
        }
        }
    }
    }
}


@Composable
private fun AuroraBackdrop(reducedMotion: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "lumaveyra-aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora-drift"
    )
    val shimmer by transition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora-shimmer"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val motion = if (reducedMotion) 0f else drift
        val glow = if (reducedMotion) 0.24f else shimmer
        drawRect(Color(0xFF030713))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF075B78).copy(alpha = glow), Color(0xFF075B78).copy(alpha = 0.02f), Color.Transparent),
                center = Offset(w * (0.16f + motion * 0.30f), h * 0.18f),
                radius = w * 0.92f
            ),
            radius = w * 0.92f,
            center = Offset(w * (0.16f + motion * 0.30f), h * 0.18f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF512A91).copy(alpha = glow * 0.86f), Color(0xFF512A91).copy(alpha = 0.02f), Color.Transparent),
                center = Offset(w * (0.92f - motion * 0.24f), h * 0.48f),
                radius = w * 0.88f
            ),
            radius = w * 0.88f,
            center = Offset(w * (0.92f - motion * 0.24f), h * 0.48f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF007E83).copy(alpha = glow * 0.62f), Color.Transparent),
                center = Offset(w * 0.42f, h * 0.94f),
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = Offset(w * 0.42f, h * 0.94f)
        )
        val gridColor = Color(0xFF83EFFF).copy(alpha = 0.035f)
        val step = 34.dp.toPx()
        var x = 0f
        while (x < w) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 0.6.dp.toPx())
            x += step
        }
        var y = 0f
        while (y < h) {
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 0.6.dp.toPx())
            y += step
        }
        drawLine(
            Color(0xFF58E8FF).copy(alpha = if (reducedMotion) 0.025f else 0.07f),
            Offset(w * (0.08f + motion * 0.12f), h * 0.34f),
            Offset(w * (0.72f + motion * 0.08f), h * 0.16f),
            strokeWidth = 1.2.dp.toPx()
        )
    }
}

@Composable
private fun SectionCard(title: String, description: String, content: @Composable () -> Unit) {
    val sectionNumber = title.substringBefore(".").toIntOrNull() ?: 1
    val accent = when (sectionNumber % 6) {
        1 -> Color(0xFF62E8FF)
        2 -> Color(0xFF63B8FF)
        3 -> Color(0xFFB59BFF)
        4 -> Color(0xFFFFC36B)
        5 -> Color(0xFF70E6B2)
        else -> Color(0xFFFF8FCB)
    }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xD9071020)), elevation = CardDefaults.cardElevation(defaultElevation = 10.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), border = BorderStroke(1.dp, accent.copy(alpha = 0.68f))) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(accent.copy(alpha = 0.23f), Color(0xE61A1740), Color(0xE6082036), Color(0xE60B2934)))).padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Text("✧  $title", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent, letterSpacing = 0.8.sp)
            Text(description, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE0EAF6))
            content()
        }
    }
}

@Composable
private fun PreviewPanel(s: VisionSettings) {
    val textColor = if (s.contrast >= 2 || s.sharpness >= 2) Color.Black else Color(0xFF42516A)
    val bg = if (s.warmth > 50) Color(0xFFFFF1D8) else if (s.contrast == 3) Color.White else Color(0xFFF7F9FD)
    Card(colors = CardDefaults.cardColors(containerColor = bg)) {
        Column(Modifier.padding((12 + s.spacing * 3).dp), verticalArrangement = Arrangement.spacedBy((4 + s.spacing * 3).dp)) {
            Text("Preview: reading sample", fontWeight = FontWeight.Bold, color = textColor)
            Text("Your screen, your way.", fontSize = s.text.sp, fontWeight = when (maxOf(s.definition, s.sharpness)) { 0 -> FontWeight.Normal; 1 -> FontWeight.Medium; 2 -> FontWeight.SemiBold; else -> FontWeight.Bold }, letterSpacing = (s.tracking * 0.25f).sp, color = textColor, lineHeight = (s.text + 8).sp)
            Text("This sample changes as you adjust text size, spacing, contrast, warmth, definition and letter spacing. Compare the character shapes at your normal viewing distance.", fontSize = (s.text - 2).sp, fontWeight = when (maxOf(s.definition, s.sharpness)) { 0 -> FontWeight.Normal; 1 -> FontWeight.Medium; 2 -> FontWeight.SemiBold; else -> FontWeight.Bold }, letterSpacing = (s.tracking * 0.25f).sp, color = textColor, lineHeight = (s.text + 8 + s.spacing * 2).sp)
            Text(if (s.motion) "Reduced motion preview is selected." else "Standard motion preview.", color = textColor, fontSize = 12.sp)
        }
    }
}

private fun recommendedSettings(a: List<Int>): VisionSettings {
    val size = when (a.getOrNull(0) ?: 1) { 0 -> 16; 1 -> 19; 2 -> 23; else -> 27 }
    val characterDefinition = when (a.getOrNull(1) ?: 1) { 0 -> 1; 1 -> 2; else -> 3 }
    val preferredWeight = when (a.getOrNull(5) ?: 3) { 0 -> 0; 1 -> 1; 2 -> 2; else -> 1 }
    val definition = maxOf(characterDefinition, preferredWeight)
    val contrast = when (a.getOrNull(2) ?: 1) { 0 -> 2; 1 -> 2; 2 -> 3; else -> 1 }
    val lineTracking = when (a.getOrNull(4) ?: 0) { 0 -> 0; 1 -> 2; else -> 3 }
    val linePreference = when (a.getOrNull(6) ?: 1) { 0 -> 1; 1 -> 2; 2 -> 4; else -> 2 }
    val spacing = maxOf(lineTracking, linePreference).coerceIn(0, 4)
    val tracking = when (a.getOrNull(7) ?: 1) { 0 -> 0; 1 -> 1; 2 -> 3; else -> 1 }
    val edgeClarity = when (a.getOrNull(1) ?: 1) { 0 -> 0; 1 -> 1; 2 -> 2; else -> 3 }
    return VisionSettings(size, spacing, contrast, 0, false, definition, tracking, edgeClarity)
}

private fun buildRecommendation(a: List<Int>): String {
    if (a.size < questions.size) return "Complete the visual assessment to create your starting profile."
    val s = recommendedSettings(a)
    return "Your LUMAVEYRA starting profile has been applied: text ${s.text} sp, ${listOf("soft", "standard", "strong", "maximum")[s.contrast]} contrast, ${listOf("soft", "balanced", "crisp", "bold-edge")[s.definition]} definition and spacing level ${s.spacing}. These are display preferences inferred from your on-screen responses, not an eyesight measurement. You can adjust every control below."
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
