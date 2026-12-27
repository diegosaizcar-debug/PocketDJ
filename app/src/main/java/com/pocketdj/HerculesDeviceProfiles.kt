package com.pocketdj

/**
 * Device-family recognition only. A recognized controller still needs a verified
 * MIDI mapping before its controls can operate the DJ decks.
 */
object HerculesDeviceProfiles {
    data class Profile(
        val id: String,
        val displayName: String,
        val matchTerms: List<String>,
        val status: String = "Detectable · mapping to be verified"
    )

    private val profiles = listOf(
        Profile("inpulse-200-mk3", "Hercules DJControl Inpulse 200 MK3", listOf("inpulse 200 mk3", "djcontrol inpulse 200 mk3")),
        Profile("inpulse-200", "Hercules DJControl Inpulse 200", listOf("inpulse 200")),
        Profile("inpulse-300", "Hercules DJControl Inpulse 300 family", listOf("inpulse 300")),
        Profile("inpulse-500", "Hercules DJControl Inpulse 500", listOf("inpulse 500")),
        Profile("inpulse- T7", "Hercules DJControl T7", listOf("djcontrol t7", "hercules t7")),
        Profile("starlight", "Hercules DJControl Starlight", listOf("starlight")),
        Profile("djcontrol-mix", "Hercules DJControl Mix family", listOf("djcontrol mix")),
        Profile("p32", "Hercules P32", listOf("p32"))
    )

    fun identify(deviceName: String): Profile? {
        val normalized = deviceName.lowercase()
        return profiles.firstOrNull { profile ->
            profile.matchTerms.any { normalized.contains(it) }
        } ?: if (
            normalized.contains("hercules") ||
            normalized.contains("guillemot")
        ) {
            Profile("hercules-midi-generic", "Hercules MIDI controller", emptyList())
        } else {
            null
        }
    }

    fun isHerculesUsb(vendorId: Int): Boolean = vendorId == 0x06F8
}
