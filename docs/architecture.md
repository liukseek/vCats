# Architecture

How the parts fit together. For what goes over the network, see [protocol.md](protocol.md).

## Overview

```text
Main / ControlWindow
        |
   CastRunner            phases: resolving, connecting, waiting, casting, stopped
        |
   PinResolver           PIN or IP -> address
   Transport.choose      WebSocket or plain TCP
        |
   CastSession ---------------------------------------------+
     |        |                    |                        |
ControlClient EShareClient     Ffmpeg.start            AudioCapture
 (57407)      RTSP + video     capture + H.264         AudioSource -> AudioPump
              + audio channels      |                        |
                   ^           VideoPump                     v
                   |           AuSplitter, H264        audio output
                   +---- sendVideo ----+        raw TCP (ReconnectingSender)
                   +---- sendAudio (EShare audio channel, other formats)
```

## Parts

- **`Main`, `ui/ControlWindow`**: the command line and the Swing window. Both build an
  `Options` object and start a `CastRunner`.
- **`config/Options`**: every setting, with the command-line parser and the checks for values.
- **`session/CastRunner`** runs one share from start to end and reports the phase.
  **`CastSession`** owns the connections and processes of one share and closes them all
  in `shutdown()`. `hasEnded()` tells whether it is over.
- **`protocol/ControlClient`**: the WebSocket on 57407, with the heartbeat and the
  events from the receiver. **`EShareClient`**: the RTSP-like channel (`OPTIONS`,
  `SETUP`, `TEARDOWN`) and the video and audio channels. **`PinResolver`**: PIN to address.
- **`net/`**: `Channel` is the small interface both transports implement.
  `WebSocketChannel` and `TcpChannel` carry the data, `RtspFramer` cuts replies by
  `Content-Length`, `Transport` knows the ports and picks the transport, and
  `ReconnectingSender` reopens a dropped connection once.
- **`media/`**: `Ffmpeg` builds the capture and encoding command and starts it (with
  `WaylandCapture` first on Wayland). `VideoPump` reads the H.264 stream, `AuSplitter`
  cuts it into access units and `H264` finds the NAL units.
- **`audio/`**: `AudioSource` chooses the command for each system, `AudioCapture` runs it
  (and retries plainer commands on Linux), `AudioPump` cuts the PCM into 20 ms packets
  (or AAC frames), `AudioFormat` lists the formats, and `LoopbackHelper` builds the
  Windows program.
- **`util/`**: `Log` (levels and listeners), `Processes` (run a command and wait),
  `AppPaths` (find files next to the program), `MacPermissions` (Screen Recording).

## Threads

| Thread | Role |
| --- | --- |
| `vcast-session` | Runs the share from the window |
| `tcp-<port>` or the WebSocket listener | Reads replies from the receiver |
| `vcast-heartbeat` | Control channel heartbeat |
| `eshare-options` | `OPTIONS` keep-alive, once a second |
| `vcast-pump` | Reads the encoded video and sends it |
| `vcast-audio` | Reads PCM and sends it |
| `audio-stderr` | Shows the messages of the capture programs in the log |

## Why separate programs

Capturing the screen and the sound differs a lot between systems, so the parts that
depend on the system are kept apart: ffmpeg for the screen, small helper programs
(`src/main/native/`) for Windows and macOS audio, and `java.lang.foreign` for the macOS
permission check and the Wayland portal. The rest of the Java code does not know which
system it runs on.
