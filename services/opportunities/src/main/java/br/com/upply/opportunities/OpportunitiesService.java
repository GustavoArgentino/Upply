package br.com.upply.opportunities;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class OpportunitiesService {
    private static final Logger log = LoggerFactory.getLogger(OpportunitiesService.class);
    static final int MAX_RESULTS = 20;

    private final JSearchProperties props;
    private final JSearchClient client;
    private final UserLimits limits;
    private final CursorSigner signer;
    private final QuotaGuard quota;
    private final SearchCache cache;

    OpportunitiesService(JSearchProperties props, JSearchClient client, UserLimits limits, QuotaGuard quota,
                         SearchCache cache, CursorSigner signer) {
        this.props = props;
        this.client = client;
        this.limits = limits;
        this.signer = signer;
        this.quota = quota;
        this.cache = cache;
    }

    Dtos.Status status() {
        return new Dtos.Status(props.configured(), quota.remaining(), quota.limit());
    }

    Dtos.SearchResponse search(String sub, Dtos.SearchRequest r) {
        long t0 = System.nanoTime();
        String query = r.query() == null ? "" : r.query().trim();
        if (query.length() < 2) throw OppException.badRequest(List.of("query"));
        String location = r.location() == null || r.location().isBlank() ? "Brasil" : r.location().trim();
        String type = r.type() == null ? "any" : r.type();
        String modality = r.modality() == null ? "any" : r.modality();
        // cursor: só vale se emitido por este serviço, para este usuário (assinatura HMAC)
        String cursor = null;
        if (r.cursor() != null && !r.cursor().isBlank()) {
            cursor = signer.verify(sub, r.cursor()).orElseThrow(() -> OppException.badRequest(List.of("cursor")));
        }

        if (!props.configured()) throw OppException.unavailable();
        limits.acquire(sub); // hora/dia/mês por usuário; vale também para respostas vindas do cache

        String key = cacheKey(query) + "|" + cacheKey(location)
            + "|" + type + "|" + modality + "|" + (cursor == null ? "" : sha256(cursor));
        Optional<Dtos.SearchResponse> hit = cache.get(key);
        if (hit.isPresent()) {
            log.info("opportunities: search cache=hit duracaoMs={}", (System.nanoTime() - t0) / 1_000_000);
            Dtos.SearchResponse c = hit.get();
            return new Dtos.SearchResponse(c.results(), signNext(sub, c.nextCursor()), true);
        }

        quota.reserve(); // 429 "limite" se estourar o teto mensal / cota diária do provedor
        JSearchClient.Result res = client.search(params(query, location, type, modality, cursor));

        List<Dtos.Job> all = JobMapper.mapAll(res.jobs(), MAX_RESULTS);
        List<Dtos.Job> kept = all.stream().filter(j -> accepts(j, type, modality)).limit(MAX_RESULTS).toList();
        String next = res.cursor() != null && res.cursor().length() <= 4000 - CursorSigner.OVERHEAD && !res.jobs().isEmpty() ? res.cursor() : null;
        Dtos.SearchResponse out = new Dtos.SearchResponse(kept, next, false);
        cache.put(key, out); // guarda o cursor cru do provedor; a assinatura é por usuário
        out = new Dtos.SearchResponse(kept, signNext(sub, next), false);
        log.info("opportunities: search cache=miss resultados={} duracaoMs={}", kept.size(),
            (System.nanoTime() - t0) / 1_000_000);
        return out;
    }

    private String signNext(String sub, String next) {
        return next == null ? null : signer.sign(sub, next);
    }

    /** Minúsculas, sem acentos, sem caracteres de controle, espaços colapsados e aparados. */
    static String cacheKey(String s) {
        return JobMapper.norm(s).replaceAll("[\\p{C}]", " ").replaceAll("[\\s\\p{Z}]+", " ").trim();
    }

    private static String sha256(String s) {
        try {
            return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(s.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static Map<String, String> params(String query, String location, String type, String modality, String cursor) {
        String q = query + " " + location;
        if (type.equals("apprenticeship") && !JobMapper.norm(query).contains("aprendiz")) q = "jovem aprendiz " + q;
        Map<String, String> p = new LinkedHashMap<>();
        p.put("query", q);
        p.put("country", "br");
        p.put("language", "pt");
        // Filtros (tipo, remoto, data) não confirmados no search-v2: aplicados localmente em accepts().
        if (cursor != null) p.put("cursor", cursor);
        return p;
    }

    /**
     * Filtro local de melhor esforço (o provedor não filtra híbrido/presencial nem jovem aprendiz):
     * híbrido = só com evidência de "híbrido/hybrid" no título/descrição; presencial = não remoto e sem
     * evidência de híbrido (modalidade desconhecida é aceita); remoto = sinalizado como remoto;
     * aprendiz = título/descrição indicam aprendiz.
     */
    static boolean accepts(Dtos.Job j, String type, String modality) {
        if (!type.equals("any") && !j.type().equals(type)) return false;
        return switch (modality) {
            case "remote" -> j.modality().equals("remote");
            case "hybrid" -> j.modality().equals("hybrid");
            case "onsite" -> j.modality().equals("onsite") || j.modality().equals("unknown");
            default -> true;
        };
    }
}
