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

class MidiInputMonitor(
    context: Context,
    private val onEvent: (String) -> Unit,
    private val onDevicesChanged: () -> Unit = {}
) {
    private val manager = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
    private val handler = Handler(Looper.getMainLooper())
    private val devices = ConcurrentHashMap<Int, MidiDevice>()
    private val ports = ConcurrentHashMap<Int, MutableList<MidiOutputPort>>()
    @Volatile private var closed = false

    private val receiver = object : MidiReceiver() {
        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            if (count <= 0) return
            val status = msg[offset].toInt() and 0xFF
            val command = status and 0xF0
            val channel = (status and 0x0F) + 1
            val data1 = if (count > 1) msg[offset + 1].toInt() and 0x7F else 0
            val data2 = if (count > 2) msg[offset + 2].toInt() and 0x7F else 0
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
            handler.post {
                if (!closed) onEvent("$kind · CH $channel · $data1 · $data2")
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
        if (closed || manager == null || devices.containsKey(info.id)) return
        val outputPorts = info.ports.filter { it.type == MidiDeviceInfo.PortInfo.TYPE_OUTPUT }
        if (outputPorts.isEmpty()) return
        manager.openDevice(info, { device ->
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
        ports.keys.toList().forEach { id ->
            ports.remove(id)?.forEach { runCatching { it.close() } }
            devices.remove(id)?.let { runCatching { it.close() } }
        }
        devices.clear()
        ports.clear()
    }
}
