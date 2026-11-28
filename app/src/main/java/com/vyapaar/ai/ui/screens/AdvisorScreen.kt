package com.vyapaar.ai.ui.screens

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.vyapaar.ai.LocalContainer
import com.vyapaar.ai.R0
import com.vyapaar.ai.data.AppContainer
import com.vyapaar.ai.data.model.ChatRequest
import com.vyapaar.ai.data.model.TraceItem
import com.vyapaar.ai.goTab
import com.vyapaar.ai.ui.components.*
import com.vyapaar.ai.ui.theme.V
import com.vyapaar.ai.voice.ElevenLabsVoice
import kotlinx.coroutines.launch

data class ChatMsg(val fromUser: Boolean, val text: String, val agent: String? = null, val trace: List<TraceItem> = emptyList())

class AdvisorViewModel(private val c: AppContainer, app: Application) : ViewModel() {
    val voice = ElevenLabsVoice(app)
    var input by mutableStateOf("")
    var messages by mutableStateOf(listOf(ChatMsg(false, "Namaste! I'm your Vyapaar AI Advisor. Ask about sales, prices, suppliers, dues, ledger or approvals — or tap the mic to talk.", "advisor")))
    var thinking by mutableStateOf(false)
    var voiceError by mutableStateOf<String?>(null)

    fun send(text: String = input) {
        val t = text.trim(); if (t.isBlank() || thinking) return
        input = ""; messages = messages + ChatMsg(true, t); thinking = true
        viewModelScope.launch {
            c.repo.call { chat(ChatRequest(t, c.session.user.value?.name)) }
                .onSuccess { messages = messages + ChatMsg(false, it.text, it.agent, it.trace) }
                .onFailure { messages = messages + ChatMsg(false, "⚠ ${it.message}", "error") }
            thinking = false
        }
    }

    fun startVoice() = viewModelScope.launch {
        voiceError = null
        val s = c.repo.call { advisorSession() }.getOrElse { voiceError = it.message; return@launch }
        val ctx = c.repo.call { advisorContext() }.getOrNull()?.text
        voice.start(s.wsUrl, ctx)
    }

    override fun onCleared() { voice.stop() }
}

private val suggestions = listOf("How are sales this week?", "Simulate a 10% price increase", "Competitor price for Tata Tea", "Which customers owe the most?", "Low stock suppliers", "Ledger status", "Pending approvals")

@Composable
fun AdvisorScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val app = LocalContext.current.applicationContext as Application
    val ctx = LocalContext.current
    val vm: AdvisorViewModel = viewModel { AdvisorViewModel(c, app) }
    val vStatus by vm.voice.status.collectAsState()
    val vLines by vm.voice.lines.collectAsState()
    val vErr by vm.voice.error.collectAsState()
    var voiceMode by remember { mutableStateOf(false) }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.startVoice() else vm.voiceError = "Microphone permission is needed for voice."
    }
    fun toggleVoice() {
        if (vStatus == ElevenLabsVoice.Status.IDLE || vStatus == ElevenLabsVoice.Status.ERROR) {
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) vm.startVoice()
            else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else vm.voice.stop()
    }
    DisposableEffect(Unit) { onDispose { } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(V.Forest).statusBarsPadding().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(V.Lime), contentAlignment = Alignment.Center) { Icon(Icons.Filled.GraphicEq, null, tint = V.Forest) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("AI Advisor", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
                Text("Boss Agent · ElevenLabs voice", style = MaterialTheme.typography.labelMedium.copy(color = V.Lime))
            }
            Row(Modifier.clip(RoundedCornerShape(50)).background(V.ForestSoft).padding(4.dp)) {
                listOf(false to "Chat", true to "Voice").forEach { (m, l) ->
                    Text(l, style = MaterialTheme.typography.labelMedium.copy(color = if (voiceMode == m) V.Forest else Color.White),
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (voiceMode == m) V.Lime else Color.Transparent)
                            .clickableNoRipple { voiceMode = m }.padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
        }
        Sheet {
            if (!voiceMode) ChatPane(vm, nav) else VoicePane(vStatus, vLines, vErr ?: vm.voiceError, ::toggleVoice, vm.voice)
        }
    }
}

