package io.github.vcats.util;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Minimal logger with levels. Messages at INFO look exactly as before
 * ("[vcast] text"); the other levels add the level name after the prefix.
 * The threshold is INFO unless the system property {@code vcats.log} (or the
 * environment variable {@code VCATS_LOG}) is debug, info, warn or error.
 */
public final class Log {

    public enum Level { DEBUG, INFO, WARN, ERROR }

    private static final CopyOnWriteArrayList<Consumer<String>> listeners =
            new CopyOnWriteArrayList<>();

    private static volatile Level threshold = initialLevel();

    private Log() {
    }

    private static Level initialLevel() {
        String value = System.getProperty("vcats.log");

        if (value == null) {
            value = System.getenv("VCATS_LOG");
        }

        return parse(value);
    }

    static Level parse(String value) {
        if (value != null) {
            try {
                return Level.valueOf(value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
            }
        }

        return Level.INFO;
    }

    public static void setLevel(Level level) {
        threshold = Objects.requireNonNull(level);
    }

    public static Level level() {
        return threshold;
    }

    public static void debug(String message) {
        log(Level.DEBUG, message);
    }

    public static void info(String message) {
        log(Level.INFO, message);
    }

    public static void warn(String message) {
        log(Level.WARN, message);
    }

    public static void error(String message) {
        log(Level.ERROR, message);
    }

    static String format(Level level, String message) {
        String text = String.valueOf(message);

        return level == Level.INFO
                ? "[vcast] " + text
                : "[vcast] " + level + " " + text;
    }

    private static void log(Level level, String message) {
        if (level.compareTo(threshold) < 0) {
            return;
        }

        String line = format(level, message);

        System.out.println(line);

        for (Consumer<String> listener : listeners) {
            try {
                listener.accept(line);
            } catch (RuntimeException e) {
                System.err.println(
                        "[vcast] Log listener error: " + e
                );
            }
        }
    }

    public static void addListener(Consumer<String> listener) {
        Objects.requireNonNull(listener, "listener cannot be null");
        listeners.addIfAbsent(listener);
    }

    public static void removeListener(Consumer<String> listener) {
        if (listener != null) {
            listeners.remove(listener);
        }
    }
}
