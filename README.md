# PocketDJ

PocketDJ is an Android DJ-app prototype designed for landscape phones, with a blue/orange dual-deck interface and a planned USB-MIDI workflow for the Hercules DJControl Inpulse 200 MK3.

## Current status

This is the project scaffold, not a finished DJ system. The first milestone is to establish the Android app, a responsive dual-deck UI, local audio-file selection, and USB-MIDI device discovery. Controller mapping, reliable low-latency audio, headphone cue routing, scratching, beat sync, and APK release builds still require implementation and testing on the target phone and controller.

## Target setup

- Phone: OPPO Reno12 F (Android)
- Controller: Hercules DJControl Inpulse 200 MK3
- Orientation: landscape
- Deck colors: A = electric blue, B = orange
- Input: touchscreen and USB-MIDI (planned)

## Build

Open this repository in the latest stable Android Studio and let Gradle sync. Run the `app` configuration on an Android device or emulator.

The project uses Kotlin, Jetpack Compose, and Android's USB-MIDI APIs. A USB-C OTG adapter and, depending on power needs, a powered USB hub may be required to connect the controller.

## Important audio note

USB-MIDI control and USB audio output are separate concerns. Detecting the controller does not guarantee that Android exposes its audio interface or that independent headphone cueing works. Those capabilities must be validated on the actual hardware before claiming full controller support.

## License

Not selected yet.