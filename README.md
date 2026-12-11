<h1 align="center">vCats</h1>

<p align="center">
  <img src="assets/logo-readme.png" alt="vCats" width="260">
</p>

<h3 align="center">Open-source wireless screen sharing for ViewBoard / vCast receivers</h3>

<p align="center">
  <a href="https://github.com/liukseek/vCats">
    <img src="https://img.shields.io/badge/Project-vCats-222222?style=for-the-badge&logo=github&logoColor=white" alt="GitHub">
  </a>
  <img src="https://img.shields.io/badge/Java-22-orange?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 22">
  <img src="https://img.shields.io/badge/Maven-3.9+-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white" alt="Maven">
  <img src="https://img.shields.io/badge/License-MIT-green?style=for-the-badge" alt="MIT License">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Windows-Supported-0078D6?style=flat-square&logo=windows" alt="Windows">
  <img src="https://img.shields.io/badge/macOS-Supported-000000?style=flat-square&logo=apple" alt="macOS">
  <img src="https://img.shields.io/badge/Linux-Experimental-FCC624?style=flat-square&logo=linux&logoColor=black" alt="Linux">
  <img src="https://img.shields.io/badge/Status-Experimental-yellow?style=flat-square" alt="Experimental">
</p>

---

## Table of contents

- [Overview](#overview)
- [Features](#features)
- [Graphical interface](#graphical-interface)
- [Requirements](#requirements)
- [Installation](#installation)
    - [1. Install FFmpeg](#1-install-ffmpeg)
    - [2. Clone the repository](#2-clone-the-repository)
    - [3. Build the project](#3-build-the-project)
    - [4. Launch vCats](#4-launch-vcats)
- [Usage](#usage)
    - [Graphical mode](#graphical-mode)
    - [Command-line mode](#command-line-mode)
- [Command-line options](#command-line-options)
    - [Sharing modes](#sharing-modes)
    - [Transport modes](#transport-modes)
- [How it works](#how-it-works)
    - [1. Receiver discovery](#1-receiver-discovery)
    - [2. Control connection](#2-control-connection)
    - [3. Transport selection](#3-transport-selection)
    - [4. Session negotiation](#4-session-negotiation)
    - [5. Video streaming](#5-video-streaming)
    - [Network ports](#network-ports)
- [Test mode](#test-mode)
- [Platform compatibility](#platform-compatibility)
    - [Windows](#windows)
    - [macOS](#macos)
    - [Linux](#linux)
- [Troubleshooting](#troubleshooting)
    - [Connection refused](#connection-refused)
    - [FFmpeg is not executable](#ffmpeg-is-not-executable)
    - [The receiver does not accept the request](#the-receiver-does-not-accept-the-request)
    - [Black screen on Linux](#black-screen-on-linux)
    - [Test mode does not display the test image](#test-mode-does-not-display-the-test-image)
    - [macOS screen capture does not work](#macos-screen-capture-does-not-work)
- [Project structure](#project-structure)
    - [Main components](#main-components)
- [Security and privacy](#security-and-privacy)
- [Current limitations](#current-limitations)
- [Roadmap](#roadmap)
- [Contributing](#contributing)
- [License](#license)
- [Disclaimer](#disclaimer)
- [Author](#author)

---

## Overview

**vCats** is an open-source wireless screen-sharing client written in Java.

It allows users to mirror their computer screen to compatible **ViewBoard / vCast (EShare-compatible) receivers**, without relying on the official sender application.

Simply enter the receiver's PIN or IP address, configure your video settings and start sharing.

Under the hood, vCats handles receiver discovery, connection negotiation, video encoding and streaming through a reconstructed communication protocol.

> [!IMPORTANT]
> vCats is an experimental project. Protocol compatibility may vary depending on the receiver model and firmware version.

## Features

| Feature | Description |
|---|---|
| Receiver discovery | Connect using a 6-character PIN or an IP address |
| Wireless streaming | Stream your desktop over the local network |
| H.264 encoding | Video encoding powered by FFmpeg |
| Multiple transports | Automatic selection between WebSocket and native TCP |
| Graphical interface | Java Swing interface with light and dark themes |
| Command-line support | Control the application through terminal arguments |
| Video configuration | Customize resolution, frame rate and bitrate |
| Test mode | Test the connection without sharing your desktop |
| Live logging | Monitor connection and streaming events |
| Session management | Start and stop sharing with session cleanup |

## Graphical interface

vCats includes a lightweight graphical interface built entirely with **Java Swing**.

No additional UI frameworks are required.

The interface provides:

- Connection configuration.
- Device name customization.
- Manual and invited sharing modes.
- Automatic, WebSocket and TCP transport selection.
- Resolution, FPS and bitrate configuration.
- Advanced FFmpeg settings.
- Test mode.
- Live connection logs.
- Start and Stop controls.
- Light and dark themes.

## Requirements

Before running vCats, make sure the following dependencies are installed.

| Requirement | Version |
|---|---|
| Java JDK | 22 or later |
| Apache Maven | 3.9 or later |
| FFmpeg | Latest available version |
| Network | Sender and receiver on the same local network |

> [!NOTE]
> FFmpeg is required for screen capture and video encoding. It is not bundled with the vCats JAR.

## Installation

### 1. Install FFmpeg

FFmpeg is used to capture the desktop and encode video into H.264.

Choose the command corresponding to your operating system.

**Windows**

```powershell
winget install Gyan.FFmpeg
```

**macOS**

```bash
brew install ffmpeg
```

**Linux (Debian / Ubuntu)**

```bash
sudo apt update
sudo apt install ffmpeg
```

Verify the installation:

```bash
ffmpeg -version
```

Make sure FFmpeg is available through your system `PATH`.

### 2. Clone the repository

Download the source code:

```bash
git clone https://github.com/liukseek/vCats.git
cd vCats
```

### 3. Build the project

Compile the source code and generate the executable JAR:

```bash
mvn clean package
```

The generated JAR will be located at:

```text
target/vcats-1.0.0.jar
```

### 4. Launch vCats

Start the graphical interface:

```bash
java -jar target/vcats-1.0.0.jar
```

The application is now ready to use.

## Usage

vCats supports two operating modes:

- Graphical interface, recommended for most users.
- Command-line interface, intended for advanced users and automation.

### Graphical mode

Run the application without arguments:

```bash
java -jar target/vcats-1.0.0.jar
```

Enter the receiver's PIN or IP address, configure the desired settings and click **Start**.

### Command-line mode

The general syntax is:

```bash
java -jar target/vcats-1.0.0.jar <PIN|IP> [options]
```

**Connect using a receiver PIN:**

```bash
java -jar target/vcats-1.0.0.jar ABC123
```

**Connect using an IP address:**

```bash
java -jar target/vcats-1.0.0.jar 192.168.1.50
```

**Customize resolution and frame rate:**

```bash
java -jar target/vcats-1.0.0.jar 192.168.1.50 --size 1280x720 --fps 24
```

**Test the connection without sharing your desktop:**

```bash
java -jar target/vcats-1.0.0.jar 192.168.1.50 --test
```

Press `Ctrl+C` to stop the session.

## Command-line options

| Option | Default | Description |
|---|---|---|
| `<PIN\|IP>` | Required | Receiver PIN or IPv4 address |
| `--name NAME` | Local hostname | Name displayed on the receiver |
| `--type manual\|invited` | `manual` | Sharing mode |
| `--size WxH` | `1920x1080` | Video resolution |
| `--fps N` | `30` | Frame rate |
| `--bitrate RATE` | `3M` | Video bitrate |
| `--ffmpeg PATH` | `ffmpeg` | Custom FFmpeg executable path |
| `--input "ARGS"` | Default capture | Custom FFmpeg input arguments |
| `--test` | Disabled | Send a test image instead of the desktop |
| `--raw` | Automatic | Force native TCP transport |
| `--ws` | Automatic | Force WebSocket transport |

### Sharing modes

| Mode | Behaviour |
|---|---|
| `manual` | The receiver must accept the sharing request |
| `invited` | Used when the receiver has already requested a sharing session |

### Transport modes

| Mode | Description |
|---|---|
| Automatic | Selects the transport based on receiver availability |
| `--ws` | Forces WebSocket transport |
| `--raw` | Forces native TCP transport |

> [!TIP]
> If automatic transport selection does not work with your receiver, try forcing `--ws` or `--raw`.

## How it works

vCats implements the sender side of the receiver's communication protocol.

The connection process is divided into five stages.

### 1. Receiver discovery

The receiver can be identified through:

- A six-character PIN.
- A manually supplied IP address.

When a PIN is provided, vCats resolves the receiver address using the local network interfaces and probes the control service.

### 2. Control connection

A WebSocket connection is established on port `57407`.

The client introduces itself, retrieves receiver properties and maintains the connection through periodic heartbeat messages.

### 3. Transport selection

vCats checks the available casting transport:

- WebSocket.
- Native TCP.

The transport can be selected automatically or explicitly through command-line options.

### 4. Session negotiation

An RTSP-like exchange negotiates the casting session.

The main operations include:

| Operation | Purpose |
|---|---|
| `OPTIONS` | Maintain the session |
| `SETUP` | Request a streaming session |
| `TEARDOWN` | Terminate the session |

### 5. Video streaming

FFmpeg captures the desktop and encodes it into H.264.

vCats processes the resulting video stream, extracts individual access units and forwards them to the receiver using the appropriate transport framing.

### Network ports

| Purpose | WebSocket | Native TCP |
|---|---:|---:|
| Control | `57407` | `57407` |
| RTSP | `51042` | `51040` |
| Video | `51032` | `51030` |
| Audio channel | `51033` | `51020` |

> [!NOTE]
> The control channel always uses WebSocket, regardless of the selected casting transport.

## Test mode

Not sure whether your receiver is compatible?

Use the built-in test mode:

```bash
java -jar target/vcats-1.0.0.jar 192.168.1.50 --test
```

Instead of capturing your desktop, vCats sends a test image.

This is useful for distinguishing between:

- Receiver connection problems.
- Session negotiation failures.
- Screen capture issues.
- Video streaming problems.

If the test image is displayed correctly on the receiver, the video streaming pipeline is working.

## Platform compatibility

| Operating system | Capture backend | Status |
|---|---|---|
| Windows | `gdigrab` | Supported |
| macOS | `avfoundation` | Supported |
| Linux (X11) | `x11grab` | Experimental |
| Linux (Wayland) | Custom FFmpeg input required | Limited |

### Windows

If FFmpeg was installed after opening your IDE or terminal, restart it to refresh the system `PATH`.

### macOS

macOS requires Screen Recording permission.

Navigate to:

`System Settings → Privacy & Security → Screen & System Audio Recording`

Enable access for the terminal or IDE running vCats.

### Linux

The default screen capture implementation uses X11 / XWayland.

Wayland users may need to provide custom FFmpeg input arguments through `--input`.

## Troubleshooting

### Connection refused

**Possible cause:** The receiver's control service is available, but the selected casting transport cannot connect.

Try forcing WebSocket:

```bash
java -jar target/vcats-1.0.0.jar 192.168.1.50 --ws
```

Or native TCP:

```bash
java -jar target/vcats-1.0.0.jar 192.168.1.50 --raw
```

Also check that screen sharing is enabled on the receiver.

### FFmpeg is not executable

**Possible cause:** FFmpeg is missing or cannot be found.

**Solution:**

- Install FFmpeg.
- Check that it is available in your `PATH`.
- Alternatively, specify its location:

```bash
java -jar target/vcats-1.0.0.jar 192.168.1.50 --ffmpeg "/path/to/ffmpeg"
```

### The receiver does not accept the request

With manual sharing mode, the receiver must explicitly accept the incoming connection.

The client waits up to 60 seconds.

### Black screen on Linux

This can happen when running under Wayland.

Try using an X11 session or configure a compatible custom FFmpeg input.

### Test mode does not display the test image

Make sure you are running vCats from the project root so that the `assets/` directory can be found.

If the image is unavailable, the application falls back to a generated test pattern.

### macOS screen capture does not work

Check that the application launching vCats has the required Screen Recording permission.

Restart the application after changing permissions.

## Project structure

The project is organized into independent packages to keep networking, protocol handling, media processing and user interface components separated.

```text
vCats/
│
├── assets/
│
├── src/
│   ├── main/
│   │   ├── config/
│   │   ├── media/
│   │   ├── net/
│   │   ├── protocol/
│   │   ├── session/
│   │   ├── ui/
│   │   │   ├── theme/
│   │   │   └── widget/
│   │   └── util/
│   │
│   └── test/
│
├── pom.xml
├── LICENSE
└── README.md
```

### Main components

| Package | Responsibility |
|---|---|
| `config` | Application configuration and command-line options |
| `media` | FFmpeg integration and H.264 processing |
| `net` | WebSocket and TCP communication |
| `protocol` | Receiver discovery and protocol implementation |
| `session` | Casting session lifecycle |
| `ui` | Graphical interface |
| `util` | Logging and shared utilities |

## Security and privacy

vCats is designed to work within your local network.

However, there are some important considerations:

- The control channel currently uses unencrypted `ws://`.
- There is no independent authentication mechanism beyond the receiver's sharing acceptance.
- Use vCats only on trusted networks.
- Only connect to receivers you own or are authorized to use.
- Avoid exposing receiver services directly to the public internet.

> [!WARNING]
> The reconstructed protocol is not a security-reviewed implementation. Do not treat vCats as a secure remote-access solution.

## Current limitations

vCats is still an experimental project.

Known limitations include:

- **Sender only:** no receiver implementation is included.
- **No audio streaming:** the audio channel is opened but audio data is not currently transmitted.
- **Protocol compatibility:** the protocol has been reconstructed and may differ between receiver models and firmware versions.
- **Linux support:** Linux capture paths have not been fully tested.
- **GUI persistence:** settings and theme selections are not saved between application runs.
- **Network security:** the control connection does not currently use encryption.

Contributions and testing reports are welcome.

## Roadmap

The following areas are potential directions for future development.

- [ ] Improve compatibility across receiver models.
- [ ] Expand Linux and Wayland support.
- [ ] Add audio streaming.
- [ ] Improve connection diagnostics.
- [ ] Persist user preferences.
- [ ] Provide packaged executables for Windows, macOS and Linux.
- [ ] Expand automated protocol and integration tests.

> [!NOTE]
> Roadmap items are development goals, not promises of an upcoming release.

## Contributing

Contributions are welcome.

If you want to improve vCats, you can:

1. Fork the repository.
2. Create a feature branch.
3. Implement your changes.
4. Test your implementation.
5. Submit a Pull Request.

For bugs, compatibility reports or feature suggestions, open an [Issue](https://github.com/liukseek/vCats/issues).

When reporting a receiver compatibility issue, include:

- Receiver model.
- Firmware version, if available.
- Operating system.
- Connection method (PIN or IP).
- Selected transport.
- Relevant application logs.

Please do not include passwords, private network credentials or other sensitive information in public reports.

## License

vCats is released under the **MIT License**.

You are free to use, modify and distribute the software according to the terms of the license.

See the [LICENSE](LICENSE) file for more information.

## Disclaimer

vCats is an independent, community-developed open-source project.

It is not affiliated with, endorsed by or officially associated with ViewSonic, ViewBoard, vCast or EShare.

The communication protocol was reconstructed through observation and testing of the `vCastSender` Chrome extension (version 3.2.1) and a local receiver.

All trademarks and product names belong to their respective owners.

## Author

**Developed by [liukseek](https://github.com/liukseek), [zimip](https://github.com/zimip) and [vladislavkirilovic](https://github.com/vladislavkirilovic)**

<p align="center">
  <a href="https://github.com/liukseek/vCats">
    <img src="https://img.shields.io/badge/Explore%20the%20project-222222?style=for-the-badge&logo=github&logoColor=white" alt="Explore vCats">
  </a>
  <a href="https://github.com/liukseek/vCats/issues">
    <img src="https://img.shields.io/badge/Report%20an%20issue-BE3A34?style=for-the-badge&logo=github&logoColor=white" alt="Report an issue">
  </a>
</p>

<p align="center">
  <sub>Developed with Java.</sub>
</p>
