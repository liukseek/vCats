# Protocol notes

How vCats talks to a ViewBoard (EShare) receiver. None of this is official
documentation: it was reconstructed from the client code and from what a real
board answered. Everything marked **observed** was seen on one ViewBoard
(device name `DESKTOP_343`, native TCP transport); other models and firmware
versions may differ.

## Overview

A share uses four connections to the receiver:

| Purpose | WebSocket transport | Native TCP transport |
| --- | --- | --- |
| Control (join, heartbeat, events) | 57407 | 57407 |
| RTSP-like requests (OPTIONS, SETUP, TEARDOWN) | 51042 | 51040 |
| Video | 51032 | 51030 |
| Audio (EShare channel) | 51033 | 51020 |

The control channel is always a WebSocket on 57407. For the other three,
vCats picks the WebSocket ports when all three accept a connection, then the
TCP ports, and otherwise falls back to WebSocket (`--ws` and `--raw` force one).
The board used for testing only offered the TCP ports.

**Observed:** the board also accepts plain TCP on port **25123**, which plays
raw PCM audio (see [Audio](#audio)).

## Finding the receiver

The target is an IPv4 address or a 6-character PIN. A PIN is turned into an
address like this (`PinResolver`):

1. Read the PIN as a base-32 number using the alphabet
   `0-9 A-Z a-z` (case-insensitive), most significant character first: `n`.
2. Swap two digits: with `i = n % 1000 / 100` and `s = n % 10000 / 1000`,
   `n = (n / 10000) * 10000 + i * 1000 + s * 100 + n % 100`.
3. `c = 1073741823 - n`, `a = c % 2^24`.
4. The address is `<first octet>.<a / 65536>.<a % 65536 / 256>.<a % 256>`.

The first octet is not in the PIN. vCats tries the first octet of every local
IPv4 address (ignoring `100.115.92.x`) and keeps the candidate that accepts a
WebSocket on the control port 57407.

## Control channel (WebSocket, port 57407)

Text messages, fields separated by `\r\n`. `<name>` is the device name.

| Direction | Message |
| --- | --- |
| client → board | `/Connected\r\n<name>\r\n17\r\n` (17 is the device type) |
| client → board | `/GetServerProperty\r\n<name>\r\n` |
| client → board | `/HeartBeat\r\n<name>\r\n` every 3 seconds |
| client → board | `/Disconnect\r\n<name>\r\n` when leaving |
| board → client | `success` after joining |
| board → client | `heartBeat...` as the heartbeat reply |
| board → client | URL-encoded `key=value&key=value`: `server_name`, `server_feature`, `server_broadcast` |
| board → client | events: `startMirror`, `stopMirror`, `disconnect` |

If a heartbeat gets no reply within 2 seconds, the connection is treated as
lost. In `server_feature`, bits 9 and 14 both set mean the receiver is in
moderator mode. `startMirror` asks the client to start sharing (the "invited"
type); `stopMirror` and `disconnect` end the session.

## RTSP-like channel

Requests look like RTSP/1.0 and always carry `User-Agent: EShare (EShare 1.0)`
and `DeviceName: <name>`, with `CSeq` counting up from 0. The same text
format is used over TCP and over WebSocket binary messages.

- `OPTIONS rtsp://<host> RTSP/1.0` with `rotation: 0` and `Content-Length: 0`,
  sent once a second as a keep-alive.
- `SETUP rtsp://<host> RTSP/1.0` with `x-screencast-type: manual` or
  `invited` and a binary property list (`bplist00`) as the body, which
  declares one stream of type 110 (the property list is a fixed capture,
  see `Protocol.STREAM_PLIST`).
- `TEARDOWN rtsp://<host> RTSP/1.0` with the same property list, on exit.

Replies are framed by `Content-Length` (`RtspFramer`).

With the `manual` type the user has to accept on the board, and the client
code expects `x-command-header: allowed` or `x-command-header: refused`
(`403 Forbidden`) in a reply. vCats waits up to 60 seconds. This comes from
the client code and its tests; the board used for testing accepted through
the `SETUP` reply instead (below).

**Observed** replies:

- `SETUP` answered with a `bplist00` body that names the video `dataPort`
  (51030). On the TCP transport, that body means the share was accepted.
- On the TCP transport the share was accepted without any extra message.

- `OPTIONS` answered with `200 OK`, a `Video-Audio: <a>-<b>` header that
  grows while data arrives, and a JSON body such as
  `{"Framerate":"24","casting_win_height":"1080","casting_win_width":"1920","Castnum":"1","feature":"1","exclusive_screen":"0"}`.

## Packet header

Video and audio packets sent on the EShare channels start with a 128-byte
header, little-endian, followed by the payload as a second message:

| Offset | Size | Content |
| --- | --- | --- |
| 0 | 4 | payload length |
| 4 | 2 | type: `256` H.264 configuration, `257` video, `258` audio |
| 6 | 4 | zero |
| 10 | 4 | fraction of the current second, `(ms % 1000) / 1000 * 2^32` |
| 14 | 4 | seconds since the Unix epoch |
| 18 | 110 | zero |

## Video

H.264 in Annex B format, sent on the video channel:

- The encoder runs Baseline profile with `zerolatency`, no B-frames, one access
  unit delimiter per frame, repeated headers and a key frame every 2 seconds.
- The stream is cut at the access unit delimiters. For each access unit,
  everything before the first slice (delimiter, SEI, SPS, PPS) is dropped and
  the rest is sent as type `257`.
- When the SPS and PPS are seen or change, they are sent together as type `256`
  before the next frame.

**Observed:** the board reports `"Framerate":"24"`. A source that delivers
many more frames than asked for (macOS captures arrived at about 130 frames
per second) must be limited, otherwise the board cannot keep up.

## Audio

Two ways to send audio were tried:

1. **EShare audio channel** (port 51020 or 51033): the same 128-byte header
   with type `258`, then 20 ms of PCM, 48 kHz stereo, signed 16-bit. The board
   accepted the connection but **no sound was heard** with this format.
2. **Raw TCP, port 25123 (observed, works):** no header at all, just PCM
   samples written to the socket: **24 kHz, mono, signed 16-bit
   little-endian**, in packets of 20 ms (480 samples, 960 bytes) at real-time
   pace. The board plays them; it sends nothing back.

vCats uses the second way by default (`--audio-format pcm24`). The other
formats (`pcm`, `pcm44`, `mono`, `aac`) go on the EShare audio channel, and
`--audio-cycle` plays a test tone in each so another receiver can be probed.

The 128-byte header and the audio type come from the client code and have not
been confirmed against the receiver's own documentation.

## What is not known

- What the `Video-Audio` counters mean exactly.
- Whether other models or firmware versions use another audio port or format.
- Whether the EShare audio channel is meant for a different codec.
- The meaning of the fields in the `SETUP` property list.
