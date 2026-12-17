package br.com.upply.opportunities;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

/** Servidor HTTP simulado do JSearch (sem rede externa). */
final class FakeJSearch {
    final HttpServer server;
    volatile int status = 200;
    volatile String body = response(job("j1", "Desenvolvedor Java", "https://empresa.com.br/vaga/1"));
    volatile String retryAfter = null;
    volatile String remaining = null;
    volatile String limit = null;
    volatile String lastPath;
    volatile String lastQuery;
    volatile String lastKeyHeader;
    volatile String lastHostHeader;
    final AtomicInteger calls = new AtomicInteger();

    FakeJSearch() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/", ex -> {
            calls.incrementAndGet();
            ex.getRequestBody().readAllBytes();
            lastPath = ex.getRequestURI().getPath();
            lastQuery = ex.getRequestURI().getRawQuery();
            lastKeyHeader = ex.getRequestHeaders().getFirst("X-RapidAPI-Key");
            lastHostHeader = ex.getRequestHeaders().getFirst("X-RapidAPI-Host");
            byte[] out = body.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            if (retryAfter != null) ex.getResponseHeaders().add("Retry-After", retryAfter);
            if (remaining != null) ex.getResponseHeaders().add("X-RateLimit-Requests-Remaining", remaining);
            if (limit != null) ex.getResponseHeaders().add("X-RateLimit-Requests-Limit", limit);
            ex.sendResponseHeaders(status, out.length);
            ex.getResponseBody().write(out);
            ex.close();
        });
        server.start();
    }

    String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    void reset() {
        status = 200;
        body = response(job("j1", "Desenvolvedor Java", "https://empresa.com.br/vaga/1"));
        retryAfter = null;
        remaining = null;
        limit = null;
        calls.set(0);
    }

    static String response(String... jobs) {
        return responseWithCursor("CURSOR-1", jobs);
    }

    static String responseWithCursor(String cursor, String... jobs) {
        return "{\"status\":\"OK\",\"request_id\":\"x\",\"data\":{\"jobs\":[" + String.join(",", jobs) + "],\"cursor\":"
            + (cursor == null ? "null" : "\"" + cursor + "\"") + "}}";
    }

    static String sample() {
        try (var in = FakeJSearch.class.getResourceAsStream("/jsearch-v2-sample.json")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static String job(String id, String title, String applyLink) {
        return "{\"job_id\":\"LONG-" + id + "\",\"job_uid\":\"" + id + "\",\"job_title\":\"" + title + "\",\"employer_name\":\"Acme\","
            + "\"employer_logo\":\"https://cdn.acme.com/logo.png\",\"job_publisher\":\"LinkedIn\","
            + "\"job_employment_type\":\"FULLTIME\",\"job_employment_types\":[\"FULLTIME\"],"
            + "\"job_apply_link\":" + (applyLink == null ? "null" : "\"" + applyLink + "\"") + ","
            + "\"job_is_remote\":false,\"job_posted_at\":\"há 2 dias\",\"job_posted_at_datetime_utc\":\"2026-11-01T10:00:00.000Z\","
            + "\"job_city\":\"São Paulo\",\"job_state\":\"SP\",\"job_country\":\"BR\","
            + "\"job_description\":\"Atuação <b>presencial</b> no time.\","
            + "\"job_min_salary\":3000,\"job_max_salary\":5000,\"job_salary_currency\":\"BRL\",\"job_salary_period\":\"MONTH\"}";
    }
}
