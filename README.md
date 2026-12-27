# PocketDJ

PocketDJ is an Android DJ-app prototype for landscape phones, with a custom blue/orange dual-deck interface and a planned USB-MIDI workflow for the Hercules DJControl Inpulse 200 MK3.

## Current status — 0.2.0

### Implemented in the app
- Landscape dual-deck interface built with Kotlin and Jetpack Compose.
- Independent audio players for Deck A and Deck B using AndroidX Media3 ExoPlayer.
- Load an audio file into either deck using Android's document picker.
- Play/pause, return-to-start CUE, and seek within each loaded track.
- Crossfader changes the relative deck output volumes.
- Basic USB and Android MIDI device enumeration.

### Not implemented / not verified
- Hercules button, jog wheel, pad, pitch-fader, and LED mapping.
- Low-latency scratching, pitch control, beat sync, loops, hot cues, EQ, filters, and waveform analysis.
- Independent headphone cue / split master output.
- Audio interface compatibility and stable simultaneous output on the OPPO Reno12 F.
- A release APK and a verified successful build.

## Target setup
- Phone: OPPO Reno12 F (Android)
- Controller: Hercules DJControl Inpulse 200 MK3
- Orientation: landscape
- Deck colors: A = electric blue, B = orange
- Input: touchscreen and USB-MIDI (planned)

## Build
Open this repository in Android Studio, allow Gradle sync, then run the `app` configuration on an Android device or emulator.

The project uses Kotlin, Jetpack Compose, AndroidX Media3 ExoPlayer, and Android MIDI device discovery. A USB-C OTG adapter and, depending on power needs, a powered USB hub may be required to connect the controller.

## Important audio note
The current crossfader controls the two software players' relative output volumes. It is not a professional DJ audio mixer and does not provide independent headphone cueing. USB-MIDI control and USB audio output are separate concerns. Detecting the controller does not guarantee that Android exposes its audio interface or that independent headphone cueing works. Those capabilities must be validated on the actual hardware.

## License
Not selected yet.
