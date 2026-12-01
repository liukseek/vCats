package io.github.vcats.session;

import io.github.vcats.config.Options;
import io.github.vcats.net.Transport;
import org.junit.jupiter.api.Test;

import java.net.http.HttpClient;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CastSessionTest {

    @Test
    void sessionHasNotEndedUntilItIsShutDown() {
        CastSession session = new CastSession(
                new Options(), HttpClient.newHttpClient(), "127.0.0.1", Transport.TCP);

        assertFalse(session.hasEnded());

        session.shutdown();

        assertTrue(session.hasEnded());
    }
}
