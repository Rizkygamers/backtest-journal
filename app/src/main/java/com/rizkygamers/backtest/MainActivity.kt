package com.rizkygamers.backtest

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WinGreen = Color(0xFF1FA855)
private val fmtDay = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID"))
private val fmtTime = SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("id-ID"))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val ctx = LocalContext.current
            val dark = isSystemInDarkTheme()
            val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
            } else {
                if (dark) darkColorScheme() else lightColorScheme()
            }
            MaterialTheme(colorScheme = scheme) {
                App()
            }
        }
    }
}

@Composable
private fun App() {
    val ctx = LocalContext.current
    val sessions = remember { mutableStateListOf<Session>().apply { addAll(Store.load(ctx)) } }
    var openId by remember { mutableStateOf<String?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<String?>(null) }

    fun persist() = Store.save(ctx, sessions)
    val open = openId?.let { id -> sessions.firstOrNull { it.id == id } }

    if (open == null) {
        HomeScreen(
            sessions = sessions,
            onOpen = { openId = it },
            onNew = { editId = null; showDialog = true }
        )
    } else {
        BackHandler { openId = null }
        DetailScreen(
            session = open,
            onBack = { openId = null },
            onEdit = { editId = open.id; showDialog = true },
            onAddTrade = { win, note ->
                open.trades.add(Trade(uid(), win, note, System.currentTimeMillis()))
                persist()
            },
            onDeleteTrade = { tid ->
                open.trades.removeAll { it.id == tid }
                persist()
            }
        )
    }

    if (showDialog) {
        SessionDialog(
            initial = editId?.let { id -> sessions.firstOrNull { it.id == id } },
            onDismiss = { showDialog = false },
            onSave = { name, wr, nt, note ->
                if (editId != null) {
                    sessions.firstOrNull { it.id == editId }?.apply {
                        this.name = name; targetWR = wr; targetNT = nt; this.note = note
                    }
                } else {
                    sessions.add(
                        0,
                        Session(uid(), name, System.currentTimeMillis(), wr, nt, note, mutableStateListOf())
                    )
                }
                persist()
                showDialog = false
            }
        )
    }
}

/* ---------------- HOME ---------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(sessions: List<Session>, onOpen: (String) -> Unit, onNew: () -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Backtest Journal") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onNew) {
                Text("+", fontSize = 28.sp)
            }
        }
    ) { pad ->
        if (sessions.isEmpty()) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📊", fontSize = 44.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Belum ada sesi backtest.\nTekan + untuk mulai.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                Modifier.padding(pad).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(sessions, key = { it.id }) { s ->
                    SessionCard(s) { onOpen(s.id) }
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionCard(s: Session, onClick: () -> Unit) {
    val st = computeStats(s.trades.map { it.win })
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        s.name, fontWeight = FontWeight.Bold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        fmtDay.format(Date(s.createdAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AssistChip(
                    onClick = onClick,
                    label = { Text("${st.total}/${if (s.targetNT > 0) s.targetNT else "∞"}") }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("WIN", st.wins.toString(), WinGreen, Modifier.weight(1f))
                StatBox("LOSE", st.losses.toString(), MaterialTheme.colorScheme.error, Modifier.weight(1f))
                StatBox(
                    "WINRATE", "${st.winRate}%",
                    if (st.winRate >= s.targetWR) WinGreen else MaterialTheme.colorScheme.onSurface,
                    Modifier.weight(1f)
                )
            }
            ProgressBar(st.total, s.targetNT)
            Text(
                "Target WR ${s.targetWR}%  ·  Trade ${st.total}/${if (s.targetNT > 0) s.targetNT else "∞"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/* ---------------- DETAIL ---------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailScreen(
    session: Session,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onAddTrade: (Boolean, String) -> Unit,
    onDeleteTrade: (String) -> Unit
) {
    val st = computeStats(session.trades.map { it.win })
    var note by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(session.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("‹", fontSize = 26.sp) }
                },
                actions = { TextButton(onClick = onEdit) { Text("Target") } }
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatBox("WIN", st.wins.toString(), WinGreen, Modifier.weight(1f))
                            StatBox("LOSE", st.losses.toString(), MaterialTheme.colorScheme.error, Modifier.weight(1f))
                            StatBox(
                                "WINRATE", "${st.winRate}%",
                                if (st.winRate >= session.targetWR) WinGreen else MaterialTheme.colorScheme.onSurface,
                                Modifier.weight(1f)
                            )
                        }
                        ProgressBar(st.total, session.targetNT)
                        Text(
                            "Target WR ${session.targetWR}%  ·  Trade ${st.total}/${if (session.targetNT > 0) session.targetNT else "∞"}" +
                                if (st.total > 0) "  ·  Streak ${st.streak} ${if (st.lastWin == true) "W" else "L"}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (session.note.isNotBlank()) {
                            HorizontalDivider()
                            Text(
                                "Catatan sesi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(session.note, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Catatan trade (opsional)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onAddTrade(true, note.trim()); note = "" },
                                modifier = Modifier.weight(1f).height(54.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WinGreen)
                            ) { Text("WIN", fontWeight = FontWeight.Bold) }
                            Button(
                                onClick = { onAddTrade(false, note.trim()); note = "" },
                                modifier = Modifier.weight(1f).height(54.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) { Text("LOSE", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }

            item {
                Text(
                    "Riwayat trade (${st.total})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (session.trades.isEmpty()) {
                item {
                    Text(
                        "Belum ada trade. Tekan WIN / LOSE di atas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(session.trades.reversed(), key = { it.id }) { t ->
                TradeRow(t) { onDeleteTrade(t.id) }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun TradeRow(t: Trade, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (t.win) "WIN" else "LOSE",
                    fontWeight = FontWeight.Bold,
                    color = if (t.win) WinGreen else MaterialTheme.colorScheme.error
                )
                if (t.note.isNotBlank()) Text(t.note, style = MaterialTheme.typography.bodyMedium)
                Text(
                    fmtTime.format(Date(t.ts)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onDelete) {
                Text("Hapus", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/* ---------------- SHARED ---------------- */

@Composable
private fun StatBox(label: String, value: String, color: Color, mod: Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = mod
    ) {
        Column(
            Modifier.padding(vertical = 12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProgressBar(done: Int, target: Int) {
    val prog = if (target > 0) (done.toFloat() / target).coerceIn(0f, 1f) else 0f
    LinearProgressIndicator(
        progress = { prog },
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
    )
}

/* ---------------- DIALOG ---------------- */

@Composable
private fun SessionDialog(
    initial: Session?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var wr by remember { mutableStateOf((initial?.targetWR ?: 60).toString()) }
    var nt by remember { mutableStateOf((initial?.targetNT ?: 20).toString()) }
    var note by remember { mutableStateOf(initial?.note ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Sesi Baru" else "Edit Target") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Nama sesi / pair / strategi") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wr, onValueChange = { wr = it.filter(Char::isDigit).take(3) },
                        label = { Text("Target WR %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nt, onValueChange = { nt = it.filter(Char::isDigit).take(4) },
                        label = { Text("Target trade") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text("Catatan sesi (opsional)") },
                    minLines = 2, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    onSave(
                        name.trim(),
                        wr.toIntOrNull()?.coerceIn(0, 100) ?: 0,
                        nt.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        note.trim()
                    )
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}