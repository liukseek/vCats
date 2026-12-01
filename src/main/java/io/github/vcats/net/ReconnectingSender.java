package io.github.vcats.net;

import io.github.vcats.util.Log;

import java.util.function.Consumer;

/**
 * Sends packets on a channel and, if the connection has dropped, opens a new
 * one and resends the packet once. If the new connection cannot be opened the
 * error is passed on, which ends the stream.
 */
public final class ReconnectingSender implements Consumer<byte[]>, AutoCloseable {

    @FunctionalInterface
    public interface Opener {
        Channel open() throws Exception;
    }

    private final Opener opener;
    private Channel channel;
    private boolean closed;

    public ReconnectingSender(Opener opener) throws Exception {
        this.opener = opener;
        this.channel = opener.open();
    }

    @Override
    public synchronized void accept(byte[] packet) {
        if (closed) {
            throw new IllegalStateException("sender is closed");
        }

        try {
            channel.sendBinary(packet);

        } catch (RuntimeException first) {
            Log.info("audio connection lost (" + first.getMessage()
                    + "), reconnecting");

            try {
                channel.close();
            } catch (RuntimeException ignored) {
            }

            try {
                channel = opener.open();

            } catch (Exception e) {
                throw new IllegalStateException(
                        "could not reconnect: " + e.getMessage(), e);
            }

            channel.sendBinary(packet);
        }
    }

    @Override
    public synchronized void close() {
        closed = true;

        if (channel != null) {
            channel.close();
        }
    }
}
