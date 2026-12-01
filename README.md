
<p align="center">
  <img src="assets/logo-readme.png" alt="vCats" width="260">
</p>

<p align="center">
  <strong>Screen sharing for ViewBoard / vCast receivers</strong>
</p>

<p align="center">
  <a href="https://github.com/liukseek/vCats/releases"><img src="https://img.shields.io/github/v/release/liukseek/vCats" alt="Latest release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/liukseek/vCats" alt="MIT License"></a>
  <img src="https://img.shields.io/badge/Java-22%2B-blue" alt="Java 22 or later">
</p>

---

vCats is a command-line screen-sharing client written in Java for ViewBoard / vCast (EShare-compatible) receivers. It discovers receivers using a PIN or IP address, requests permission to share the screen and streams the desktop as H.264 video.

It can be used from the command line or through a graphical interface.

> **Experimental.** The protocol was reconstructed from the behaviour of the "vCastSender" Chrome extension (v3.2.1) and observations of a receiver on a local network. This project is not affiliated with or endorsed by any vendor.

## Documentation

- [Linux](docs/linux.md), [macOS](docs/macos.md) and [Windows](docs/windows.md) guides
- [Protocol notes](docs/protocol.md) and [architecture](docs/architecture.md)
- [Changelog](CHANGELOG.md), [contributing](CONTRIBUTING.md) and [security](SECURITY.md)

## Quick start

