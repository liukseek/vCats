# macOS

## What you need

```bash
brew install ffmpeg maven
```

and **JDK 22 or later**, for example a Temurin build or `brew install openjdk`. Check
with `java -version`.

## Screen Recording permission

macOS only lets an app capture the screen after you allow it. The permission belongs to
the app that runs vCats: Terminal, iTerm or your IDE, not Java.

1. Start vCats. If the permission is missing, it asks macOS and opens the settings pane.
2. In System Settings, Privacy & Security, Screen & System Audio Recording, turn the app on.
3. Quit that app completely and open it again, then start vCats again.

Without the permission macOS delivers only the wallpaper or nothing, with no error, so
vCats checks it before it starts.

## Video

Capture uses ffmpeg's `avfoundation`. The screen device index is found automatically.
The system may report a pixel format message from the capture device; it is harmless.
The frame rate is limited to `--fps` (30 by default) because the capture can deliver
far more frames than the receiver can take.

## Audio

macOS has no built-in way to record what the computer is playing. Two options:

### BlackHole (virtual device)

```bash
brew install blackhole-2ch
```

Then open Audio MIDI Setup, create a Multi-Output Device with your speakers and
BlackHole, and use it as the output. vCats looks for BlackHole by name. To choose a
device by hand:

```bash
ffmpeg -f avfoundation -list_devices true -i ""
java -jar vcats-1.1.0.jar <PIN|IP> --audio-device <index>
```

### ScreenCaptureKit helper (macOS 13 or later)

A small Swift program records the system audio with no virtual device. It is not part
of the Maven build:

```bash
mkdir -p native/macos
swiftc -O -parse-as-library src/main/native/macos/SystemAudioCapture.swift -o native/macos/vcats-audio
```

vCats uses it when it finds `native/macos/vcats-audio` in the working directory or next to
the JAR. It needs the same Screen Recording permission.
