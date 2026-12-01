# Changelog

All notable changes are listed here, newest first.

## [Unreleased]

### Added
- A log with levels (`debug`, `info`, `warn`, `error`), set with `-Dvcats.log` or `VCATS_LOG`.
- Notes on the protocol, platform guides, `CONTRIBUTING.md`, `SECURITY.md` and this file.

### Fixed
- `--help` given as the value of another option, for example `--name --help`, no longer prints the help text.
- The status no longer shows "casting" after the receiver has refused the share.

## [1.1.0] - 2026-12-01

### Added
- Screen capture on Linux with Wayland, through the desktop portal and PipeWire, written in Java.
- macOS: the Screen Recording permission is checked and requested, and the settings pane opens when it is missing.
- Audio is sent by default as raw 24 kHz mono PCM over TCP to port 25123 of the receiver (`pcm24`).
- `--audio-format` (`pcm24`, `pcm`, `pcm44`, `mono`, `aac`) and `--audio-cycle`, which plays a test tone in every format.
- Windows: system audio through WASAPI loopback, with no Stereo Mix or virtual cable.
- Linux: the monitor source is chosen from `pactl`, plainer capture commands are tried if the first fails, and the capture programs' messages appear in the log.
- The audio connection reconnects once if the receiver drops it.

### Changed
- The package is now `io.github.vcats` and the sources follow the standard Maven layout; the group id matches.
- The frame rate is capped at the requested value (macOS delivered about 130 frames per second).
- Stop and closing the window no longer freeze the interface.

### Fixed
- ffmpeg's `-thread_queue_size` is no longer used: current ffmpeg rejects it on an input (exit code -22, 234 on Linux).
- Several shutdown races in the session and the connections.
- `--type` and the device name are validated, and bad arguments exit with code 2.

## [1.0.0] - 2026-11-18

First release: PIN or IP discovery, the control channel, the WebSocket and plain TCP transports,
screen capture and H.264 encoding with ffmpeg, optional audio, a test mode and a Swing window.
