package br.com.upply.ai;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Janela deslizante de 1 hora em memória, por chave (bucket + sub do usuário). */
@Component
class RateLimiter {
    private static final long WINDOW_MS = 3_600_000L;
    private final Clock clock;
    private final ConcurrentHashMap<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    RateLimiter(Clock clock) {
        this.clock = clock;
    }

    /** @return 0 se permitido (e registra); senão segundos até liberar uma vaga. */
    long tryAcquire(String key, int limit) {
        long now = clock.millis();
        if (hits.size() > 10_000) prune(now);
        Deque<Long> d = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (d) {
            while (!d.isEmpty() && now - d.peekFirst() >= WINDOW_MS) d.pollFirst();
            if (d.size() >= limit) {
                long wait = d.isEmpty() ? WINDOW_MS : WINDOW_MS - (now - d.peekFirst());
                return Math.max(1, (wait + 999) / 1000);
            }
            d.addLast(now);
            return 0;
        }
    }

    private void prune(long now) {
        hits.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                Long last = e.getValue().peekLast();
                return last == null || now - last >= WINDOW_MS;
            }
        });
    }
}
