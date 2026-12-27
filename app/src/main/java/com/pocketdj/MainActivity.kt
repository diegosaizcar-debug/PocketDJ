package com.pocketdj

import android.content.Context
import android.hardware.usb.UsbManager
import android.media.midi.MidiManager
import android.os.Bundle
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF090D14)
private val Panel = Color(0xFF121A27)
private val PanelRaised = Color(0xFF1A2636)
private val Blue = Color(0xFF168BFF)
private val Orange = Color(0xFFFF8A24)
private val Muted = Color(0xFF91A0B4)
private val White = Color(0xFFF4F7FB)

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
    var deckATrack by remember { mutableStateOf("Carga una canción") }
    var deckBTrack by remember { mutableStateOf("Carga una canción") }
    var deckAPlaying by remember { mutableStateOf(false) }
    var deckBPlaying by remember { mutableStateOf(false) }
    var crossfader by remember { mutableFloatStateOf(0.5f) }
    var midiDevices by remember { mutableStateOf(emptyList<String>()) }
    var usbDevices by remember { mutableStateOf(emptyList<String>()) }

    val pickDeckA = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { deckATrack = it.lastPathSegment?.substringAfterLast('/') ?: "Audio seleccionado" }
    }
    val pickDeckB = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { deckBTrack = it.lastPathSegment?.substringAfterLast('/') ?: "Audio seleccionado" }
    }

    fun refreshDevices() {
        val midiManager = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
        midiDevices = midiManager?.devices?.map { info ->
            info.properties.getString(android.media.midi.MidiDeviceInfo.PROPERTY_NAME)
                ?: "Dispositivo MIDI"
        } ?: emptyList()

        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        usbDevices = usbManager?.deviceList?.values?.map { device ->
            "${device.manufacturerName ?: "USB"} ${device.productName ?: "device"}"
        } ?: emptyList()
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
                Text("ANDROID DJ SYSTEM", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("MIDI: ${midiDevices.size}  ·  USB: ${usbDevices.size}", color = Muted, fontSize = 11.sp)
                Button(
                    onClick = { refreshDevices() },
                    colors = ButtonDefaults.buttonColors(containerColor = PanelRaised),
                    contentPadding = ButtonDefaults.ContentPadding
                ) {
                    androidx.compose.material3.Icon(Icons.Default.Refresh, contentDescription = "Actualizar dispositivos")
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
                    onPlay = { deckAPlaying = !deckAPlaying },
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
                    onPlay = { deckBPlaying = !deckBPlaying },
                    onLoad = { pickDeckB.launch(arrayOf("audio/*")) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "PROTOTIPO VISUAL · Audio y mapeo MIDI pendientes",
                    color = Muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.weight(1f))
                val deviceSummary = (midiDevices + usbDevices).distinct().joinToString().ifBlank { "Conecta tu Hercules por USB OTG" }
                Text(deviceSummary, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun DeckPanel(
    title: String,
    accent: Color,
    track: String,
    playing: Boolean,
    onPlay: () -> Unit,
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
            Text("128.0 BPM", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        Text(
            track,
            color = White,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Waveform(accent, Modifier.fillMaxWidth().weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (playing) "PAUSE" else "PLAY", color = Color.Black, fontWeight = FontWeight.Black)
            }
            Button(
                onClick = onLoad,
                colors = ButtonDefaults.buttonColors(containerColor = PanelRaised),
                modifier = Modifier.weight(1f)
            ) {
                androidx.compose.material3.Icon(Icons.Default.FolderOpen, contentDescription = "Cargar audio")
                Spacer(Modifier.width(4.dp))
                Text("LOAD", color = White)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("CUE", "SYNC", "LOOP", "HOT CUE").forEach { label ->
                Box(
                    modifier = Modifier.weight(1f).background(PanelRaised, RoundedCornerShape(6.dp)).padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun Waveform(accent: Color, modifier: Modifier = Modifier) {
    val bars = remember(accent) {
        List(84) { index ->
            val wave = kotlin.math.abs(kotlin.math.sin(index * 0.37) * kotlin.math.cos(index * 0.13))
            (0.12f + wave.toFloat() * 0.82f)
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
        Text("MASTER", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Slider(value = 0.78f, onValueChange = {}, enabled = false)
        Text("3-BAND EQ", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("HI", "MID", "LOW").forEach { label ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(34.dp).background(PanelRaised, CircleShape).border(2.dp, Blue.copy(alpha = 0.8f), CircleShape))
                    Text(label, color = Muted, fontSize = 8.sp)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text("CROSSFADER", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Slider(value = crossfader, onValueChange = onCrossfaderChange)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("A", color = Blue, fontWeight = FontWeight.Black)
            Text("B", color = Orange, fontWeight = FontWeight.Black)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(PanelRaised))
        Text("MASTER OUT", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text("CUE / PHONES", color = Muted, fontSize = 9.sp)
    }
}
