package br.com.upply.opportunities;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Cache em memória com TTL e tamanho máximo (LRU simples). */
@Component
class SearchCache {
    private record Entry(long expiresAt, Dtos.SearchResponse value) {}

    private final Clock clock;
    private final long ttlMs;
    private final Map<String, Entry> map;

    SearchCache(Clock clock, JSearchProperties props) {
        this.clock = clock;
        this.ttlMs = props.cacheTtl().toMillis();
        int max = Math.max(1, props.cacheMax());
        this.map = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Entry> eldest) {
                return size() > max;
            }
        };
    }

    synchronized Optional<Dtos.SearchResponse> get(String key) {
        Entry e = map.get(key);
        if (e == null) return Optional.empty();
        if (e.expiresAt <= clock.millis()) {
            map.remove(key);
            return Optional.empty();
        }
        return Optional.of(e.value);
    }

    synchronized void put(String key, Dtos.SearchResponse value) {
        map.put(key, new Entry(clock.millis() + ttlMs, value));
    }
}