1. Install **JDK 22 or later** and **ffmpeg** (see [Requirements](#requirements)).
2. Download `vcats-<version>.jar` from the [latest release](https://github.com/liukseek/vCats/releases/latest).
3. Open the window, or give the receiver's PIN or IP address:

```bash
java -jar vcats-1.1.0.jar
java -jar vcats-1.1.0.jar 192.168.1.50 --audio
```

The JAR runs on Windows, macOS and Linux. To build it yourself, see [Build](#build).

## Table of Contents

- [Documentation](#documentation)
- [Quick start](#quick-start)
- [Features](#features)
- [Requirements](#requirements)
- [Build](#build)
- [Testing](#testing)
- [Usage](#usage)
  - [Logging](#logging)
- [Graphical interface](#graphical-interface)
- [How it works](#how-it-works)
- [Project structure](#project-structure)
- [Platform notes](#platform-notes)
- [Troubleshooting](#troubleshooting)
- [Limitations](#limitations)
- [Tested receivers](#tested-receivers)
- [License](#license)

## Features

- Discovers receivers using a 6-character PIN or connects directly to an IPv4 address.
- Control channel with device identification, receiver properties and heartbeat.
- Two cast transports, selected automatically or forced from the command line:
  - **WebSocket**, as used by the Chrome extension.
  - **Plain TCP**, as exposed by the native PC receiver.
- Screen capture and H.264 encoding through the system `ffmpeg` on Windows, Linux and macOS. The screen is fitted to the chosen resolution without distortion, with black bars when the aspect ratio differs.
- Screen capture on Wayland through the desktop portal (PipeWire), written in Java. On macOS the Screen Recording permission is checked and requested.
- Optional system audio sharing (`--audio`). Windows captures the default output with WASAPI loopback, with no Stereo Mix or virtual cable. The default format is 24 kHz mono PCM sent to port 25123 of the receiver, which was confirmed on a real board. Several other formats can be tried with `--audio-format` and `--audio-cycle`. See [Audio](#audio).
- Supports both user-initiated sharing and receiver-initiated invitations.
- Test mode that sends a slowly panning photo of kittens instead of the desktop.
- Graphical control window built with Swing, featuring light and dark themes.
- Session lifecycle management, connection monitoring and a log with levels (debug, info, warn, error). See [Logging](#logging).

## Requirements

- **JDK 22** or later.
- **Maven 3.9** or later (required to build the project).
- **ffmpeg** available on the system `PATH`, or specified using `--ffmpeg`.
- Sender and receiver connected to the **same local network**.

The program checks for ffmpeg at startup and, if it is missing, prints the installation command for the current system:

| System | Install command |
| --- | --- |
| Windows | `winget install Gyan.FFmpeg` |
| macOS | `brew install ffmpeg` |
| Linux | `sudo apt install ffmpeg` |

## Build

The project uses Maven to compile the Java sources and package them into an executable JAR.

From the project root, run:

```bash
mvn clean package
```

The resulting JAR is generated in the `target/` directory:

```text
target/vcats-1.1.0.jar
```

To launch the application:

```bash
java -jar target/vcats-1.1.0.jar
```

The JAR does not bundle ffmpeg: it must be installed separately and available on your system `PATH`.

The project can also be imported and built directly in IntelliJ IDEA. The entry point is `io.github.vcats.Main`.

## Testing

vCats includes automated unit tests written with **JUnit 5**.

The tests cover:

- Command-line options, default configuration and `--help` handling.
- FFmpeg argument parsing and the audio source selection.
- H.264 NAL unit parsing.
- H.264 access unit splitting, including chunk boundaries and size limits.
- RTSP message framing and the WebSocket channel.
- The EShare client (connect, setup, decisions, video and audio packets, lost connections).
- Audio packetising, including AAC (ADTS) frame parsing, and the reconnecting audio sender.
- PIN computation, address conversion and IPv4 validation.
- The session lifecycle and the log levels.

Run the tests with:

```bash
mvn test
```

To run a specific test class:

```bash
mvn -Dtest=PinResolverTest test
```

To perform a clean build and run the complete verification lifecycle:

```bash
mvn clean verify
```

## Usage

Run the application with a receiver PIN or IP address:

```bash
java -jar target/vcats-1.1.0.jar <PIN|IP> [options]
```

Without arguments, the program opens the graphical interface.

Examples:

```bash
java -jar target/vcats-1.1.0.jar ABC123
java -jar target/vcats-1.1.0.jar 192.168.1.50 --size 1280x720 --fps 24
java -jar target/vcats-1.1.0.jar 192.168.1.50 --test
```

Press `Ctrl+C` to stop. The program attempts to terminate the sharing session, release the receiver and stop ffmpeg before exiting.

### Logging

Messages go to the console and to the log area of the window. Normal messages look like `[vcast] text`; warnings and errors add the level, for example `[vcast] WARN audio disabled: ...`. The level that is shown is `info` by default and can be changed with a system property or an environment variable:

```bash
java -Dvcats.log=warn -jar target/vcats-1.1.0.jar <PIN|IP>
VCATS_LOG=debug java -jar target/vcats-1.1.0.jar <PIN|IP>
```

The accepted values are `debug`, `info`, `warn` and `error`.

### Options

| Option | Default | Description |
| --- | --- | --- |
| `<PIN\|IP>` | Required | Receiver PIN (6 characters) or IPv4 address |
| `--name NAME` | Local host name | Device name shown on the receiver |
| `--type manual\|invited` | `manual` | `manual`: receiver must accept the share. `invited`: receiver requested it |
| `--size WxH` | `1920x1080` | Output resolution |
| `--fps N` | `30` | Frame rate |
| `--bitrate RATE` | `6M` | Video bitrate: `6M`, `4500k`, or a bare number in kbit/s. Between `100k` and `100M` |
| `--ffmpeg PATH` | `ffmpeg` | ffmpeg executable |
| `--input "ARGS"` | None | Custom ffmpeg input arguments, replacing the default screen capture |
| `--test` | Off | Send the kitten test image instead of the screen (and a test tone with `--audio`) |
| `--audio` | Off | Share the system audio (experimental) |
| `--audio-device NAME` | Automatic | Audio capture device; implies `--audio`. See [Audio](#audio) |
| `--audio-format FORMAT` | `pcm24` | `pcm24`, `pcm`, `pcm44`, `mono` or `aac`; implies `--audio`. See [Audio](#audio) |
| `--audio-cycle` | Off | Plays a 440 Hz test tone in every audio format, 12 seconds each, to find the one the receiver plays; implies `--audio` |
| `--help`, `-h` | | Print the options and exit |
| `--raw` | Automatic | Force the plain TCP transport |
| `--ws` | Automatic | Force the WebSocket transport |

## Graphical interface

Start the program without arguments to open the control window:

```bash
java -jar target/vcats-1.1.0.jar
```

The window is organised into cards (Connection, Video and a collapsible Advanced settings section) and offers the same settings as the command line.

| Field | Option | Notes |
| --- | --- | --- |
| PIN or IP address | `<PIN\|IP>` | Required |
| Device name | `--name` | Defaults to the local host name |
| Share type | `--type` | Manual or invited |
| Transport | `--raw`, `--ws` | Automatic, native TCP or WebSocket |
| Resolution | `--size` | Presets or any `WIDTHxHEIGHT` |
| Frame rate | `--fps` | Presets or values from 1 to 60 |
| Bitrate | `--bitrate` | For example `6M` or `4500k`. A bare number means kbit/s |
| Share system audio | `--audio` | Experimental. See [Audio](#audio) |
| Test image | `--test` | Sends the kitten image instead of the screen |
| ffmpeg | `--ffmpeg` | Advanced settings. Path to the executable |
| Custom ffmpeg input | `--input` | Advanced settings. Leave empty to capture the screen |
| Audio device | `--audio-device` | Advanced settings. Leave empty to detect it automatically |
| Audio format | `--audio-format` | Advanced settings. Defaults to PCM 24 kHz mono on the board's port 25123 |

- **Start** validates the settings, locks the form and starts the session. Invalid values and connection errors are displayed above the log.
- **Stop** ends the share and releases the receiver.
- Closing the window during a share stops the session first.
- The **status indicator** shows the current stage: resolving, connecting, waiting, casting or stopped.
- The **log area** displays the same messages as the console.
- The **theme** follows the system setting at startup where supported. The button in the top right switches between light and dark.
- The **logo** is loaded from `assets/logo.png`. See [Assets](#assets).

## How it works

1. **Discovery.** A PIN encodes the receiver's address. The first octet is derived from the local network interfaces and each candidate is probed on the control port. An IP address is used directly.
2. **Control channel.** A WebSocket on port 57407 carries line-based text messages. The client introduces itself, requests receiver properties and sends a heartbeat every 3 seconds. The receiver reports events such as `startMirror`, `stopMirror` and `disconnect`.
3. **Transport selection.** The client checks the available cast transports and selects WebSocket or plain TCP. The transport can also be forced using `--raw` or `--ws`.
4. **Cast channel.** An RTSP-like exchange negotiates the session: `OPTIONS` for keep-alive, `SETUP` to start and `TEARDOWN` to end. The receiver's response is used to determine whether sharing is accepted.
5. **Video.** ffmpeg captures the screen and encodes H.264 with access unit delimiters. The client splits the stream into access units, sends the SPS/PPS configuration first and then the video frames, each preceded by a 128-byte header containing payload length, type and timestamp.
6. **Audio (optional).** A second capture process produces raw PCM, converted by ffmpeg to 24 kHz, mono, signed 16-bit. The client cuts it into 20 ms packets (960 bytes) and sends them as plain TCP, with no header, to the audio port 25123 of the receiver, which plays them. Other formats (`pcm`, `pcm44`, `mono`, `aac`) go on the EShare audio channel with the 128-byte header instead; see [Audio](#audio).

The protocol is described in [docs/protocol.md](docs/protocol.md).

### Ports

| Purpose | WebSocket transport | Plain TCP transport |
| --- | --- | --- |
| Control | 57407 | 57407 |
| RTSP | 51042 | 51040 |
| Video | 51032 | 51030 |
| Audio | 51033 | 51020 |

The control channel always uses WebSocket, regardless of the selected cast transport.

## Project structure

Java sources are under `src/main/java/io/github/vcats/`, automated tests under `src/test/java/`, notes and guides under `docs/`, and images in `assets/`. `src/main/native/` holds the small programs that Java starts as separate processes to capture audio: the Swift helper for macOS (built by hand, see [Audio](#audio)) and the C# helper for Windows (built automatically on first use with the `csc.exe` that ships with Windows).

```text
assets/                    Logo and test image
docs/                      Protocol notes and platform guides
src/
├── main/
│   ├── java/io/github/vcats/
│   │   ├── Main.java
│   │   ├── config/        Options, Bitrate
│   │   ├── util/          Log, AppPaths, Processes, MacPermissions
│   │   ├── audio/         AudioCapture, AudioFormat, AudioSource, AudioPump, LoopbackHelper
│   │   ├── ui/            ControlWindow, OptionsForm, LogPanel, theme/, widget/
│   │   ├── net/           Channel, WebSocketChannel, TcpChannel, Transport, ReconnectingSender
│   │   ├── protocol/      Protocol, PinResolver, ControlClient, EShareClient
│   │   ├── media/         Ffmpeg, WaylandCapture, VideoPump, AuSplitter, H264
│   │   └── session/       CastRunner, CastSession, Phase
│   └── native/            Programs started as separate processes
│       ├── macos/         SystemAudioCapture.swift
│       └── windows/       vcats-loopback.cs (system audio)
└── test/
    └── java/io/github/vcats/
        ├── MainTest
        ├── audio/         AudioPumpTest, AudioSourceTest
        ├── config/        OptionsTest
        ├── media/         AuSplitterTest, FfmpegTest, H264Test
        ├── net/           ReconnectingSenderTest, RtspFramerTest, WebSocketChannelTest
        ├── protocol/      EShareClientTest, PinResolverTest
        ├── session/       CastSessionTest
        └── util/          LogTest
```

### Assets

The logo and the test image are looked up in this order: the working directory, the folder of the JAR (and up to five parent folders), and finally the `assets/` folder bundled inside the JAR. The Maven build packages `assets/` into the JAR, so a copied JAR works from any folder. If an asset is missing, the program still runs: without the logo in the window, and with a generated test pattern instead of the kitten image.

## Platform notes

### Video

| System | Capture backend | Notes |
| --- | --- | --- |
| Windows | `gdigrab` | Restart the IDE or terminal after installing ffmpeg so the new `PATH` is picked up |
| macOS | `avfoundation` | The terminal or IDE needs Screen Recording permission. vCats checks it, triggers the system prompt and opens the settings pane; after granting it, quit and reopen that app. The screen device index is detected automatically |
| Linux (X11) | `x11grab` | Works out of the box |
| Linux (Wayland) | desktop portal + PipeWire, in Java (`java.lang.foreign`) | The system "share your screen" dialog appears at each start. Needs `libglib2.0-0`, `libgstreamer1.0-0`, `gstreamer1.0-pipewire`, `gstreamer1.0-plugins-base` and `xdg-desktop-portal` with the backend for your desktop |

The captured screen is scaled to fit the chosen resolution without changing its aspect ratio, and padded with black bars when needed. Odd width or height values are rounded down to the next even number, as required by H.264.

### Audio

Audio is optional and experimental. It is enabled with `--audio` (or the "Share system audio" switch) and never stops the video: if no audio source can be started, the reason is logged and the share continues without sound.

| System | Source used | Requirements |
| --- | --- | --- |
| Windows | WASAPI loopback of the default output through a small helper (built automatically with the `csc.exe` that ships with Windows); falls back to an ffmpeg `dshow` loopback device | Nothing to install. Silence is sent while nothing is playing, so the stream keeps a steady clock |
| macOS | ScreenCaptureKit helper `native/macos/vcats-audio` if present, otherwise ffmpeg `avfoundation` on a loopback device | macOS 13 or later and Screen Recording permission for the helper, or a loopback device such as BlackHole |
| Linux | ffmpeg `pulse` on the monitor source of the default output (picked from `pactl list short sources`) | PulseAudio, or PipeWire with `pipewire-pulse` and `pulseaudio-utils`. In a virtual machine, add a sound device. If no monitor exists, or ffmpeg exits at once, the reason is logged and the share continues without sound |

Use `--audio-device NAME` to choose a device explicitly: a DirectShow device name on Windows, an AVFoundation audio device index or name on macOS, a PulseAudio source name on Linux (for example `alsa_output.pci-0000_00_1f.3.analog-stereo.monitor`). On Windows the device names are listed by `ffmpeg -list_devices true -f dshow -i dummy`, on macOS by `ffmpeg -f avfoundation -list_devices true -i ""`, on Linux by `pactl list short sources`.

The default format is `pcm24`: raw PCM, 24 kHz, mono, signed 16-bit, sent as plain TCP to port 25123 of the board, which was confirmed to play on a real board. `--audio-cycle` plays a 440 Hz test tone in every format for 12 seconds each, announcing the format in the log, so you can hear which one a different receiver accepts. Other values for `--audio-format` (or "Audio format" in the advanced settings): `pcm` (48 kHz stereo), `pcm44` (44.1 kHz), `mono` (48 kHz) or `aac` (AAC-LC in ADTS frames); these use the EShare audio channel. While sharing, the log prints every 5 seconds how many audio packets were sent and the peak level (`peak level 0%` means the capture itself is silent), and the first messages the board sends back on the audio and video channels.

With `--test --audio` a 440 Hz test tone is sent instead of the system audio, to check the audio path without any capture device.

To build the macOS helper:

```bash
mkdir -p native/macos
swiftc -O -parse-as-library src/main/native/macos/SystemAudioCapture.swift -o native/macos/vcats-audio
```

The helper is searched in the working directory and next to the JAR. It is not part of the Maven build and the compiled binary is ignored by git.

## Troubleshooting

**`Connection refused` when the cast starts**

The control port answered but the cast ports did not. The receiver may use the other transport: try `--raw` or `--ws`. If neither works, check that screen sharing is enabled on the receiver.

**`ffmpeg is not executable`**

Install ffmpeg or pass its location with `--ffmpeg`. On Windows, restart the IDE after installing so it sees the new `PATH`.

**The share is never accepted**

With `--type manual`, someone has to accept the request on the receiver. The program waits up to 60 seconds.

**Black or empty image on Linux**

On Wayland the screen can only be captured through the desktop portal: accept the system "share your screen" dialog when it appears, and make sure the packages listed in [Platform notes](#platform-notes) are installed (`gstreamer1.0-pipewire` and an `xdg-desktop-portal` backend for your desktop). If the log says the libraries are missing, it lists what to install. In an X11 session no portal is involved; if the image is still black, check that `DISPLAY` is set.

**No sound on the receiver**

Check the log for a line starting with `audio disabled:`, which explains why no audio source could be started. Then try `--test --audio`: if the test tone is heard, the connection and the audio channel work and the problem is the capture device, which you can choose with `--audio-device`. If the tone is silent too, the receiver may expect a different audio format (see Limitations).

**`audio disabled: no audio output to capture` (Linux)**

There is no PulseAudio or PipeWire monitor source. In a virtual machine, add a sound device in the machine settings. On Debian and Ubuntu with PipeWire, install `pipewire-pulse` and `pulseaudio-utils`. `pactl list short sources` must list a name ending in `.monitor`; if it does, pass it with `--audio-device NAME`.

**`the audio capture stopped right away (exit code ...)`**

ffmpeg or the capture helper exited at once. The log lines that start with `audio capture:` just above carry the message from the program, and the same text is added to this error. On Linux a plainer ffmpeg command is tried automatically before giving up.

**macOS: `Screen Recording permission is missing`**

Turn on Screen Recording for the app that runs vCats (Terminal, iTerm or your IDE) in System Settings, Privacy & Security, Screen & System Audio Recording. Then quit and reopen that app. Without the permission macOS delivers only the wallpaper or nothing, with no error.

**The receiver stutters or freezes, or the log shows a very high frame count**

The receiver reports its own frame rate (`"Framerate":"24"` on the board used for testing). The sender limits the video to `--fps`, 30 by default. If it still stutters, try `--fps 24` or a lower resolution or bitrate.

**The board plays no sound on port 25123**

That port and the 24 kHz mono format were confirmed on one board only. Run with `--audio-cycle`: it plays a 440 Hz tone in every format and names the format in the log. Use the one you hear with `--audio-format`.

**`UnsupportedClassVersionError`**

The JDK is older than 22. Install JDK 22 or later and check `java -version`.

**The video looks blocky or blurry**

Raise the bitrate, for example `--bitrate 10M`, or lower the resolution or frame rate. The default of `6M` is meant for 1080p at 30 fps over a good Wi-Fi or wired connection.

**Checking the connection**

Run with `--test`. The receiver should show a slowly panning photo of kittens. This separates connection problems from screen-capture problems and shows whether the stream is live.

The image is read from `assets/test-kittens.jpg` (see [Assets](#assets)). If the file is missing, a generated test pattern is sent instead.

## Limitations

- Sender only: there is no receiver implementation.
- Audio is experimental. By default it is sent as raw 24 kHz mono PCM to port 25123 of the board (tested on one ViewBoard); other receivers may expect another format, see `--audio-cycle`. Audio and video are not explicitly synchronised.
- System audio capture works out of the box on Windows (WASAPI loopback). On macOS it needs a loopback device such as BlackHole, unless the ScreenCaptureKit helper is built; on Linux it needs a PulseAudio or PipeWire monitor source.
- The control channel uses plain `ws://`, with no encryption or authentication beyond the receiver accepting the share. Use it only on trusted networks and with receivers you are authorised to use.
- Automated unit tests cover selected components; they do not replace integration testing with a real receiver.
- Tested with a real ViewBoard on Windows, Linux and macOS. Audio has been checked most on Windows; on macOS it needs a loopback device such as BlackHole.
- The protocol is reconstructed, not officially documented. Other receiver versions may behave differently.

## Tested receivers

| Receiver | Transport | Sender | Video | Audio |
| --- | --- | --- | --- | --- |
| ViewBoard, native PC receiver | Plain TCP (ports 51040, 51030, 51020) | Windows | Works | Works, 24 kHz mono PCM on port 25123 |
| ViewBoard, native PC receiver | Plain TCP | Linux | Works | Reported working |
| ViewBoard, native PC receiver | Plain TCP | macOS | Works | Needs a loopback device such as BlackHole |

The WebSocket transport has not been seen on a real board. If you try another model or firmware, please open an issue with the receiver name, the transport that `cast transport:` reports in the log, and what worked, so this table can grow.

## License

Released under the MIT License. See [LICENSE](LICENSE) for the full text.
