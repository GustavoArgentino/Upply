package br.com.upply.bff;

import java.util.ArrayDeque;
import java.util.concurrent.ConcurrentHashMap;

/** Janela deslizante em memoria por chave. Entradas ociosas sao removidas periodicamente. */
class SlidingWindowLimiter {
    private static final int MAX_KEYS = 100_000;
    private final int limit;
    private final long windowMs;
    private final ConcurrentHashMap<String, ArrayDeque<Long>> hits = new ConcurrentHashMap<>();
    private long lastSweep;

    SlidingWindowLimiter(int limit, long windowMs) {
        this.limit = limit;
        this.windowMs = windowMs;
    }

    /** Retorna 0 se permitido; senao, segundos ate poder tentar de novo. */
    long tryAcquire(String key, long nowMs) {
        sweep(nowMs);
        if (hits.size() >= MAX_KEYS && !hits.containsKey(key)) return 1; // protecao de memoria
        ArrayDeque<Long> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst() <= nowMs - windowMs) q.pollFirst();
            if (q.size() >= limit) {
                return Math.max(1, (q.peekFirst() + windowMs - nowMs + 999) / 1000);
            }
            q.addLast(nowMs);
            return 0;
        }
    }

    private synchronized void sweep(long nowMs) {
        if (nowMs - lastSweep < windowMs) return;
        lastSweep = nowMs;
        hits.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                Long last = e.getValue().peekLast();
                return last == null || last <= nowMs - windowMs;
            }
        });
    }
}
