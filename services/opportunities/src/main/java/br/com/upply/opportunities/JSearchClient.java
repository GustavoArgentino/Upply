package br.com.upply.opportunities;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Cliente REST do JSearch (RapidAPI). Chave só nos cabeçalhos; nunca na URL, nunca em log.
 * Erros do provedor viram OppException genérica (sem repassar corpo).
 */
@Component
class JSearchClient {
    private static final Logger log = LoggerFactory.getLogger(JSearchClient.class);

    /** jobs = data.jobs; cursor = data.cursor (opaco); remaining/limit = cabeçalhos de cota (ou null). */
    record Result(JsonNode jobs, String cursor, Long remaining, Long limit) {}

    private final JSearchProperties props;
    private final QuotaGuard quota;
    private final ObjectMapper mapper;
    private final RestClient http;

    JSearchClient(JSearchProperties props, QuotaGuard quota, ObjectMapper mapper, RestClient.Builder builder) {
        this.props = props;
        this.quota = quota;
        this.mapper = mapper;
        var f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout((int) props.connectTimeout().toMillis());
        f.setReadTimeout((int) props.readTimeout().toMillis());
        this.http = builder.clone().baseUrl(props.baseUrl()).requestFactory(f).build();
    }

    Result search(Map<String, String> params) {
        if (!props.configured()) throw OppException.unavailable();
        long t0 = System.nanoTime();
        try {
            return http.get().uri(b -> {
                    b.path(props.searchPath());
                    Map<String, String> vars = new LinkedHashMap<>();
                    params.forEach((k, v) -> {
                        b.queryParam(k, "{" + k + "}");
                        vars.put(k, v);
                    });
                    return b.build(vars);
                })
                .header("X-RapidAPI-Key", props.apiKey())
                .header("X-RapidAPI-Host", props.host())
                .accept(MediaType.APPLICATION_JSON)
                .exchange((req, res) -> {
                    int code = res.getStatusCode().value();
                    Long remaining = num(res.getHeaders(), "X-RateLimit-Requests-Remaining");
                    Long limit = num(res.getHeaders(), "X-RateLimit-Requests-Limit");
                    quota.observeLimit(limit);
                    quota.observeRemaining(remaining);
                    log.info("jsearch: status={} duracaoMs={}", code, (System.nanoTime() - t0) / 1_000_000);
                    if (code == 429) throw OppException.limit(retryAfter(res.getHeaders()), null);
                    if (code < 200 || code >= 300) throw OppException.unavailable();
                    JsonNode root = mapper.readTree(new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8));
                    JsonNode data = root == null ? null : root.get("data");
                    if (data == null || !data.isObject() || !data.path("jobs").isArray()) throw OppException.unavailable();
                    JsonNode c = data.get("cursor");
                    String cursor = c != null && c.isTextual() && !c.asText().isBlank() ? c.asText() : null;
                    return new Result(data.get("jobs"), cursor, remaining, limit);
                });
        } catch (OppException e) {
            throw e;
        } catch (Exception e) {
            // timeout, conexão recusada, corpo ilegível: sem mensagem (poderia conter a URL).
            log.warn("jsearch: falha de transporte ({}) duracaoMs={}", e.getClass().getSimpleName(),
                (System.nanoTime() - t0) / 1_000_000);
            throw OppException.unavailable();
        }
    }

    private static Long num(HttpHeaders h, String name) {
        String v = h.getFirst(name); // HttpHeaders ignora maiúsculas/minúsculas
        if (v == null) return null;
        try {
            long n = Long.parseLong(v.trim());
            return n >= 0 ? n : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Long retryAfter(HttpHeaders h) {
        String v = h.getFirst(HttpHeaders.RETRY_AFTER);
        if (v == null) return null;
        try {
            long s = Long.parseLong(v.trim());
            return s > 0 ? s : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
