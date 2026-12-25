package com.ishaai.app.ui

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val Cyan = Color(0xFF7DEBFF)
private val Violet = Color(0xFF9B8CFF)
private val Pink = Color(0xFFFF86E0)
private val Amber = Color(0xFFFFC98A)
private val Glass = Color(0x33FFFFFF)
private val Neon = listOf(Pink, Violet, Cyan)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Violet)) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF13172F)) { Screen() }
            }
        }
    }
}

@Composable
private fun Screen(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var key by remember { mutableStateOf("") }
    var typed by remember { mutableStateOf("") }
    var chat by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var commands by remember { mutableStateOf(false) }
    val listening = state.status.startsWith("Listening")
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) { chat = false; vm.listen() }
    }
    val phase by rememberInfiniteTransition(label = "glow").animateFloat(
        0f, 1f, infiniteRepeatable(tween(8000, easing = LinearEasing)), label = "phase"
    )

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF15293F), Color(0xFF13172F), Color(0xFF25143A))))
            .systemBarsPadding().imePadding()
    ) {
        Row(
            Modifier.padding(12.dp).fillMaxWidth().background(Glass, RoundedCornerShape(24.dp))
                .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("99 AI", Modifier.weight(1f), fontSize = 22.sp, color = Color.White)
            TextButton(onClick = { vm.stop() }) { Text("Stop", color = Pink) }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More options", tint = Color.White) }
                DropdownMenu(menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Share chat") }, enabled = state.log.isNotEmpty(), onClick = {
                        menu = false
                        context.startActivity(Intent.createChooser(
                            Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, state.log.joinToString("\n")),
                            "Share 99 AI chat"
                        ))
                    })
                    DropdownMenuItem(text = { Text("Clear memory") }, onClick = { menu = false; vm.clearMemory() })
                    DropdownMenuItem(text = { Text("Change API key") }, onClick = { menu = false; vm.saveKey("") })
                    DropdownMenuItem(text = { Text("Screen control settings") }, onClick = {
                        menu = false
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    })
                }
            }
        }

        if (!state.hasKey) {
            Column(Modifier.weight(1f).padding(24.dp), verticalArrangement = Arrangement.Center) {
                OutlinedTextField(
                    key, { key = it }, Modifier.fillMaxWidth(), label = { Text("Gemini API key") },
                    visualTransformation = PasswordVisualTransformation(), singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = { vm.saveKey(key); key = "" }, enabled = key.isNotBlank()) { Text("Save API key") }
            }
        } else if (chat) {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                reverseLayout = true, verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.log.asReversed()) { line ->
                    Text(line, Modifier.fillMaxWidth().background(Glass, RoundedCornerShape(16.dp)).padding(12.dp), color = Color.White)
                }
            }
            Text(state.status, Modifier.padding(horizontal = 16.dp), color = Cyan)
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(typed, { typed = it }, Modifier.weight(1f), placeholder = { Text("Message likhiye") }, maxLines = 3)
                TextButton(onClick = { vm.handle(typed); typed = "" }, enabled = typed.isNotBlank()) { Text("Send") }
            }
        } else {
            Orb(phase, Modifier.weight(1f).fillMaxWidth())
            Wave(phase, listening, Modifier.fillMaxWidth().height(100.dp))
            Text(
                if (listening) "Listening… • Speak now" else if (state.status == "Ready") "Tap the mic to speak" else state.status,
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                style = TextStyle(brush = Brush.horizontalGradient(Neon), fontSize = 20.sp, textAlign = TextAlign.Center)
            )
            Text(
                state.log.lastOrNull().orEmpty(),
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(44.dp),
                color = Color.LightGray, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            Modifier.fillMaxWidth()
                .background(Glass, RoundedCornerShape(topStart = 48.dp, topEnd = 48.dp))
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically
        ) {
            Orbit("Chat", 60, { chat = !chat }) {
                Canvas(Modifier.size(28.dp)) {
                    drawRoundRect(Cyan, size = Size(size.width, size.height * .75f), cornerRadius = CornerRadius(8f))
                    drawLine(Cyan, Offset(size.width * .25f, size.height * .7f), Offset(size.width * .2f, size.height), 8f)
                }
            }
            Orbit("Speak", 96, { if (state.hasKey) mic.launch(Manifest.permission.RECORD_AUDIO) }) {
                Canvas(Modifier.size(44.dp)) {
                    val w = size.width
                    val line = Stroke(w * .08f, cap = StrokeCap.Round)
                    drawRoundRect(Color.White, Offset(w * .34f, 0f), Size(w * .32f, w * .62f), CornerRadius(w * .16f))
                    drawArc(Color.White, 0f, 180f, false, Offset(w * .2f, w * .18f), Size(w * .6f, w * .6f), style = line)
                    drawLine(Color.White, Offset(w / 2, w * .78f), Offset(w / 2, w * .96f), w * .08f, StrokeCap.Round)
                }
            }
            Box {
                Orbit("Quick commands", 60, { commands = true }) { Icon(Icons.Default.Star, null, tint = Amber) }
                DropdownMenu(commands, onDismissRequest = { commands = false }) {
                    listOf("Battery status batao", "YouTube kholo", "Wi-Fi settings kholo", "Torch on karo", "Bluetooth settings kholo")
                        .forEach { command ->
                            DropdownMenuItem(text = { Text(command) }, enabled = state.hasKey, onClick = {
                                commands = false
                                vm.handle(command)
                            })
                        }
                }
            }
        }
    }
}

@Composable
private fun Orbit(label: String, size: Int, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(size.dp).clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0x669B8CFF), Color(0x2213172F))))
            .border(2.dp, Brush.linearGradient(Neon), CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun Orb(phase: Float, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension * .4f
        drawCircle(Brush.radialGradient(listOf(Violet.copy(alpha = .35f), Color.Transparent), center, r * 1.3f), r * 1.3f)
        drawCircle(Glass, r * 1.15f, style = Stroke(2f))
        listOf(Cyan, Pink, Violet, Amber, Cyan, Pink).forEachIndexed { i, color ->
            val direction = if (i % 2 == 0) 1 else -1
            rotate(i * 30f + direction * phase * 360f) {
                val h = r * (1.1f + (i % 3) * .25f)
                val topLeft = Offset(center.x - r, center.y - h / 2)
                drawOval(color.copy(alpha = .2f), topLeft, Size(r * 2, h), style = Stroke(18f))
                drawOval(color, topLeft, Size(r * 2, h), style = Stroke(3f))
            }
        }
    }
}

@Composable
private fun Wave(phase: Float, active: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val strength = if (active) 1f else .25f
        val bars = 60
        for (i in 0..bars) {
            val t = i / bars.toFloat()
            val envelope = sin(t * PI.toFloat())
            val h = 3f + size.height * .45f * strength * envelope * abs(sin(t * 23f + phase * 16f * PI.toFloat()))
            val color = Neon[(i * Neon.size / (bars + 1))]
            val x = t * size.width
            drawLine(color, Offset(x, center.y - h), Offset(x, center.y + h), 5f, StrokeCap.Round)
        }
    }
}
