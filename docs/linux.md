# Linux

## What you need

- **JDK 22 or later.** Many distributions ship an older one. Install a current
  Temurin build from adoptium.net or use SDKMAN, then check `java -version`.
- **ffmpeg:** `sudo apt install ffmpeg` on Debian and Ubuntu. On Fedora use the ffmpeg
  from RPM Fusion.
- **Maven**, only if you build from source: `sudo apt install maven`.

## Which session are you in?

```bash
echo $XDG_SESSION_TYPE
```

It prints `x11` or `wayland`. vCats chooses by itself.

### X11

Screen capture uses ffmpeg's `x11grab` and needs nothing else. If the picture is
black, check that `DISPLAY` is set.

If your desktop starts on Wayland and you would rather use X11, choose the Xorg
session in the login screen (the gear icon), for example "GNOME on Xorg".

### Wayland

The screen can only be captured through the desktop portal. vCats talks to it
directly, and the system shows a "share your screen" window each time you start. Install:

```bash
sudo apt install libglib2.0-0 libgstreamer1.0-0 gstreamer1.0-pipewire \
  gstreamer1.0-plugins-base gstreamer1.0-plugins-good xdg-desktop-portal
```

plus the portal backend for your desktop: `xdg-desktop-portal-gnome`,
`xdg-desktop-portal-kde` or `xdg-desktop-portal-wlr`. If something is missing, the log
says what to install. Wayland capture inside a virtual machine often does not work
well; use an X11 session there.

## Audio

vCats records the monitor of the default output through ffmpeg's `pulse` input. This
works with PulseAudio and with PipeWire when `pipewire-pulse` is installed.

```bash
sudo apt install pipewire-pulse pulseaudio-utils
pactl list short sources
```

The second command must show a name that ends in `.monitor`. If it does not, there is
no output device to capture: in a virtual machine add a sound device in its settings.
Choose a source by hand with `--audio-device NAME`.

If ffmpeg stops at once, the log lines that start with `audio capture:` carry its message.

## Virtual machines

The VM shows its own desktop, not the host's. Use bridged networking so the
receiver can be reached, give the VM a sound device if you want audio, and prefer an X11
session for the video. Use the receiver's IP address rather than a PIN.
