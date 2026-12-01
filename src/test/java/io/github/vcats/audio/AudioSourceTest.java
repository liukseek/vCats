package io.github.vcats.audio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AudioSourceTest {

    private static final String SOURCES =
            "0\talsa_output.pci-0000_00_1f.3.analog-stereo.monitor\tPipeWire\ts16le 2ch 48000Hz\tSUSPENDED\n"
                    + "1\talsa_input.pci-0000_00_1f.3.analog-stereo\tPipeWire\ts16le 2ch 48000Hz\tRUNNING\n"
                    + "2\talsa_output.usb-headset.analog-stereo.monitor\tPipeWire\ts16le 2ch 48000Hz\tRUNNING\n";

    @Test
    void prefersTheMonitorOfTheDefaultSink() {
        assertEquals(
                "alsa_output.usb-headset.analog-stereo.monitor",
                AudioSource.pickMonitor(SOURCES, "alsa_output.usb-headset.analog-stereo")
        );
    }

    @Test
    void fallsBackToTheFirstMonitor() {
        assertEquals(
                "alsa_output.pci-0000_00_1f.3.analog-stereo.monitor",
                AudioSource.pickMonitor(SOURCES, "unknown")
        );
        assertEquals(
                "alsa_output.pci-0000_00_1f.3.analog-stereo.monitor",
                AudioSource.pickMonitor(SOURCES, null)
        );
    }

    @Test
    void returnsNullWhenThereIsNoMonitor() {
        assertNull(AudioSource.pickMonitor(
                "1\talsa_input.pci-0000_00_1f.3.analog-stereo\tPipeWire\ts16le 2ch 48000Hz\tRUNNING\n",
                "x"
        ));
        assertNull(AudioSource.pickMonitor("", null));
    }
}
