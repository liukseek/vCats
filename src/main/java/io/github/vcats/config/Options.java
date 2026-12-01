
package io.github.vcats.config;

import io.github.vcats.audio.AudioFormat;

import java.net.InetAddress;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Options {

    private static final Pattern SIZE_PATTERN =
            Pattern.compile("(\\d+)\\s*[xX]\\s*(\\d+)");

    public String target;
    public String name = hostName();
    public String type = "manual";
    public String ffmpeg = "ffmpeg";
    public String input;
    public String bitrate = "6M";
    public String transport = "auto";
    public String audioDevice;

    public int width = 1920;
    public int height = 1080;
    public int fps = 30;

    public AudioFormat audioFormat = AudioFormat.PCM24;

    public boolean test;
    public boolean audio;
    public boolean audioCycle;

    public Options() {
    }

    public static Options parse(String[] args) {
        Options options = new Options();

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];

            switch (arg) {
                case "--name":
                    options.name = checkName(requireValue(args, ++i, arg));
                    break;

                case "--type":
                    options.type = checkType(requireValue(args, ++i, arg));
                    break;

                case "--ffmpeg":
                    options.ffmpeg = requireValue(args, ++i, arg);
                    break;

                case "--input":
                    options.input = requireValue(args, ++i, arg);
                    break;

                case "--bitrate":
                    options.bitrate = requireValue(args, ++i, arg);
                    Bitrate.parseKbps(options.bitrate);
                    break;

                case "--fps":
                    options.fps = parseFps(requireValue(args, ++i, arg));
                    break;

                case "--size":
                    parseSize(options, requireValue(args, ++i, arg));
                    break;

                case "--audio":
                    options.audio = true;
                    break;

                case "--audio-device":
                    options.audioDevice = requireValue(args, ++i, arg);
                    options.audio = true;
                    break;

                case "--audio-format":
                    options.audioFormat = AudioFormat.parse(
                            requireValue(args, ++i, arg)
                    );
                    options.audio = true;
                    break;

                case "--audio-cycle":
                    options.audioCycle = true;
                    options.audio = true;
                    break;

                case "--test":
                    options.test = true;
                    break;

                case "--raw":
                    options.transport = "raw";
                    break;

                case "--ws":
                    options.transport = "ws";
                    break;

                default:
                    if (arg.startsWith("--")) {
                        throw new IllegalArgumentException(
                                "Unknown option: " + arg
                        );
                    }

                    if (options.target == null) {
                        options.target = arg;
                    } else {
                        throw new IllegalArgumentException(
                                "Multiple targets specified: " + arg
                        );
                    }
            }
        }

        if (options.target == null || options.target.isBlank()) {
            throw new IllegalArgumentException(
                    "usage: java io.github.vcats.Main <PIN|IP> [options]"
            );
        }

        return options;
    }

    /** A copy that sends a test tone in the given audio format. */
    public Options toneTrial(AudioFormat format) {
        Options copy = new Options();
        copy.target = target;
        copy.name = name;
        copy.type = type;
        copy.ffmpeg = ffmpeg;
        copy.input = input;
        copy.bitrate = bitrate;
        copy.transport = transport;
        copy.audioDevice = null;
        copy.width = width;
        copy.height = height;
        copy.fps = fps;
        copy.test = true;
        copy.audio = true;
        copy.audioFormat = format;
        return copy;
    }

    private static final java.util.Set<String> VALUE_OPTIONS = java.util.Set.of(
            "--name", "--type", "--ffmpeg", "--input", "--bitrate", "--fps",
            "--size", "--audio-device", "--audio-format"
    );

    /** True for options that are followed by a value. */
    public static boolean takesValue(String arg) {
        return VALUE_OPTIONS.contains(arg);
    }

    public static String checkType(String type) {
        if (!type.equals("manual") && !type.equals("invited")) {
            throw new IllegalArgumentException(
                    "Unknown share type: " + type
                            + ". Use manual or invited"
            );
        }

        return type;
    }

    /** The name goes into protocol headers, so control characters are out. */
    public static String checkName(String name) {
        for (int i = 0; i < name.length(); i++) {
            if (Character.isISOControl(name.charAt(i))) {
                throw new IllegalArgumentException(
                        "The device name cannot contain control characters"
                );
            }
        }

        return name;
    }

    private static String requireValue(
            String[] args,
            int index,
            String option
    ) {
        if (index >= args.length || args[index].startsWith("--")) {
            throw new IllegalArgumentException(
                    "Missing value for " + option
            );
        }

        String value = args[index];

        if (value.isBlank()) {
            throw new IllegalArgumentException(
                    "Empty value for " + option
            );
        }

        return value;
    }

    private static int parseFps(String value) {
        try {
            int fps = Integer.parseInt(value);

            if (fps < 1 || fps > 60) {
                throw new IllegalArgumentException(
                        "FPS must be between 1 and 60"
                );
            }

            return fps;

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid FPS value: " + value,
                    e
            );
        }
    }

    private static void parseSize(Options options, String value) {
        Matcher matcher = SIZE_PATTERN.matcher(value);

        if (!matcher.matches()) {
            throw new IllegalArgumentException(
                    "Invalid resolution: " + value
                            + ". Expected WIDTHxHEIGHT"
            );
        }

        try {
            int width = Integer.parseInt(matcher.group(1));
            int height = Integer.parseInt(matcher.group(2));

            if (width < 1 || height < 1) {
                throw new IllegalArgumentException(
                        "Resolution dimensions must be positive"
                );
            }

            options.width = width;
            options.height = height;

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid resolution: " + value,
                    e
            );
        }
    }

    private static String hostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "java-client";
        }
    }
}
