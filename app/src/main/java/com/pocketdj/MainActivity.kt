package com.pocketdj

import android.content.Context
import android.database.Cursor
import android.hardware.usb.UsbManager
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

private val Background = Color(0xFF090D14)
private val Panel = Color(0xFF121A27)
private val PanelRaised = Color(0xFF1A2636)
private val Blue = Color(0xFF168BFF)
private val Orange = Color(0xFFFF8A24)
private val Muted = Color(0xFF91A0B4)
private val White = Color(0xFFF4F7FB)

private data class LibraryTrack(val uri: Uri, val name: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                PocketDjScreen()
            }
        }
    }
}

@Composable
private fun PocketDjScreen() {
    val context = LocalContext.current
    val deckA = remember(context) { ExoPlayer.Builder(context).build() }
    val deckB = remember(context) { ExoPlayer.Builder(context).build() }

    var deckATrack by remember { mutableStateOf("Carga una canción") }
    var deckBTrack by remember { mutableStateOf("Carga una canción") }
    var deckAPlaying by remember { mutableStateOf(false) }
    var deckBPlaying by remember { mutableStateOf(false) }
    var deckAPosition by remember { mutableLongStateOf(0L) }
    var deckBPosition by remember { mutableLongStateOf(0L) }
    var deckADuration by remember { mutableLongStateOf(0L) }
    var deckBDuration by remember { mutableLongStateOf(0L) }
    var crossfader by remember { mutableFloatStateOf(0.5f) }
    var midiDevices by remember { mutableStateOf(emptyList<String>()) }
    var usbDevices by remember { mutableStateOf(emptyList<String>()) }
    var herculesDevices by remember { mutableStateOf(emptyList<String>()) }
    var lastMidiEvent by remember { mutableStateOf("") }
    var learningAction by remember { mutableStateOf<String?>(null) }
    var midiMappings by remember { mutableStateOf(loadMidiMappings(context)) }
    var libraryTracks by remember { mutableStateOf(loadLibraryTracks(context)) }
    var showLibrary by remember { mutableStateOf(false) }
    var librarySearch by remember { mutableStateOf("") }

    DisposableEffect(deckA, deckB) {
        onDispose {
            deckA.release()
            deckB.release()
        }
    }

    LaunchedEffect(crossfader) {
        deckA.volume = 1f - crossfader
        deckB.volume = crossfader
    }

    LaunchedEffect(deckA, deckB) {
        while (true) {
            deckAPlaying = deckA.isPlaying
            deckBPlaying = deckB.isPlaying
            deckAPosition = deckA.currentPosition.coerceAtLeast(0L)
            deckBPosition = deckB.currentPosition.coerceAtLeast(0L)
            deckADuration = deckA.duration.takeIf { it > 0L } ?: 0L
            deckBDuration = deckB.duration.takeIf { it > 0L } ?: 0L
            delay(200)
        }
    }

    fun loadTrack(player: ExoPlayer, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Some document providers do not offer persistable permissions.
        }
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.pause()
        player.seekTo(0L)
    }

    val addLibraryTracks = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Keep the track for this session even if its provider cannot persist access.
            }
        }
        val merged = (libraryTracks + uris.map { LibraryTrack(it, getDisplayName(context, it)) })
            .distinctBy { it.uri.toString() }
        libraryTracks = merged
        saveLibraryTracks(context, merged)
        showLibrary = true
    }

    val pickDeckA = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            loadTrack(deckA, it)
            deckATrack = getDisplayName(context, it)
        }
    }
    val pickDeckB = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            loadTrack(deckB, it)
            deckBTrack = getDisplayName(context, it)
        }
    }

    fun refreshDevices() {
        val midiManager = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
        midiDevices = midiManager?.devices?.map { info ->
            info.properties.getString(MidiDeviceInfo.PROPERTY_NAME) ?: "Dispositivo MIDI"
        } ?: emptyList()
        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        usbDevices = usbManager?.deviceList?.values?.map { device ->
            val label = "${device.manufacturerName ?: "USB"} ${device.productName ?: "device"}"
            if (HerculesDeviceProfiles.isHerculesUsb(device.vendorId)) "Hercules · $label" else label
        } ?: emptyList()
        herculesDevices = (midiDevices + usbDevices).distinct().filter {
            HerculesDeviceProfiles.identify(it) != null
        }
    }

    val midiHandler: (MidiInputEvent) -> Unit = { event ->
        val pending = learningAction
        if (pending != null && event.isLearnable &&
            (pending == "CROSSFADER" && event.kind == "CC" ||
             pending != "CROSSFADER" && event.kind == "NoteOn")
        ) {
            val updated = midiMappings.filterValues { it != pending } + (event.signature to pending)
            midiMappings = updated
            saveMidiMappings(context, updated)
            learningAction = null
            lastMidiEvent = "Asignado: ${actionLabel(pending)} ← ${event.label}"
        } else {
            when (midiMappings[event.signature]) {
                "PLAY_A" -> if (event.isButtonPress) {
                    if (deckA.isPlaying) deckA.pause() else if (deckA.mediaItemCount > 0) deckA.play()
                }
                "CUE_A" -> if (event.isButtonPress && deckA.mediaItemCount > 0) {
                    deckA.pause(); deckA.seekTo(0L)
                }
                "PLAY_B" -> if (event.isButtonPress) {
                    if (deckB.isPlaying) deckB.pause() else if (deckB.mediaItemCount > 0) deckB.play()
                }
                "CUE_B" -> if (event.isButtonPress && deckB.mediaItemCount > 0) {
                    deckB.pause(); deckB.seekTo(0L)
                }
                "CROSSFADER" -> if (event.kind == "CC") {
                    crossfader = event.data2 / 127f
                }
            }
        }
    }
    val currentMidiHandler by rememberUpdatedState(midiHandler)

    DisposableEffect(context) {
        val monitor = MidiInputMonitor(
            context,
            onEvent = { event -> lastMidiEvent = event },
            onMidiMessage = { event -> currentMidiHandler(event) },
            onDevicesChanged = { refreshDevices() }
        )
        monitor.start()
        onDispose { monitor.stop() }
    }

    LaunchedEffect(Unit) { refreshDevices() }

    Surface(modifier = Modifier.fillMaxSize(), color = Background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("POCKET", color = White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Text("DJ", color = Blue, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.width(14.dp))
                Text("DUAL DECK AUDIO · BETA", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Button(onClick = { showLibrary = true }, colors = ButtonDefaults.buttonColors(containerColor = PanelRaised)) { Text("BIBLIOTECA", color = White, fontSize = 10.sp) }
                Spacer(Modifier.weight(1f))
                Text("HERCULES: ${herculesDevices.size} · MIDI: ${midiDevices.size}", color = Muted, fontSize = 11.sp)
                Button(
                    onClick = { refreshDevices() },
                    colors = ButtonDefaults.buttonColors(containerColor = PanelRaised)
                ) {
                    androidx.compose.material3.Icon(Icons.Default.Refresh, contentDescription = "Actualizar dispositivos")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (learningAction != null) "PULSA EN HERCULES: ${actionLabel(learningAction!!)}" else "MIDI LEARN",
                    color = if (learningAction != null) Orange else Muted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                listOf("PLAY_A", "CUE_A", "PLAY_B", "CUE_B", "CROSSFADER").forEach { action ->
                    val assigned = midiMappings.values.count { it == action }
                    Button(
                        onClick = { learningAction = action },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (learningAction == action) Orange else PanelRaised
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "${actionLabel(action)} ${if (assigned > 0) "✓" else "+"}",
                            color = White,
                            fontSize = 8.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeckPanel(
                    title = "DECK A",
                    accent = Blue,
                    track = deckATrack,
                    playing = deckAPlaying,
                    position = deckAPosition,
                    duration = deckADuration,
                    onPlay = { if (deckA.isPlaying) deckA.pause() else if (deckA.mediaItemCount > 0) deckA.play() },
                    onCue = { deckA.pause(); deckA.seekTo(0L) },
                    onSeek = { deckA.seekTo(it) },
                    onLoad = { pickDeckA.launch(arrayOf("audio/*")) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )

                MixerPanel(
                    crossfader = crossfader,
                    onCrossfaderChange = { crossfader = it },
                    modifier = Modifier.width(190.dp).fillMaxHeight()
                )

                DeckPanel(
                    title = "DECK B",
                    accent = Orange,
                    track = deckBTrack,
                    playing = deckBPlaying,
                    position = deckBPosition,
                    duration = deckBDuration,
                    onPlay = { if (deckB.isPlaying) deckB.pause() else if (deckB.mediaItemCount > 0) deckB.play() },
                    onCue = { deckB.pause(); deckB.seekTo(0L) },
                    onSeek = { deckB.seekTo(it) },
                    onLoad = { pickDeckB.launch(arrayOf("audio/*")) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "MIDI LEARN: asigna PLAY/CUE de ambos decks y crossfader · jog/pitch aún pendientes",
                    color = Muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.weight(1f))
                val deviceSummary = herculesDevices.joinToString { name ->
                    HerculesDeviceProfiles.identify(name)?.displayName ?: name
                }.ifBlank { "Conecta una Hercules compatible por USB OTG" }
                Text(lastMidiEvent.ifBlank { deviceSummary }, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    if (showLibrary) {
        AlertDialog(
            onDismissRequest = { showLibrary = false },
            containerColor = Panel,
            title = { Text("BIBLIOTECA MUSICAL · " + libraryTracks.size, color = White, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Busca y carga tus archivos directamente en cualquiera de los decks.", color = Muted, fontSize = 11.sp)
                    OutlinedTextField(value = librarySearch, onValueChange = { librarySearch = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Buscar canción", color = Muted) })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { addLibraryTracks.launch(arrayOf("audio/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = Blue)
                        ) { Text("AÑADIR CANCIONES", color = Color.Black, fontWeight = FontWeight.Bold) }
                    }
                    if (libraryTracks.isEmpty()) {
                        Text("La biblioteca está vacía. Añade archivos de audio desde tu teléfono.", color = Muted)
                    } else {
                        val visibleTracks = libraryTracks.filter { it.name.contains(librarySearch.trim(), ignoreCase = true) }.sortedBy { it.name.lowercase() }
                        if (visibleTracks.isEmpty()) Text("No hay canciones que coincidan con la búsqueda.", color = Muted, fontSize = 12.sp)
                        LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(visibleTracks, key = { it.uri.toString() }) { track ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().background(PanelRaised, RoundedCornerShape(8.dp)).padding(7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(track.name, color = White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    TextButton(onClick = {
                                        loadTrack(deckA, track.uri)
                                        deckATrack = track.name
                                        showLibrary = false
                                    }) { Text("A", color = Blue, fontWeight = FontWeight.Black) }
                                    TextButton(onClick = {
                                        loadTrack(deckB, track.uri)
                                        deckBTrack = track.name
                                        showLibrary = false
                                    }) { Text("B", color = Orange, fontWeight = FontWeight.Black) }
                                    TextButton(onClick = {
                                        libraryTracks = libraryTracks.filterNot { it.uri == track.uri }
                                        saveLibraryTracks(context, libraryTracks)
                                    }) { Text("×", color = Muted) }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLibrary = false; librarySearch = "" }) { Text("CERRAR", color = White) }
            }
        )
    }
}

private fun saveLibraryTracks(context: Context, tracks: List<LibraryTrack>) {
    context.getSharedPreferences("pocketdj_library", Context.MODE_PRIVATE).edit()
        .putStringSet("uris", tracks.map { it.uri.toString() }.toSet())
        .apply()
}

private fun loadLibraryTracks(context: Context): List<LibraryTrack> {
    val uris = context.getSharedPreferences("pocketdj_library", Context.MODE_PRIVATE)
        .getStringSet("uris", emptySet()).orEmpty()
    return uris.mapNotNull { raw ->
        runCatching {
            val uri = Uri.parse(raw)
            LibraryTrack(uri, getDisplayName(context, uri))
        }.getOrNull()
    }.sortedBy { it.name.lowercase() }
}

private fun saveMidiMappings(context: Context, mappings: Map<String, String>) {
    context.getSharedPreferences("pocketdj_midi", Context.MODE_PRIVATE).edit().apply {
        clear()
        mappings.forEach { (signature, action) -> putString(signature, action) }
        apply()
    }
}

private fun loadMidiMappings(context: Context): Map<String, String> {
    return context.getSharedPreferences("pocketdj_midi", Context.MODE_PRIVATE)
        .all.mapNotNull { (key, value) ->
            (value as? String)?.let { key to it }
        }.toMap()
}

private fun actionLabel(action: String): String = when (action) {
    "PLAY_A" -> "A PLAY"
    "CUE_A" -> "A CUE"
    "PLAY_B" -> "B PLAY"
    "CUE_B" -> "B CUE"
    "CROSSFADER" -> "XFADER"
    else -> action
}

private fun getDisplayName(context: Context, uri: Uri): String {
    var name: String? = null
    val cursor: Cursor? = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
    cursor?.use {
        if (it.moveToFirst()) name = it.getString(0)
    }
    return name ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Audio seleccionado"
}

@Composable
private fun DeckPanel(
    title: String,
    accent: Color,
    track: String,
    playing: Boolean,
    position: Long,
    duration: Long,
    onPlay: () -> Unit,
    onCue: () -> Unit,
    onSeek: (Long) -> Unit,
    onLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Panel, RoundedCornerShape(14.dp))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(accent, CircleShape))
            Spacer(Modifier.width(7.dp))
            Text(title, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Text(if (playing) "PLAYING" else "STOPPED", color = if (playing) accent else Muted, fontSize = 10.sp)
        }

        Text(track, color = White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)

        Waveform(accent, Modifier.fillMaxWidth().weight(1f))

        Slider(
            value = position.toFloat().coerceIn(0f, duration.coerceAtLeast(1L).toFloat()),
            onValueChange = { onSeek(it.toLong()) },
            valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
            enabled = duration > 0L
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(position), color = Muted, fontSize = 9.sp)
            Text(formatTime(duration), color = Muted, fontSize = 9.sp)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onPlay,
                enabled = track != "Carga una canción",
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (playing) "PAUSE" else "PLAY", color = Color.Black, fontWeight = FontWeight.Black)
            }
            Button(
                onClick = onCue,
                enabled = duration > 0L,
                colors = ButtonDefaults.buttonColors(containerColor = PanelRaised)
            ) {
                Text("CUE", color = White)
            }
            Button(
                onClick = onLoad,
                colors = ButtonDefaults.buttonColors(containerColor = PanelRaised)
            ) {
                androidx.compose.material3.Icon(Icons.Default.FolderOpen, contentDescription = "Cargar audio")
            }
        }
    }
}

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
}

@Composable
private fun Waveform(accent: Color, modifier: Modifier = Modifier) {
    val bars = remember(accent) {
        List(84) { index ->
            val wave = kotlin.math.abs(kotlin.math.sin(index * 0.37) * kotlin.math.cos(index * 0.13))
            0.12f + wave.toFloat() * 0.82f
        }
    }
    Row(
        modifier = modifier.background(Color(0xFF0B111B), RoundedCornerShape(8.dp)).padding(horizontal = 5.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        bars.forEachIndexed { index, height ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(height)
                    .background(if (index < 42) accent else accent.copy(alpha = 0.42f), RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
private fun MixerPanel(
    crossfader: Float,
    onCrossfaderChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.background(Panel, RoundedCornerShape(14.dp)).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("MIXER", color = White, fontSize = 13.sp, fontWeight = FontWeight.Black)
        Text("CROSSFADER", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Slider(value = crossfader, onValueChange = onCrossfaderChange)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("A", color = Blue, fontWeight = FontWeight.Black)
            Text("B", color = Orange, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(1.dp).background(PanelRaised))
        Text("MASTER OUT", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text("Audio del sistema", color = Muted, fontSize = 9.sp)
        Text("CUE / PHONES", color = Muted, fontSize = 9.sp)
        Text("Pendiente de routing", color = Muted, fontSize = 8.sp)
    }
}
