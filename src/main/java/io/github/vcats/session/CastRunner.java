
package io.github.vcats.session;

import io.github.vcats.config.Options;
import io.github.vcats.media.Ffmpeg;
import io.github.vcats.net.Transport;
import io.github.vcats.protocol.PinResolver;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class CastRunner {
    private final Consumer<Phase> phaseListener;
    private final AtomicBoolean stopped = new AtomicBoolean(false);

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private volatile CastSession session;

    public CastRunner(Consumer<Phase> phaseListener) {
        this.phaseListener = phaseListener;
    }

    private void setPhase(Phase phase) {
        try {
            phaseListener.accept(phase);
        } catch (RuntimeException e) {
            System.err.println("Phase listener error: " + e);
        }
    }

    public void run(Options options) throws Exception {
        try {
            if (stopped.get()) return;

            Ffmpeg.check(options);

            if (stopped.get()) return;

            setPhase(Phase.RESOLVING);
            String host = PinResolver.resolveHost(http, options.target);

            if (stopped.get()) return;

            setPhase(Phase.CONNECTING);
            Transport transport = Transport.choose(options.transport, host);

            if (stopped.get()) return;

            CastSession current = new CastSession(
                    options, http, host, transport
            );

            session = current;

            if (stopped.get()) return;

            setPhase(Phase.WAITING);
            current.run();

            if (stopped.get()) return;

            // A refused or lost share is already over: do not show "casting".
            if (!current.hasEnded()) {
                setPhase(Phase.CASTING);
            }

            current.awaitEnd();

        } finally {
            shutdown();
            setPhase(Phase.STOPPED);
        }
    }

    public void stop() {
        shutdown();
    }

    public void shutdown() {
        stopped.set(true);

        CastSession current = session;

        if (current != null) {
            current.shutdown();
        }
    }
}
