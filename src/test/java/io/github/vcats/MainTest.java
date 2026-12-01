package io.github.vcats;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {

    @Test
    void findsHelpAsAnOption() {
        assertTrue(Main.containsHelp(new String[]{"--help"}));
        assertTrue(Main.containsHelp(new String[]{"-h"}));
        assertTrue(Main.containsHelp(new String[]{"192.168.1.5", "--fps", "30", "-h"}));
    }

    @Test
    void ignoresHelpUsedAsAValue() {
        assertFalse(Main.containsHelp(new String[]{"192.168.1.5", "--name", "--help"}));
        assertFalse(Main.containsHelp(new String[]{"192.168.1.5", "--input", "-h"}));
    }

    @Test
    void noArgumentsIsNotHelp() {
        assertFalse(Main.containsHelp(new String[]{}));
        assertFalse(Main.containsHelp(new String[]{"192.168.1.5", "--audio"}));
    }
}
