package com.pocketdj

import android.content.Context
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.Looper
import java.util.concurrent.ConcurrentHashMap

data class MidiInputEvent(
    val kind: String,
    val channel: Int,
    val data1: Int,
    val data2: Int,
    val command: Int
) {
    val signature: String get() = "$command:$channel:$data1"
    val label: String get() = "$kind · CH $channel · $data1 · $data2"
    val isButtonPress: Boolean get() = kind == "NoteOn" && data2 > 0
    val isLearnable: Boolean get() = kind == "NoteOn" || kind == "CC"
}

/**
 * Decodes the MIDI byte stream. MIDI messages may be split across callbacks,
 * and channel messages may use running status, so parsing must retain state.
 */
private class MidiStreamParser {
    private var runningStatus = 0
    private var currentStatus = 0
    private var expectedData = 0
    private var receivedData = 0
    private var firstData = 0
    private var inSysEx = false

    @Synchronized
    fun feed(bytes: ByteArray, offset: Int, count: Int): List<MidiInputEvent> {
        val events = mutableListOf<MidiInputEvent>()
        val end = offset + count
        for (index in offset until end) {
            val value = bytes[index].toInt() and 0xFF

            // Real-time bytes can appear anywhere, including inside SysEx.
            if (value >= 0xF8) continue

            if (value >= 0x80) {
                when {
                    value in 0x80..0xEF -> {
                        inSysEx = false
                        runningStatus = value
                        beginMessage(value)
                    }
                    value == 0xF0 -> {
                        runningStatus = 0
                        currentStatus = 0
                        expectedData = 0
                        receivedData = 0
                        inSysEx = true
                    }
                    value == 0xF7 -> {
                        inSysEx = false
                        currentStatus = 0
                        expectedData = 0
                        receivedData = 0
                    }
                    else -> {
                        // System Common messages cancel running status.
                        runningStatus = 0
                        inSysEx = false
                        when (value) {
                            0xF1, 0xF3 -> beginMessage(value, 1)
                            0xF2 -> beginMessage(value, 2)
                            else -> {
                                currentStatus = 0
                                expectedData = 0
                                receivedData = 0
                            }
                        }
                    }
                }
                continue
            }

            if (inSysEx) continue
            if (currentStatus == 0) {
                if (runningStatus == 0) continue
                beginMessage(runningStatus)
            }

            if (receivedData == 0) {
                firstData = value and 0x7F
                receivedData = 1
                if (expectedData == 1 && currentStatus in 0x80..0xEF) {
                    events += createEvent(currentStatus, firstData, 0)
                }
            } else {
                val secondData = value and 0x7F
                receivedData = 2
                if (currentStatus in 0x80..0xEF) {
                    events += createEvent(currentStatus, firstData, secondData)
                }
            }

            if (receivedData >= expectedData) {
                if (runningStatus != 0) beginMessage(runningStatus)
                else {
                    currentStatus = 0
                    expectedData = 0
                    receivedData = 0
                }
            }
        }
        return events
    }

    private fun beginMessage(status: Int, systemLength: Int? = null) {
        currentStatus = status
        expectedData = systemLength ?: when (status and 0xF0) {
            0xC0, 0xD0 -> 1
            else -> 2
        }
        receivedData = 0
    }

    private fun createEvent(status: Int, data1: Int, data2: Int): MidiInputEvent {
        val command = status and 0xF0
        val channel = (status and 0x0F) + 1
        val kind = when (command) {
            0x80 -> "NoteOff"
            0x90 -> if (data2 == 0) "NoteOff" else "NoteOn"
            0xA0 -> "Aftertouch"
            0xB0 -> "CC"
            0xC0 -> "Program"
            0xD0 -> "ChannelPressure"
            0xE0 -> "PitchBend"
            else -> "MIDI"
        }
        return MidiInputEvent(kind, channel, data1, data2, command)
    }
}

class MidiInputMonitor(
    context: Context,
    private val onEvent: (String) -> Unit,
    private val onMidiMessage: (MidiInputEvent) -> Unit,
    private val onDevicesChanged: () -> Unit = {}
) {
    private val manager = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
    private val handler = Handler(Looper.getMainLooper())
    private val devices = ConcurrentHashMap<Int, MidiDevice>()
    private val ports = ConcurrentHashMap<Int, MutableList<MidiOutputPort>>()
    private val pendingDevices = ConcurrentHashMap.newKeySet<Int>()
    private val parser = MidiStreamParser()
    @Volatile private var closed = false

    private val receiver = object : MidiReceiver() {
        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            parser.feed(msg, offset, count).forEach { event ->
                handler.post {
                    if (!closed) {
                        onEvent(event.label)
                        onMidiMessage(event)
                    }
                }
            }
        }
    }

    private val callback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(info: MidiDeviceInfo) { attach(info) }
        override fun onDeviceRemoved(info: MidiDeviceInfo) { detach(info.id) }
    }

    fun start() {
        if (manager == null) {
            onEvent("Android MIDI no disponible")
            return
        }
        manager.registerDeviceCallback(callback, handler)
        manager.devices.forEach { attach(it) }
    }

    private fun attach(info: MidiDeviceInfo) {
        if (closed || manager == null || devices.containsKey(info.id) || !pendingDevices.add(info.id)) return
        val outputPorts = info.ports.filter { it.type == MidiDeviceInfo.PortInfo.TYPE_OUTPUT }
        if (outputPorts.isEmpty()) {
            pendingDevices.remove(info.id)
            return
        }
        manager.openDevice(info, { device ->
            pendingDevices.remove(info.id)
            if (device == null) {
                handler.post { if (!closed) onEvent("No se pudo abrir MIDI") }
                return@openDevice
            }
            if (closed) {
                device.close()
                return@openDevice
            }
            devices[info.id] = device
            val opened = mutableListOf<MidiOutputPort>()
            outputPorts.forEach { portInfo ->
                val port = device.openOutputPort(portInfo.portNumber)
                if (port != null) {
                    port.connect(receiver)
                    opened.add(port)
                }
            }
            ports[info.id] = opened
            handler.post {
                if (!closed) {
                    onEvent("MIDI conectado: " + (info.properties.getString(MidiDeviceInfo.PROPERTY_NAME) ?: "Controlador"))
                    onDevicesChanged()
                }
            }
        }, handler)
    }

    private fun detach(id: Int) {
        pendingDevices.remove(id)
        ports.remove(id)?.forEach { runCatching { it.close() } }
        devices.remove(id)?.let { runCatching { it.close() } }
        handler.post {
            if (!closed) {
                onEvent("Dispositivo MIDI desconectado")
                onDevicesChanged()
            }
        }
    }

    fun stop() {
        closed = true
        manager?.unregisterDeviceCallback(callback)
        pendingDevices.clear()
        ports.keys.toList().forEach { id ->
            ports.remove(id)?.forEach { runCatching { it.close() } }
            devices.remove(id)?.let { runCatching { it.close() } }
        }
        devices.clear()
        ports.clear()
    }
}
