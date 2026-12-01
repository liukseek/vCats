package io.github.vcats.net;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReconnectingSenderTest {

    private static final class FakeChannel implements Channel {
        final List<byte[]> sent = new ArrayList<>();
        final boolean failOnSend;
        boolean closed;

        FakeChannel(boolean failOnSend) {
            this.failOnSend = failOnSend;
        }

        @Override
        public void sendText(String s) {
        }

        @Override
        public void sendBinary(byte[] b) {
            if (failOnSend) {
                throw new IllegalStateException("TCP channel is closed");
            }
            sent.add(b);
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    @Test
    void sendsOnTheOpenChannel() throws Exception {
        FakeChannel channel = new FakeChannel(false);
        AtomicInteger opens = new AtomicInteger();

        ReconnectingSender sender = new ReconnectingSender(() -> {
            opens.incrementAndGet();
            return channel;
        });

        sender.accept(new byte[]{1});
        sender.accept(new byte[]{2});

        assertEquals(1, opens.get());
        assertEquals(2, channel.sent.size());
    }

    @Test
    void reconnectsOnceAndResendsThePacket() throws Exception {
        FakeChannel broken = new FakeChannel(true);
        FakeChannel fresh = new FakeChannel(false);
        List<Channel> queue = new ArrayList<>(List.of(broken, fresh));

        ReconnectingSender sender = new ReconnectingSender(() -> queue.remove(0));

        sender.accept(new byte[]{7});

        assertTrue(broken.closed);
        assertEquals(1, fresh.sent.size());
        assertEquals(7, fresh.sent.get(0)[0]);
    }

    @Test
    void failsWhenTheBoardCannotBeReached() throws Exception {
        FakeChannel broken = new FakeChannel(true);
        AtomicInteger opens = new AtomicInteger();

        ReconnectingSender sender = new ReconnectingSender(() -> {
            if (opens.incrementAndGet() == 1) {
                return broken;
            }
            throw new java.io.IOException("connection refused");
        });

        assertThrows(IllegalStateException.class, () -> sender.accept(new byte[]{1}));
    }

    @Test
    void refusesToSendAfterClose() throws Exception {
        FakeChannel channel = new FakeChannel(false);
        ReconnectingSender sender = new ReconnectingSender(() -> channel);

        sender.close();

        assertTrue(channel.closed);
        assertThrows(IllegalStateException.class, () -> sender.accept(new byte[]{1}));
    }
}
