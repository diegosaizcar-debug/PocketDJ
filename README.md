# PocketDJ

PocketDJ is an Android DJ-app prototype for landscape phones, with a custom blue/orange dual-deck interface and a USB-MIDI compatibility path focused on Hercules DJ controllers.

## Current status — 0.5.1

### Implemented in the app
- Landscape dual-deck interface built with Kotlin and Jetpack Compose.
- Independent audio players for Deck A and Deck B using AndroidX Media3 ExoPlayer.
- Load an audio file into either deck using Android's document picker.
- Persistent in-app audio library: add multiple audio files, search and sort saved entries, load a track directly into Deck A or B, and remove entries. Access is retained where the document provider supports persistable URI permissions.
- Play/pause, return-to-start CUE, and seek within each loaded track.
- Crossfader changes the relative deck output volumes.
- Android MIDI device discovery and MIDI input monitoring.
- MIDI stream parser retains partial messages across callbacks, supports channel-message running status, ignores real-time bytes safely, and skips SysEx payloads.
- MIDI Learn for Deck A/B Play and Cue plus the crossfader; mappings are saved on the phone and can be learned from compatible MIDI messages.
- Initial Hercules family recognition using MIDI device names and the Hercules/Guillemot USB vendor ID.
- Device list refresh when Android reports a MIDI controller being connected or removed.
- Guards against duplicate concurrent MIDI device-open requests.

### Compatibility approach
- Target: Android phones that support the required Android MIDI APIs.
- Connection: USB OTG / USB host support is required for wired USB controllers.
- Controller focus: Hercules DJControl families, starting with the Inpulse 200 MK3.
- Recognition is not the same as a working control mapping. Each controller model must have its MIDI messages captured and its controls mapped and tested.
- USB audio support, latency, and independent headphone routing vary by phone and controller and must be tested on real hardware.

### Not implemented / not verified
- SoundCloud mixing integration: not implemented. SoundCloud's public API guidance excludes mixing its catalogue with other content; an approved exception or license would be needed before adding catalogue-to-deck playback. See [SoundCloud API guidance](https://help.soundcloud.com/hc/en-us/articles/115003446727-SoundCloud-Public-APIs) and [API terms](https://developers.soundcloud.com/docs/api/terms-of-use/).
- Verified jog wheel, pad, pitch-fader, and LED mappings. MIDI Learn currently supports Note On buttons for Play/Cue and CC for the crossfader; jog scratching and pitch control are not implemented.
- Low-latency scratching, pitch control, beat sync, loops, hot cues, EQ, filters, and waveform analysis.
- Independent headphone cue / split master output.
- Stable simultaneous audio output across different Android phone models.

## Target setup
- First test phone: OPPO Reno12 F (Android)
- First test controller: Hercules DJControl Inpulse 200 MK3
- Orientation: landscape
- Deck colors: A = electric blue, B = orange
- Input: touchscreen and USB-MIDI

## Build

GitHub Actions builds a debug APK on pushes to `main`. The APK is published as the `PocketDJ-debug` workflow artifact when the build succeeds. This is a development build, not a Play Store release.

Open this repository in Android Studio, allow Gradle sync, then run the `app` configuration on an Android device or emulator.

The project uses Kotlin, Jetpack Compose, AndroidX Media3 ExoPlayer, and Android MIDI device discovery. A USB-C OTG adapter and, depending on power needs, a powered USB hub may be required to connect the controller.

## Important audio note
The current crossfader controls the two software players' relative output volumes. It is not a professional DJ audio mixer and does not provide independent headphone cueing. USB-MIDI control and USB audio output are separate concerns. Detecting the controller does not guarantee that Android exposes its audio interface or that independent headphone cueing works. Those capabilities must be validated on the actual hardware.

## License
Not selected yet.
