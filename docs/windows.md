# Windows

## What you need

```powershell
winget install Gyan.FFmpeg
```

and **JDK 22 or later** (a current Temurin build works). Restart the terminal or IDE
after installing ffmpeg so it sees the new `PATH`, then check `ffmpeg -version` and
`java -version`.

## Video

Capture uses ffmpeg's `gdigrab` on the whole desktop, with the mouse pointer. It needs no
permission.

## Audio

vCats records what the computer is playing with WASAPI loopback of the default output.
There is nothing to install and no need for Stereo Mix or a virtual cable.

How it works: on the first use vCats compiles a small C# program
(`src/main/native/windows/vcats-loopback.cs`) with the `csc.exe` that ships with
Windows (.NET Framework 4), and keeps it in the `vcats-1` folder of the temporary
directory. The next runs reuse it, and it is rebuilt when the source changes. The program
sends the default output to ffmpeg and fills the gaps with silence while nothing plays,
so the stream keeps a steady clock.

If the helper cannot be built or started, the log says why and vCats looks for a
DirectShow device such as "Stereo Mix". You can also choose a device by hand:

```powershell
ffmpeg -list_devices true -f dshow -i dummy
java -jar vcats-1.1.0.jar <PIN|IP> --audio-device "Stereo Mix (Realtek Audio)"
```

If you change the default output device during a share, the audio may go silent. Stop
and start the share again.
