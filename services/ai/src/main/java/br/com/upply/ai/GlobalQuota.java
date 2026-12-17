package br.com.upply.ai;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.stereotype.Component;

/**
 * Guarda GLOBAL em memoria da cota do Gemini: contador por dia UTC (zera a 00:00 UTC), um para
 * texto e outro para TTS, mais um bloqueio (backoff) quando o Google devolve 429 de cota.
 */
@Component
class GlobalQuota {
    static final Duration BACKOFF = Duration.ofMinutes(5);

    private final Clock clock;
    private final GeminiProperties props;
    private LocalDate day;
    private int text;
    private int tts;
    private long textBlockedUntil;
    private long ttsBlockedUntil;

    GlobalQuota(Clock clock, GeminiProperties props) {
        this.clock = clock;
        this.props = props;
    }

    /** @return 0 se permitido (e reserva uma unidade); senao segundos de Retry-After. */
    synchronized long tryAcquire(boolean isTts) {
        long now = clock.millis();
        long blocked = isTts ? ttsBlockedUntil : textBlockedUntil;
        if (now < blocked) return seconds(blocked - now);
        LocalDate today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        if (!today.equals(day)) {
            day = today;
            text = 0;
            tts = 0;
        }
        int used = isTts ? tts : text;
        int max = isTts ? props.ttsPerDay() : props.textPerDay();
        if (used >= max) {
            long midnight = today.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli();
            return seconds(midnight - now);
        }
        if (isTts) tts++; else text++;
        return 0;
    }

    /** O Google respondeu 429: nao insistir por alguns minutos. */
    synchronized void blockAfterUpstreamLimit(boolean isTts) {
        long until = clock.millis() + BACKOFF.toMillis();
        if (isTts) ttsBlockedUntil = until; else textBlockedUntil = until;
    }

    synchronized void reset() {
        day = null;
        text = 0;
        tts = 0;
        textBlockedUntil = 0;
        ttsBlockedUntil = 0;
    }

    private static long seconds(long ms) {
        return Math.max(1, (ms + 999) / 1000);
    }
}
