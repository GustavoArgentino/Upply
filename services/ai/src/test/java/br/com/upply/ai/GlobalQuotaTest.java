package br.com.upply.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class GlobalQuotaTest {
    static final class MutableClock extends Clock {
        Instant now;

        MutableClock(String iso) {
            now = Instant.parse(iso);
        }

        @Override public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override public Clock withZone(java.time.ZoneId z) {
            return this;
        }

        @Override public Instant instant() {
            return now;
        }
    }

    static GeminiProperties props(int text, int tts) {
        return new GeminiProperties("k", null, "m", "t", null, null, null, null, 40, 30, text, tts);
    }

    @Test
    void estouraEResetaNaMeiaNoiteUtc() {
        var clock = new MutableClock("2026-11-08T23:00:00Z");
        var q = new GlobalQuota(clock, props(2, 1));
        assertThat(q.tryAcquire(false)).isZero();
        assertThat(q.tryAcquire(false)).isZero();
        assertThat(q.tryAcquire(false)).isEqualTo(3600); // ate 00:00 UTC
        assertThat(q.tryAcquire(true)).isZero();         // TTS tem contador proprio
        assertThat(q.tryAcquire(true)).isEqualTo(3600);
        clock.now = Instant.parse("2026-11-09T00:00:00Z");
        assertThat(q.tryAcquire(false)).isZero();
        assertThat(q.tryAcquire(true)).isZero();
    }

    @Test
    void backoffDe5MinutosAposQuota429DoGoogle() {
        var clock = new MutableClock("2026-11-08T10:00:00Z");
        var q = new GlobalQuota(clock, props(100, 100));
        q.blockAfterUpstreamLimit(false);
        assertThat(q.tryAcquire(false)).isEqualTo(300);
        assertThat(q.tryAcquire(true)).isZero(); // bloqueio so do tipo afetado
        clock.now = clock.now.plusSeconds(301);
        assertThat(q.tryAcquire(false)).isZero();
    }
}