@Composable
private fun ChatPane(vm: AdvisorViewModel, nav: NavHostController) {
    val list = rememberLazyListState()
    LaunchedEffect(vm.messages.size) { list.animateScrollToItem(maxOf(0, vm.messages.size - 1)) }
    Column(Modifier.fillMaxSize().padding(bottom = 96.dp).imePadding()) {
        LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(vm.messages) { m -> Bubble(m) { key -> nav.navigate(agentRoute(key)) } }
            if (vm.thinking) item { Text("Advisor is delegating…", style = MaterialTheme.typography.bodySmall) }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            suggestions.forEach { s -> OutlinePill(s) { vm.send(s) } }
        }
        Row(Modifier.padding(16.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(vm.input, { vm.input = it }, placeholder = { Text("Ask your business anything…") }, shape = RoundedCornerShape(50), singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White, focusedBorderColor = V.Primary, unfocusedBorderColor = V.Line),
                modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            FilledIconButton(onClick = { vm.send() }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = V.Forest), modifier = Modifier.size(52.dp)) {
                Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = V.Lime)
            }
        }
    }
}

private val agentNames = mapOf("price" to "Price Advisor", "growth" to "Growth Simulator", "supplier" to "Supplier Intelligence",
    "collection" to "Collection Agent", "ledger" to "Ledger Agent", "approvals" to "Approvals", "advisor" to "AI Advisor")

@Composable
private fun Bubble(m: ChatMsg, onOpen: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.fromUser) Arrangement.End else Arrangement.Start) {
        Column(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(20.dp)).background(if (m.fromUser) V.Forest else Color.White).padding(12.dp)) {
            if (!m.fromUser && m.agent != null && m.agent != "error") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Tag(agentNames[m.agent] ?: m.agent)
                    if (m.agent !in setOf("advisor")) {
                        Spacer(Modifier.width(6.dp))
                        Text("Open", style = MaterialTheme.typography.labelSmall.copy(color = V.Primary), modifier = Modifier.clickableNoRipple { onOpen(if (m.agent == "approvals") "approvals" else m.agent) })
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            Text(m.text, style = MaterialTheme.typography.bodyMedium.copy(color = if (m.fromUser) Color.White else V.Ink))
            if (m.trace.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                m.trace.forEach { t -> Text("↳ ${t.agent}: ${t.detail}", style = MaterialTheme.typography.labelSmall.copy(color = V.Muted)) }
            }
        }
    }
}

