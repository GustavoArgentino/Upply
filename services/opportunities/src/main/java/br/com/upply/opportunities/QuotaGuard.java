package br.com.upply.opportunities;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import org.springframework.stereotype.Component;

/**
 * Protege a cota do plano gratuito: teto mensal global de chamadas ao provedor (em memória, UTC) e
 * bloqueio até o dia seguinte quando o provedor informa 0 requisições restantes.
 */
@Component
class QuotaGuard {
    private final Clock clock;
    private final int monthlyCap;
    private YearMonth month;
    private int used;
    private Long remaining; // última contagem informada pelo provedor
    private Long limit; // limite do plano informado pelo provedor
    private LocalDate remainingDay; // dia (UTC) em que 0 foi observado

    QuotaGuard(Clock clock, JSearchProperties props) {
        this.clock = clock;
        this.monthlyCap = props.monthlyCap();
    }

    /** Reserva uma chamada ao provedor ou lança 429 "limite". */
    synchronized void reserve() {
        Instant now = clock.instant();
        LocalDate today = now.atZone(ZoneOffset.UTC).toLocalDate();
        if (remainingDay != null && remainingDay.equals(today) && remaining != null && remaining <= 0) {
            long secs = Math.max(1, today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond() - now.getEpochSecond());
            throw OppException.limit(secs,
                "A cota da fonte de vagas acabou por hoje. Tente novamente amanha.");
        }
        YearMonth ym = YearMonth.from(today);
        if (!ym.equals(month)) {
            month = ym;
            used = 0;
        }
        if (used >= monthlyCap) {
            long secs = Math.max(1, ym.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond() - now.getEpochSecond());
            throw OppException.limit(secs,
                "O limite mensal de buscas de vagas foi atingido. Ele reinicia no proximo mes.");
        }
        used++;
    }

    /** Registra a contagem restante informada pelo provedor (null = cabeçalho ausente/ilegível). */
    synchronized void observeRemaining(Long value) {
        if (value == null) return;
        remaining = value;
        remainingDay = clock.instant().atZone(ZoneOffset.UTC).toLocalDate();
    }

    synchronized void observeLimit(Long value) {
        if (value != null) limit = value;
    }

    synchronized Long limit() {
        return limit;
    }

    synchronized Long remaining() {
        return remaining;
    }
}
