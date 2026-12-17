package br.com.upply.opportunities;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Limites por usuario (sub), em memoria: janela deslizante de 1 hora, e contadores por dia e por mes
 * de calendario UTC. A tentativa so e registrada se TODOS os limites permitirem. Buscas servidas pelo
 * cache tambem passam por aqui (contam para o usuario, nao para o teto global do provedor).
 */
@Component
class UserLimits {
    private static final long HOUR_MS = 3_600_000L;

    private static final class State {
        final Deque<Long> hour = new ArrayDeque<>();
        LocalDate day;
        int dayCount;
        YearMonth month;
        int monthCount;
    }

    private final Clock clock;
    private final JSearchProperties props;
    private final Map<String, State> users = new HashMap<>();

    UserLimits(Clock clock, JSearchProperties props) {
        this.clock = clock;
        this.props = props;
    }

    /** Lanca 429 "limite" com mensagem clara e Retry-After se algum limite estourou; senao registra. */
    synchronized void acquire(String sub) {
        Instant nowI = clock.instant();
        long now = nowI.toEpochMilli();
        LocalDate today = nowI.atZone(ZoneOffset.UTC).toLocalDate();
        YearMonth ym = YearMonth.from(today);
        if (users.size() > 10_000) prune(now, ym);
        State s = users.computeIfAbsent(sub, k -> new State());
        while (!s.hour.isEmpty() && now - s.hour.peekFirst() >= HOUR_MS) s.hour.pollFirst();
        if (!today.equals(s.day)) {
            s.day = today;
            s.dayCount = 0;
        }
        if (!ym.equals(s.month)) {
            s.month = ym;
            s.monthCount = 0;
        }
        if (s.monthCount >= props.perMonth()) {
            long secs = Math.max(1, ym.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond()
                - nowI.getEpochSecond());
            throw OppException.limit(secs, "Você atingiu o limite mensal de " + props.perMonth()
                + " buscas de vagas. Ele reinicia no próximo mês.");
        }
        if (s.dayCount >= props.perDay()) {
            long secs = Math.max(1, today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond()
                - nowI.getEpochSecond());
            throw OppException.limit(secs, "Você atingiu o limite diário de " + props.perDay()
                + " buscas de vagas. Tente novamente amanhã.");
        }
        if (s.hour.size() >= props.perHour()) {
            long wait = HOUR_MS - (now - s.hour.peekFirst());
            throw OppException.limit(Math.max(1, (wait + 999) / 1000),
                "Você fez muitas buscas de vagas nesta hora. Tente novamente mais tarde.");
        }
        s.hour.addLast(now);
        s.dayCount++;
        s.monthCount++;
    }

    /** Descarta usuarios de meses anteriores (contadores ja zerariam de qualquer forma). */
    private void prune(long now, YearMonth current) {
        users.values().removeIf(s -> !current.equals(s.month)
            && (s.hour.isEmpty() || now - s.hour.peekLast() >= HOUR_MS));
    }
}
