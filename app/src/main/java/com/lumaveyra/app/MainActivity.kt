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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONObject

private val ink = Color(0xFF071321)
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

private data class VisionTextStyle(val font: Int = 0, val filter: Int = 0, val weight: Int = 1, val tracking: Int = 1, val leading: Int = 1) {
    fun encode() = "$font,$filter,$weight,$tracking,$leading"
    companion object {
        fun decode(raw: String?): VisionTextStyle = try {
            val p = raw!!.split(",")
            VisionTextStyle(p[0].toInt().coerceIn(0, 3), p[1].toInt().coerceIn(0, 4), p[2].toInt().coerceIn(0, 2), p[3].toInt().coerceIn(0, 4), p[4].toInt().coerceIn(0, 3))
        } catch (_: Exception) { VisionTextStyle() }
    }
}

private data class VisionSettings(val text: Int = 18, val spacing: Int = 1, val contrast: Int = 1, val warmth: Int = 0, val motion: Boolean = false, val definition: Int = 1, val tracking: Int = 0, val sharpness: Int = 1) {
    fun encode() = "$text,$spacing,$contrast,$warmth,$motion,$definition,$tracking,$sharpness"
    companion object {
        fun decode(raw: String?): VisionSettings = try {
            val p = raw!!.split(",")
            VisionSettings(p[0].toInt(), p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toBoolean(), p.getOrNull(5)?.toInt() ?: 1, p.getOrNull(6)?.toInt() ?: 0, p.getOrNull(7)?.toInt() ?: 1)
        } catch (_: Exception) { VisionSettings() }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF00D9FF), secondary = Color(0xFFFFB84D), background = Color(0xFF050D1B), surface = Color(0xFF10243B), onPrimary = Color(0xFF03101D), onSecondary = Color(0xFF101B30), onBackground = Color(0xFFEAF7FF), onSurface = Color(0xFFEAF7FF))) {
                val incomingText = intent?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
                    ?: intent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                LumaveyraApp(context = this, incomingText = incomingText)
            }
        }
    }
}

