package io.github.vcats.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogTest {

    private final Log.Level original = Log.level();

    @AfterEach
    void restore() {
        Log.setLevel(original);
    }

    @Test
    void infoLooksLikeBefore() {
        assertEquals("[vcast] hello", Log.format(Log.Level.INFO, "hello"));
    }

    @Test
    void otherLevelsNameThemselves() {
        assertEquals("[vcast] WARN careful", Log.format(Log.Level.WARN, "careful"));
        assertEquals("[vcast] ERROR boom", Log.format(Log.Level.ERROR, "boom"));
        assertEquals("[vcast] DEBUG detail", Log.format(Log.Level.DEBUG, "detail"));
    }

    @Test
    void thresholdHidesLowerLevels() {
        List<String> seen = new ArrayList<>();
        Consumer<String> listener = seen::add;

        Log.addListener(listener);

        try {
            Log.setLevel(Log.Level.WARN);

            Log.debug("a");
            Log.info("b");
            Log.warn("c");
            Log.error("d");

            assertEquals(List.of("[vcast] WARN c", "[vcast] ERROR d"), seen);

            seen.clear();
            Log.setLevel(Log.Level.DEBUG);
            Log.debug("e");

            assertEquals(List.of("[vcast] DEBUG e"), seen);

        } finally {
            Log.removeListener(listener);
        }
    }

    @Test
    void parsesLevelNamesAndDefaultsToInfo() {
        assertEquals(Log.Level.DEBUG, Log.parse("debug"));
        assertEquals(Log.Level.ERROR, Log.parse(" Error "));
        assertEquals(Log.Level.INFO, Log.parse("nonsense"));
        assertEquals(Log.Level.INFO, Log.parse(null));
    }
}
