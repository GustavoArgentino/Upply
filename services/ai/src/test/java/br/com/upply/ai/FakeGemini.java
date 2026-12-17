package br.com.upply.ai;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

/** Servidor HTTP simulado do Gemini (sem rede externa). */
final class FakeGemini {
    final HttpServer server;
    volatile int status = 200;
    volatile String body = text("ok");
    volatile String retryAfter = null;
    volatile String lastBody;
    volatile String lastPath;
    volatile String lastQuery;
    volatile String lastKeyHeader;
    final AtomicInteger calls = new AtomicInteger();

    FakeGemini() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/", ex -> {
            calls.incrementAndGet();
            lastBody = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            lastPath = ex.getRequestURI().getPath();
            lastQuery = ex.getRequestURI().getRawQuery();
            lastKeyHeader = ex.getRequestHeaders().getFirst("x-goog-api-key");
            byte[] out = body.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            if (retryAfter != null) ex.getResponseHeaders().add("Retry-After", retryAfter);
            ex.sendResponseHeaders(status, out.length);
            ex.getResponseBody().write(out);
            ex.close();
        });
        server.start();
    }

    String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/v1beta";
    }

    void reset() {
        status = 200;
        body = text("ok");
        retryAfter = null;
        lastBody = null;
        calls.set(0);
    }

    /** Resposta generateContent com um único trecho de texto. */
    static String text(String t) {
        return "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":" + quote(t) + "}]}}]}";
    }

    static String audio(byte[] pcm) {
        return "{\"candidates\":[{\"content\":{\"parts\":[{\"inlineData\":{\"mimeType\":\"audio/L16;codec=pcm;rate=24000\",\"data\":\""
            + java.util.Base64.getEncoder().encodeToString(pcm) + "\"}}]}}]}";
    }

    static String quote(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
