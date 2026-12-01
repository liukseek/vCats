# Security

## Supported versions

Only the latest release receives fixes.

## Reporting a problem

Please do not open a public issue for a security problem. Use GitHub's "Report a
vulnerability" button on the Security tab of the repository, or write to the
maintainer privately. Say which version you ran, on which system, and how to
reproduce the problem.

## What to know when using vCats

- **No encryption or authentication.** The control channel uses plain `ws://`, the
  video and audio channels are plain TCP or WebSocket, and the only protection is the
  receiver accepting the share. Anyone on the same network can see this traffic.
  Use it only on networks you trust.
- **Use it only with receivers you are allowed to use.** The raw audio port (25123)
  accepts data from any device on the network that can reach it.
- **`--input` runs what you give it.** The text is split into arguments for ffmpeg and
  no shell is involved, but ffmpeg can read and write files and open network inputs.
  Do not pass it text from an untrusted source.
- **Helper programs.** On Windows, vCats compiles `src/main/native/windows/vcats-loopback.cs`
  with the `csc.exe` that ships with Windows and keeps the result in a `vcats-1` folder
  inside the temporary directory, named after a hash of the source. On macOS a helper you
  build yourself is looked up in the working directory and next to the JAR. Keep
  those folders writable only by you.
- **Native access.** The JAR enables `java.lang.foreign` for the macOS permission check
  and the Wayland capture. It loads only the system libraries named in the code.
