package io.github.vcats.audio;

import io.github.vcats.config.Options;
import io.github.vcats.util.AppPaths;
import io.github.vcats.util.Log;
import io.github.vcats.util.Processes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class AudioSource {
    private static final long LIST_TIMEOUT = 8;

    private static final String MAC_HELPER = "native/macos/vcats-audio";

    private static final Pattern WINDOWS_LOOPBACK = Pattern.compile(
            "(?i)stereo\\s*mix|mix\\s*stereo|stereomix|missaggio|mixage|mezcla"
                    + "|what\\s*u\\s*hear|loopback|cable\\s*output"
                    + "|virtual-audio-capturer|voicemeeter|vb-audio"
    );

    private static final Pattern MAC_LOOPBACK = Pattern.compile(
            "(?i)blackhole|soundflower|loopback|vb-cable|ishowu"
                    + "|multi-output|aggregate"
    );

    private static final Pattern QUOTED = Pattern.compile("\"([^\"]+)\"");
    private static final Pattern MAC_ENTRY = Pattern.compile("\\[(\\d+)]\\s+(.+)$");

    private AudioSource() {
    }

    private static String os() {
        return System.getProperty("os.name").toLowerCase();
    }

    /**
     * Pipelines to try in order. On Linux a plainer ffmpeg command follows
     * the normal one, because sound servers differ in what they accept.
     */
    static List<List<List<String>>> candidates(Options o) throws IOException {
        List<List<List<String>>> all = new ArrayList<>();
        all.add(pipeline(o));

        if (!o.test && !os().contains("win") && !os().contains("mac")) {
            String device = o.audioDevice != null ? o.audioDevice : linuxMonitor();

            all.add(List.of(pulse(o, device, true)));

            if (!device.equals("@DEFAULT_MONITOR@") && o.audioDevice == null) {
                all.add(List.of(pulse(o, "@DEFAULT_MONITOR@", true)));
            }
        }

        return all;
    }

    /** One command, or a pipeline (capture helper piped into ffmpeg). */
    static List<List<String>> pipeline(Options o) throws IOException {
        if (o.audioDevice == null && !o.test && os().contains("win")) {
            try {
                return wasapiLoopback(o);

            } catch (IOException e) {
                Log.info("WASAPI loopback unavailable (" + e.getMessage()
                        + "), looking for a DirectShow device");
            }
        }

        return List.of(command(o));
    }

    private static List<List<String>> wasapiLoopback(Options o)
            throws IOException {

        Path helper = LoopbackHelper.executable();
        LoopbackHelper.Format format = LoopbackHelper.query(helper);

        Log.info("audio source: system output (WASAPI loopback, "
                + format.rate() + " Hz, " + format.channels() + " ch)");

        return List.of(
                List.of(helper.toString()),
                ffmpeg(
                        o,
                        "-f", format.ffmpegFormat(),
                        "-ar", "" + format.rate(),
                        "-ac", "" + format.channels(),
                        "-i", "pipe:0"
                )
        );
    }

    static List<String> command(Options o) throws IOException {
        if (o.audioDevice != null) {
            return fromDevice(o, o.audioDevice);
        }

        if (o.test) {
            Log.info("audio source: generated test tone");
            return testTone(o);
        }

        String os = os();

        if (os.contains("mac")) {
            return macOs(o);
        }

        if (os.contains("win")) {
            return windows(o);
        }

        return linux(o);
    }

    private static List<String> ffmpeg(Options o, String... inputArguments) {
        List<String> c = new ArrayList<>(List.of(
                o.ffmpeg,
                "-hide_banner",
                "-loglevel", "error"
        ));

        c.addAll(List.of(inputArguments));

        // Live devices deliver audio in irregular bursts. Without this the
        // gaps and the clock drift are written straight to the output as
        // clicks and crackles. aresample pads gaps with silence and nudges
        // the stream by a few samples to keep a steady 48 kHz clock.
        if (!List.of(inputArguments).contains("-af")) {
            c.addAll(List.of("-af", "aresample=async=1000:first_pts=0"));
        }

        AudioFormat format = o.audioFormat;

        c.addAll(List.of("-flush_packets", "1", "-vn"));

        if (format.adts) {
            c.addAll(List.of("-c:a", "aac", "-b:a", "128k"));
        }

        c.addAll(List.of(
                "-ar", "" + format.sampleRate,
                "-ac", "" + format.channels,
                "-f", format.adts ? "adts" : "s16le",
                "pipe:1"
        ));

        return c;
    }

    private static List<String> testTone(Options o) {
        return ffmpeg(
                o,
                "-re",
                "-f", "lavfi",
                "-i", "sine=frequency=440:sample_rate=" + o.audioFormat.sampleRate,
                "-af", "volume=3.0"
        );
    }

    private static List<String> fromDevice(Options o, String device) {
        String os = os();

        Log.info("audio source: " + device);

        if (os.contains("mac")) {
            return ffmpeg(
                    o,
                    "-f", "avfoundation",
                    "-use_wallclock_as_timestamps", "1",
                    "-i", ":" + device
            );
        }

        if (os.contains("win")) {
            return ffmpeg(
                    o,
                    "-f", "dshow",
                    "-use_wallclock_as_timestamps", "1",
                    "-audio_buffer_size", "100",
                    "-i", "audio=" + device
            );
        }

        return pulse(o, device, false);
    }

    /**
     * PulseAudio/PipeWire input. The minimal variant leaves out the tuning
     * options, in case a sound server rejects them.
     */
    private static List<String> pulse(Options o, String device, boolean minimal) {
        if (minimal) {
            return ffmpeg(o, "-f", "pulse", "-i", device);
        }

        return ffmpeg(
                o,
                "-f", "pulse",
                "-use_wallclock_as_timestamps", "1",
                "-fragment_size", "" + AudioFormat.PCM.frameBytes(),
                "-i", device
        );
    }

    private static List<String> windows(Options o) throws IOException {
        String device = windowsLoopbackDevice(o.ffmpeg);

        if (device == null) {
            throw new IOException(
                    "no system audio capture device found. "
                            + "Enable \"Stereo Mix\" in Sound settings "
                            + "(Recording tab, show disabled devices) or install "
                            + "a virtual audio cable, then run again "
                            + "(use --audio-device NAME to choose a device)"
            );
        }

        return fromDevice(o, device);
    }

    private static List<String> linux(Options o) throws IOException {
        return fromDevice(o, linuxMonitor());
    }

    private static List<String> macOs(Options o) throws IOException {
        Path helper = AppPaths.find(MAC_HELPER);

        if (helper != null && Files.isExecutable(helper)) {
            Log.info("audio source: ScreenCaptureKit helper " + helper);
            return List.of(helper.toAbsolutePath().toString());
        }

        String index = macLoopbackIndex(o.ffmpeg);

        if (index == null) {
            throw new IOException(
                    "no system audio capture available. "
                            + "Build the ScreenCaptureKit helper "
                            + "(see the README) or install a loopback device "
                            + "such as BlackHole "
                            + "(use --audio-device INDEX to choose a device)"
            );
        }

        return fromDevice(o, index);
    }

    private static final String LINUX_AUDIO_HINT =
            "no audio output to capture (no PulseAudio/PipeWire monitor "
                    + "source). In a virtual machine add a sound device. On "
                    + "Debian/Ubuntu install: sudo apt install pipewire-pulse "
                    + "pulseaudio-utils. Check with: pactl list short sources "
                    + "(use --audio-device NAME to choose a source)";

    private static String linuxMonitor() throws IOException {
        String defaultSink = null;
        String sources;

        try {
            Processes.Result sink = Processes.run(
                    List.of("pactl", "get-default-sink"),
                    3
            );

            if (sink.exitCode() == 0) {
                defaultSink = sink.output().trim();
            }

            Processes.Result list = Processes.run(
                    List.of("pactl", "list", "short", "sources"),
                    3
            );

            if (list.exitCode() != 0) {
                throw new IOException(LINUX_AUDIO_HINT);
            }

            sources = list.output();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted");

        } catch (IOException e) {
            if (e.getMessage() != null
                    && e.getMessage().startsWith("no audio output")) {
                throw e;
            }

            // pactl is not installed: let ffmpeg ask the sound server itself.
            Log.info("pactl not found, using the default monitor source");
            return "@DEFAULT_MONITOR@";
        }

        String monitor = pickMonitor(sources, defaultSink);

        if (monitor == null) {
            throw new IOException(LINUX_AUDIO_HINT);
        }

        return monitor;
    }

    /**
     * Picks the monitor source from the output of "pactl list short sources":
     * the one of the default sink if present, otherwise the first monitor.
     */
    static String pickMonitor(String sources, String defaultSink) {
        String first = null;

        for (String line : sources.split("\\R")) {
            String[] columns = line.split("\\s+");

            if (columns.length < 2 || !columns[1].endsWith(".monitor")) {
                continue;
            }

            if (defaultSink != null && !defaultSink.isEmpty()
                    && columns[1].equals(defaultSink + ".monitor")) {
                return columns[1];
            }

            if (first == null) {
                first = columns[1];
            }
        }

        return first;
    }

    private static String windowsLoopbackDevice(String ffmpeg) {
        try {
            Processes.Result result = Processes.run(
                    List.of(
                            ffmpeg,
                            "-hide_banner",
                            "-list_devices", "true",
                            "-f", "dshow",
                            "-i", "dummy"
                    ),
                    LIST_TIMEOUT
            );

            for (String name : dshowAudioDevices(result.output())) {
                if (WINDOWS_LOOPBACK.matcher(name).find()) {
                    return name;
                }
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

        } catch (IOException e) {
            Log.info("could not list audio devices: " + e.getMessage());
        }

        return null;
    }

    static List<String> dshowAudioDevices(String output) {
        List<String> devices = new ArrayList<>();
        boolean audioSection = false;

        for (String line : output.split("\\R")) {
            if (line.contains("DirectShow audio devices")) {
                audioSection = true;
                continue;
            }

            if (line.contains("DirectShow video devices")) {
                audioSection = false;
                continue;
            }

            if (line.contains("Alternative name")) {
                continue;
            }

            Matcher matcher = QUOTED.matcher(line);

            if (!matcher.find()) {
                continue;
            }

            boolean tagged = line.contains("(audio)");
            boolean video = line.contains("(video)");

            if (tagged || (audioSection && !video)) {
                devices.add(matcher.group(1));
            }
        }

        return devices;
    }

    private static String macLoopbackIndex(String ffmpeg) {
        try {
            Processes.Result result = Processes.run(
                    List.of(
                            ffmpeg,
                            "-hide_banner",
                            "-f", "avfoundation",
                            "-list_devices", "true",
                            "-i", ""
                    ),
                    LIST_TIMEOUT
            );

            boolean audioSection = false;

            for (String line : result.output().split("\\R")) {
                if (line.contains("AVFoundation audio devices")) {
                    audioSection = true;
                    continue;
                }

                if (line.contains("AVFoundation video devices")) {
                    audioSection = false;
                    continue;
                }

                if (!audioSection) {
                    continue;
                }

                Matcher matcher = MAC_ENTRY.matcher(line.trim());

                if (matcher.find()
                        && MAC_LOOPBACK.matcher(matcher.group(2)).find()) {
                    return matcher.group(1);
                }
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

        } catch (IOException e) {
            Log.info("could not list audio devices: " + e.getMessage());
        }

        return null;
    }
}