@Composable
private fun VoicePane(status: ElevenLabsVoice.Status, lines: List<ElevenLabsVoice.Line>, err: String?, onToggle: () -> Unit, voice: ElevenLabsVoice) {
    var muted by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp).padding(bottom = 96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(16.dp))
        val active = status == ElevenLabsVoice.Status.LISTENING || status == ElevenLabsVoice.Status.SPEAKING
        Box(Modifier.size(150.dp).clip(CircleShape).background(if (active) V.LimeSoft else V.Line), contentAlignment = Alignment.Center) {
            Box(Modifier.size(112.dp).clip(CircleShape).background(if (status == ElevenLabsVoice.Status.SPEAKING) V.Lime else V.Forest).clickableNoRipple(onToggle), contentAlignment = Alignment.Center) {
                Icon(if (active) Icons.Filled.Stop else Icons.Filled.Mic, null, tint = if (status == ElevenLabsVoice.Status.SPEAKING) V.Forest else V.Lime, modifier = Modifier.size(48.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(when (status) {
            ElevenLabsVoice.Status.IDLE -> "Tap to talk to your AI Advisor"
            ElevenLabsVoice.Status.CONNECTING -> "Connecting to ElevenLabs…"
            ElevenLabsVoice.Status.LISTENING -> if (muted) "Muted" else "Listening…"
            ElevenLabsVoice.Status.SPEAKING -> "Advisor is speaking"
            ElevenLabsVoice.Status.ERROR -> "Voice error"
        }, style = MaterialTheme.typography.titleMedium)
        Text("Live business briefing from your data is shared with the agent at start.", style = MaterialTheme.typography.bodySmall)
        if (active) {
            Spacer(Modifier.height(8.dp))
            OutlinePill(if (muted) "Unmute mic" else "Mute mic", selected = muted) { muted = !muted; voice.muted = muted }
        }
        err?.let { Spacer(Modifier.height(8.dp)); Text(it, style = MaterialTheme.typography.bodyMedium.copy(color = V.NegText)) }
        Spacer(Modifier.height(12.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(lines) { l -> Bubble(ChatMsg(l.fromUser, l.text, if (l.fromUser) null else "advisor")) {} }
        }
    }
}

@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier {
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    return this.then(Modifier.clickable(interactionSource = src, indication = null, onClick = onClick))
}

// ===================== Profile =====================
@Composable
fun ProfileScreen(nav: NavHostController, onLogout: () -> Unit) {
    val c = LocalContainer.current
    val user by c.session.user.collectAsState()
    val vm = rememberLoader("health") { call { health() } }
    val st by vm.state.collectAsState()
    var server by remember { mutableStateOf(c.session.baseUrl) }
    var phone by remember { mutableStateOf(c.session.testPhone) }
    Column(Modifier.fillMaxSize()) {
        AppHeader(initials(user?.name), onSearch = { nav.goTab(R0.ADVISOR) }, onBell = { nav.navigate(R0.APPROVALS) }, onAvatar = {}, bellDot = false)
        Sheet {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp).padding(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Profile", style = MaterialTheme.typography.headlineMedium)
                VCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(52.dp).clip(CircleShape).background(V.Lime), contentAlignment = Alignment.Center) { Text(initials(user?.name), style = MaterialTheme.typography.titleLarge) }
                        Spacer(Modifier.width(12.dp))
                        Column { Text(user?.name ?: "", style = MaterialTheme.typography.titleMedium); Text(user?.email ?: "", style = MaterialTheme.typography.bodySmall); Text(user?.businessName ?: "", style = MaterialTheme.typography.bodySmall) }
                    }
                }
                VCard {
                    Text("Connection", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(server, { server = it }, label = { Text("Backend URL") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Default number for test calls") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                    Spacer(Modifier.height(8.dp))
                    PillButton("Save & test", Icons.Filled.Sync) { c.session.baseUrl = server; c.session.testPhone = phone.replace(" ", ""); server = c.session.baseUrl; vm.load() }
                }
                VCard {
                    Text("Data & integrations", style = MaterialTheme.typography.titleMedium)
                    when (val s = st) {
                        UiState.Loading -> LoadingBox()
                        is UiState.Error -> Text(s.message, style = MaterialTheme.typography.bodyMedium.copy(color = V.NegText))
                        is UiState.Success -> {
                            KeyValue("Data source", s.data.source)
                            Text(s.data.sourceDetail, style = MaterialTheme.typography.bodySmall)
                            s.data.integrations?.forEach { (k, v) -> KeyValue(k.replace('_', ' '), v.toString()) }
                        }
                    }
                }
                VCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Filled.Speaker, V.Teal, V.TealBg, 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Merchant AI Box", style = MaterialTheme.typography.titleMedium)
                            Text("Separate Raspberry Pi 4 voice device that talks to the same Vyapaar AI backend and agents.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                OutlinedButton(onClick = onLogout, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.Filled.Logout, null, tint = V.NegText); Spacer(Modifier.width(8.dp)); Text("Log out", color = V.NegText)
                }
            }
        }
    }
}