@Composable
private fun LumaveyraApp(context: Context, incomingText: String) {
    val prefs = remember { context.getSharedPreferences("lumaveyra_beta", Context.MODE_PRIVATE) }
    var settings by remember { mutableStateOf(VisionSettings.decode(prefs.getString("settings", null))) }
    var questionIndex by rememberSaveable { mutableIntStateOf(0) }
    val answers = remember { mutableStateListOf<Int>() }
    var assessmentDone by rememberSaveable { mutableStateOf(prefs.getBoolean("assessment_done", false)) }
    var recommendation by remember { mutableStateOf(prefs.getString("recommendation", "Complete the assessment to receive a starting recommendation.") ?: "") }
    var profileName by rememberSaveable { mutableStateOf("") }
    var savedProfile by remember { mutableStateOf(prefs.getString("custom_profile", null)) }
    var aiQuestion by rememberSaveable { mutableStateOf("") }
    var aiReply by remember { mutableStateOf("Hi, I’m Lumaveyra Guide. Ask me about reading comfort, contrast, spacing, glare or the settings in this beta. This guidance works offline; live online AI is not connected yet.") }
    var showAssessment by rememberSaveable { mutableStateOf(false) }
    var readerDraft by rememberSaveable { mutableStateOf(incomingText) }
    var visionTextDraft by rememberSaveable { mutableStateOf(incomingText.ifBlank { "Your words. Your vision. Your way." }) }
    var visionTextStyle by remember { mutableStateOf(VisionTextStyle.decode(prefs.getString("vision_text_style", null))) }
    var visionAiStatus by remember { mutableStateOf("Choose a sample and run AI Vision to create a personal text style. Live AI requires the secure backend.") }
    var readerOpen by rememberSaveable { mutableStateOf(false) }
    var androidApplyStatus by remember { mutableStateOf("System font scale has not been applied yet.") }
    var systemWriteAllowed by remember { mutableStateOf(Settings.System.canWrite(context)) }
    var aiBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val accent = blue

    LaunchedEffect(settings) { prefs.edit().putString("settings", settings.encode()).apply() }
    LaunchedEffect(visionTextStyle) { prefs.edit().putString("vision_text_style", visionTextStyle.encode()).apply() }

    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, (settings.text / 18f).coerceIn(0.8f, 1.8f))) {
    Surface(Modifier.fillMaxSize(), color = pale) {
        Column(
            Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF030711), Color(0xFF17102D), Color(0xFF102B40), Color(0xFF071321)))).verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1B31)), shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), border = BorderStroke(1.dp, Color(0x9900D9FF))) {
                Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF173C57), Color(0xFF17112D), Color(0xFF10243B), Color(0xFF332719)))).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    androidx.compose.foundation.Image(
                        painter = painterResource(id = R.drawable.lumaveyra_vision_core),
                        contentDescription = "Official LUMAVEYRA Vision Core company logo, original illuminated iris and wordmark",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(174.dp)
                    )
                    Text("VISUAL INTELLIGENCE EDITION  •  VERSION 1.3.0", color = Color(0xFF72E9FF), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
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
                                    val result = buildRecommendation(answers.toList())
                                    settings = recommendedSettings(answers.toList())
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

            SectionCard("2. PERSONAL DISPLAY STUDIO", "Tune the visual signal with fine control over size, spacing, contrast, warmth, character definition and edge clarity.") {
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

            SectionCard("3. INTELLIGENT READING MODE", "Paste or type text you want to read. LUMAVEYRA presents it in a clean, selectable reading view using your current display preferences. Text stays on this device.") {
                OutlinedTextField(
                    value = readerDraft,
                    onValueChange = { readerDraft = it },
                    label = { Text("Paste or type text to read") },
                    placeholder = { Text("Add an article extract, message or other text…") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 8
                )
                Button(
                    onClick = { readerOpen = readerDraft.isNotBlank() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = readerDraft.isNotBlank()
                ) { Text("Open reading view") }
                if (readerOpen && readerDraft.isNotBlank()) {
                    val (readerBackground, readerForeground) = visionPalette(visionTextStyle.filter)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = readerBackground),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding((18 + settings.spacing * 3).dp),
                            verticalArrangement = Arrangement.spacedBy((10 + settings.spacing * 2).dp)
                        ) {
                            Text(
                                "LUMAVEYRA READER",
                                color = Color(0xFF087E9A),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                letterSpacing = 1.5.sp
                            )
                            SelectionContainer {
                                Text(
                                    text = readerDraft,
                                    color = readerForeground,
                                    fontSize = settings.text.sp,
                                    fontFamily = visionFont(visionTextStyle.font),
                                    fontWeight = visionWeight(maxOf(visionTextStyle.weight, settings.definition, settings.sharpness).coerceIn(0, 2)),
                                    letterSpacing = (visionTextStyle.tracking * 0.35f).sp,
                                    lineHeight = (settings.text + 8 + visionTextStyle.leading * 4 + settings.spacing * 2).sp
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { readerOpen = false },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Close reading view") }
                } else {
                    Text("Your reading view will use the settings currently selected in Personal Display Studio.", style = MaterialTheme.typography.bodySmall)
                }
            }

            SectionCard("4. VISIONTEXT — WORD & LETTER DESIGN", "This is the new LUMAVEYRA text engine. It re-renders text inside LUMAVEYRA with different letterforms, weight, spacing and colour treatments — not just Android font scaling. You can also send selected text here from compatible apps using Android's text selection menu.") {
                OutlinedTextField(
                    value = visionTextDraft,
                    onValueChange = { visionTextDraft = it },
                    label = { Text("Text to redesign") },
                    placeholder = { Text("Type or paste a word, sentence or passage…") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 5
                )
                Text("LETTERFORM", color = blue, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Sans", "Serif", "Mono", "Script").forEachIndexed { i, label ->
                        OutlinedButton(onClick = { visionTextStyle = visionTextStyle.copy(font = i) }, modifier = Modifier.weight(1f), border = BorderStroke(1.dp, if (visionTextStyle.font == i) blue else Color.Gray)) { Text(label) }
                    }
                }
                Text("WORD FILTER", color = blue, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("Natural", "Night", "Warm paper", "High contrast", "Blue calm").forEachIndexed { i, label ->
                        OutlinedButton(onClick = { visionTextStyle = visionTextStyle.copy(filter = i) }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, if (visionTextStyle.filter == i) blue else Color.Gray)) { Text(if (visionTextStyle.filter == i) "✓  $label" else label, modifier = Modifier.fillMaxWidth()) }
                    }
                }
                Text("LETTER WEIGHT: ${listOf("Regular", "Medium", "Bold")[visionTextStyle.weight]}")
                Slider(visionTextStyle.weight.toFloat(), { visionTextStyle = visionTextStyle.copy(weight = it.toInt()) }, valueRange = 0f..2f, steps = 1)
                Text("LETTER SPACING: ${visionTextStyle.tracking}")
                Slider(visionTextStyle.tracking.toFloat(), { visionTextStyle = visionTextStyle.copy(tracking = it.toInt()) }, valueRange = 0f..4f, steps = 3)
                Text("LINE AIR / SPACING: ${visionTextStyle.leading}")
                Slider(visionTextStyle.leading.toFloat(), { visionTextStyle = visionTextStyle.copy(leading = it.toInt()) }, valueRange = 0f..3f, steps = 2)
                VisionTextPreview(visionTextDraft, visionTextStyle, settings.text, settings)
                Button(onClick = {
                    readerDraft = visionTextDraft
                    readerOpen = visionTextDraft.isNotBlank()
                }, modifier = Modifier.fillMaxWidth(), enabled = visionTextDraft.isNotBlank()) { Text("Apply this design in LUMAVEYRA Reader") }
                OutlinedButton(onClick = {
                    visionTextStyle = VisionTextStyle()
                    visionAiStatus = "Text design reset."
                }, modifier = Modifier.fillMaxWidth()) { Text("Reset word design") }
                Button(
                    onClick = {
                        if (visionTextDraft.isNotBlank() && !aiBusy && BuildConfig.VISION_AI_ENDPOINT.isNotBlank()) {
                            aiBusy = true
                            visionAiStatus = "AI is analysing your sample and visual preferences…"
                            val sample = visionTextDraft.take(1200)
                            scope.launch {
                                try {
                                    val response = AiVisionClient.ask(
                                        "Design an individual digital text presentation for this user-provided sample: " + sample +
                                        ". User preferences: font style index ${visionTextStyle.font}, filter index ${visionTextStyle.filter}, weight ${visionTextStyle.weight}, letter spacing ${visionTextStyle.tracking}, line spacing ${visionTextStyle.leading}. Return ONLY valid JSON with integer fields font (0 sans, 1 serif, 2 monospace, 3 cursive), filter (0 natural, 1 night, 2 warm paper, 3 high contrast, 4 blue calm), weight (0 regular, 1 medium, 2 bold), tracking (0-4), leading (0-3), and a short reason string. Do not diagnose eyesight.",
                                        settings.encode()
                                    )
                                    val start = response.indexOf('{')
                                    val end = response.lastIndexOf('}')
                                    if (start >= 0 && end > start) {
                                        val json = JSONObject(response.substring(start, end + 1))
                                        visionTextStyle = VisionTextStyle(
                                            json.optInt("font", visionTextStyle.font).coerceIn(0, 3),
                                            json.optInt("filter", visionTextStyle.filter).coerceIn(0, 4),
                                            json.optInt("weight", visionTextStyle.weight).coerceIn(0, 2),
                                            json.optInt("tracking", visionTextStyle.tracking).coerceIn(0, 4),
                                            json.optInt("leading", visionTextStyle.leading).coerceIn(0, 3)
                                        )
                                        visionAiStatus = "AI design applied. " + json.optString("reason", "Compare the new text treatment and adjust it to your preference.")
                                    } else {
                                        visionAiStatus = "AI suggestion received but could not be applied automatically: " + response.take(500)
                                    }
                                } catch (e: Exception) {
                                    visionAiStatus = "AI design is unavailable: ${e.message ?: "connection error"}. Manual text filters still work."
                                } finally { aiBusy = false }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = visionTextDraft.isNotBlank() && !aiBusy && BuildConfig.VISION_AI_ENDPOINT.isNotBlank()
                ) { Text(if (aiBusy) "AI designing text…" else "Create my AI text design") }
                Text(if (BuildConfig.VISION_AI_ENDPOINT.isBlank()) "AI CONNECTION NOT CONFIGURED — manual text design works now. Live personalised AI styling requires deployment of the secure backend and provider configuration." else visionAiStatus, color = if (BuildConfig.VISION_AI_ENDPOINT.isBlank()) irisAmber else ink)
                Text("Share selected text from another app and choose LUMAVEYRA to open it here. Android does not permit an ordinary app to redraw text inside unrelated apps; this reader applies your design to the text opened in LUMAVEYRA.", style = MaterialTheme.typography.bodySmall)
            }

            SectionCard("5. PERSONAL VISION PROFILES", "Save your current settings under a name. The saved profile remains on this device.") {
                OutlinedTextField(profileName, { profileName = it }, label = { Text("Profile name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(onClick = {
                    if (profileName.isNotBlank()) {
                        savedProfile = profileName.trim() + "|" + settings.encode() + "|" + visionTextStyle.encode()
                        prefs.edit().putString("custom_profile", savedProfile).apply()
                        profileName = ""
                    }
                }, modifier = Modifier.fillMaxWidth(), enabled = profileName.isNotBlank()) { Text("Save current profile") }
                if (savedProfile != null) {
                    val parts = savedProfile!!.split("|", limit = 3)
                    Text("Saved: ${parts[0]}", fontWeight = FontWeight.Bold)
                    Button(onClick = { settings = VisionSettings.decode(parts.getOrNull(1)); visionTextStyle = VisionTextStyle.decode(parts.getOrNull(2)) }, modifier = Modifier.fillMaxWidth()) { Text("Apply saved profile") }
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

            SectionCard("6. LUMAVEYRA GUIDE", "Personalised offline guidance is available. Genuine online AI is not connected in this release; scripted answers are not presented as live AI.") {
                Text("GUIDANCE ENGINE  •  OFFLINE MODE", color = blue, fontWeight = FontWeight.Bold)
                OutlinedTextField(aiQuestion, { aiQuestion = it }, label = { Text("Ask Lumaveyra Guide") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    if (aiQuestion.isNotBlank()) {
                        aiReply = offlineAnswer(aiQuestion, settings, recommendation)
                        aiQuestion = ""
                    }
                }, modifier = Modifier.fillMaxWidth(), enabled = aiQuestion.isNotBlank()) { Text("Ask guide") }
                Text(aiReply, color = ink)
            }

            SectionCard("7. ANDROID DISPLAY INTEGRATION", "LUMAVEYRA no longer uses an Accessibility Service. Device Mode uses Android's explicit Modify System Settings permission for the supported system font-scale control. Android and individual apps decide how fully that setting is honoured.") {
                Text(if (systemWriteAllowed) "DEVICE MODE  •  SYSTEM SETTINGS ACCESS GRANTED" else "DEVICE MODE  •  PERMISSION NOT YET GRANTED", color = if (systemWriteAllowed) irisGreen else irisAmber, fontWeight = FontWeight.Bold)
                Text("Supported action: apply your chosen text scale to Android's system font-size setting. Colour filters, per-app typography and forced changes inside third-party apps are not exposed to ordinary apps.")
                Button(onClick = {
                    context.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}")))
                }, modifier = Modifier.fillMaxWidth()) { Text(if (systemWriteAllowed) "Review system settings permission" else "Allow supported system settings") }
                OutlinedButton(onClick = { systemWriteAllowed = Settings.System.canWrite(context) }, modifier = Modifier.fillMaxWidth()) { Text("Check permission status") }
                Text(if (systemWriteAllowed) "Permission is available. Return to Personal Display Studio and tap Apply text size to Android." else "After granting permission in Android settings, return here and check permission status.", style = MaterialTheme.typography.bodySmall)
            }

            SectionCard("8. AI VISION & CLARITY", "The app is prepared to connect to a secure server-side AI service. Provider credentials stay on the server and are never embedded in the APK. Until a backend endpoint is configured, the offline guide remains available.") {
                Text(if (BuildConfig.VISION_AI_ENDPOINT.isBlank()) "AI CONNECTION  •  BACKEND NOT CONFIGURED" else "AI CONNECTION  •  ENDPOINT CONFIGURED", color = if (BuildConfig.VISION_AI_ENDPOINT.isBlank()) irisAmber else irisGreen, fontWeight = FontWeight.Bold)
                OutlinedTextField(aiQuestion, { aiQuestion = it }, label = { Text("Ask about your visual preferences") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Button(onClick = {
                    if (aiQuestion.isNotBlank() && !aiBusy) {
                        val prompt = aiQuestion
                        aiBusy = true
                        scope.launch {
                            aiReply = try {
                                AiVisionClient.ask(prompt, settings.encode())
                            } catch (e: Exception) {
                                "Live AI is not available: ${e.message ?: "connection error"}. Your settings remain saved locally; the offline guide is still available."
                            }
                            aiBusy = false
                            aiQuestion = ""
                        }
                    }
                }, modifier = Modifier.fillMaxWidth(), enabled = aiQuestion.isNotBlank() && !aiBusy && BuildConfig.VISION_AI_ENDPOINT.isNotBlank()) {
                    Text(if (aiBusy) "Connecting…" else "Ask AI Vision")
                }
                Text(if (BuildConfig.VISION_AI_ENDPOINT.isBlank()) "Secure AI backend deployment and endpoint configuration are still required. No live AI result is claimed in this build." else aiReply, color = ink)
                Text("Offline guidance remains available below. The AI service receives only the question and selected visual profile when you explicitly submit.", style = MaterialTheme.typography.bodySmall)
            }

            SectionCard("9. BETA TEST CHECKLIST", "Check the new Visual Intelligence release on your Android device.") {
                Text("• Complete the visual preference assessment and retake it.")
                Text("• Adjust the controls and confirm the reading preview responds.")
                Text("• Save a profile, change settings, then reapply the saved profile.")
                Text("• Grant Modify System Settings and test Android font scaling in other apps.")
                Text("• Confirm LUMAVEYRA no longer appears in Android Accessibility > Installed apps.")
                Text("• Test offline guidance; live AI requires the separately deployed secure backend.")
                Text("• Confirm no third-party app is represented as being universally restyled.")
            }

            Text("LUMAVEYRA  •  LUMANATE YOUR VISION", color = Color(0xFF00D9FF), fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
            Text("Your visual preferences and profiles are stored locally on this device.", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9FB2C8))
            Spacer(Modifier.height(18.dp))
        }
    }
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
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xE607101F)), elevation = CardDefaults.cardElevation(defaultElevation = 10.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), border = BorderStroke(1.dp, accent.copy(alpha = 0.68f))) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(accent.copy(alpha = 0.19f), Color(0xFF11172B), Color(0xFF091827), Color(0xFF101D30)))).padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Text("◈  $title", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent, letterSpacing = 0.8.sp)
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
 
private fun visionFont(index: Int): FontFamily = when (index) {
    1 -> FontFamily.Serif
    2 -> FontFamily.Monospace
    3 -> FontFamily.Cursive
    else -> FontFamily.SansSerif
}

private fun visionWeight(index: Int): FontWeight = when (index) {
    0 -> FontWeight.Normal
    2 -> FontWeight.Bold
    else -> FontWeight.Medium
}

private fun visionPalette(index: Int): Pair<Color, Color> = when (index) {
    1 -> Color(0xFF101722) to Color(0xFFF4F7FF)
    2 -> Color(0xFFFFF0D6) to Color(0xFF30271C)
    3 -> Color(0xFF000000) to Color(0xFFFFFF00)
    4 -> Color(0xFFEAF5FF) to Color(0xFF123B63)
    else -> Color(0xFFF7F9FD) to Color(0xFF172438)
}

@Composable
private fun VisionTextPreview(sample: String, style: VisionTextStyle, baseSize: Int, settings: VisionSettings) {
    val (background, foreground) = visionPalette(style.filter)
    Card(colors = CardDefaults.cardColors(containerColor = background), shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("LIVE WORD RENDERING PREVIEW", color = foreground, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, style = MaterialTheme.typography.labelSmall)
            Text(sample.ifBlank { "Your words appear here as you type." }, color = foreground, fontSize = baseSize.sp, fontFamily = visionFont(style.font), fontWeight = visionWeight(maxOf(style.weight, settings.definition, settings.sharpness).coerceIn(0, 2)), letterSpacing = (style.tracking * 0.35f).sp, lineHeight = (baseSize + 8 + style.leading * 4).sp)
            Text("Aa  Bb  Cc  Dd  Ee  Ff  Gg  1lI  0O", color = foreground, fontSize = (baseSize - 2).coerceAtLeast(12).sp, fontFamily = visionFont(style.font), fontWeight = visionWeight(maxOf(style.weight, settings.definition, settings.sharpness).coerceIn(0, 2)), letterSpacing = (style.tracking * 0.35f).sp)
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
        "whatsapp" in q || "facebook" in q || "hubspot" in q || "other app" in q -> "Android does not let an ordinary app freely redesign every other app. LUMAVEYRA changes its own reading experience and can request supported system font scaling with your permission."
        else -> "I can currently offer offline guidance about text size, contrast, glare, warmth, spacing and Android accessibility. Try asking about one of those areas. For personal settings, start with the assessment and adjust the live preview."
    }
}
