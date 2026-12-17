package br.com.upply.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Cliente REST do Gemini (generateContent). Chave só no cabeçalho x-goog-api-key.
 * Nunca registra corpos, prompts ou a chave; erros do Google viram AiException genérica.
 */
@Component
class GeminiClient {
    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);
    private static final Pattern RATE = Pattern.compile("rate=(\\d{4,6})");

    private final GeminiProperties props;
    private final ObjectMapper mapper;
    private final RestClient text;
    private final RestClient tts;

    GeminiClient(GeminiProperties props, ObjectMapper mapper, RestClient.Builder builder) {
        this.props = props;
        this.mapper = mapper;
        this.text = build(builder, props, false);
        this.tts = build(builder, props, true);
    }

    private static RestClient build(RestClient.Builder builder, GeminiProperties p, boolean tts) {
        var f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout((int) p.connectTimeout().toMillis());
        f.setReadTimeout((int) (tts ? p.ttsReadTimeout() : p.readTimeout()).toMillis());
        return builder.clone().baseUrl(p.baseUrl()).requestFactory(f).build();
    }

    // ---------- texto ----------

    /** Texto livre. contents: lista de {role,text} com role user|model. */
    String generateText(String system, List<String[]> turns) {
        ObjectNode body = base(system, turns);
        ObjectNode gc = body.putObject("generationConfig");
        gc.put("temperature", 0.7);
        gc.put("maxOutputTokens", 2048);
        String t = joinText(call(text, props.textModel(), body));
        if (t.isBlank()) throw AiException.unavailable();
        return t.trim();
    }

    /** Saída estruturada: responseSchema + parse robusto no tipo alvo. */
    <T> T generateJson(String system, String userText, ObjectNode schema, Class<T> type) {
        ObjectNode body = base(system, java.util.Collections.singletonList(new String[] {"user", userText}));
        ObjectNode gc = body.putObject("generationConfig");
        gc.put("temperature", 0.5);
        gc.put("maxOutputTokens", 4096);
        gc.put("responseMimeType", "application/json");
        gc.set("responseSchema", schema);
        String raw = joinText(call(text, props.textModel(), body));
        return parseStructured(raw, type);
    }

    <T> T parseStructured(String raw, Class<T> type) {
        try {
            String s = raw == null ? "" : raw.trim();
            if (s.startsWith("```")) {
                s = s.replaceFirst("^```[a-zA-Z]*\\s*", "").replaceFirst("\\s*```$", "").trim();
            }
            int a = s.indexOf('{'), b = s.lastIndexOf('}');
            if (a < 0 || b <= a) throw AiException.unavailable();
            return mapper.readValue(s.substring(a, b + 1), type);
        } catch (IOException | RuntimeException e) {
            if (e instanceof AiException ae) throw ae;
            log.warn("gemini: JSON estruturado invalido");
            throw AiException.unavailable();
        }
    }

    // ---------- TTS ----------

    /** Devolve WAV (PCM 16-bit mono empacotado). */
    byte[] speak(String textToSpeak) {
        ObjectNode body = mapper.createObjectNode();
        body.putArray("contents").addObject().putArray("parts").addObject().put("text", textToSpeak);
        ObjectNode gc = body.putObject("generationConfig");
        gc.putArray("responseModalities").add("AUDIO");
        gc.putObject("speechConfig").putObject("voiceConfig").putObject("prebuiltVoiceConfig")
            .put("voiceName", props.ttsVoice());
        JsonNode resp = call(tts, props.ttsModel(), body);
        for (JsonNode part : parts(resp)) {
            JsonNode inline = part.has("inlineData") ? part.get("inlineData") : part.get("inline_data");
            if (inline == null || !inline.hasNonNull("data")) continue;
            byte[] data;
            try {
                data = Base64.getMimeDecoder().decode(inline.get("data").asText());
            } catch (IllegalArgumentException e) {
                throw AiException.unavailable();
            }
            if (data.length == 0) continue;
            if (WavEncoder.isWav(data)) return data;
            String mime = inline.path("mimeType").asText(inline.path("mime_type").asText(""));
            Matcher m = RATE.matcher(mime);
            int rate = m.find() ? Integer.parseInt(m.group(1)) : 24000;
            return WavEncoder.wrap(data, rate);
        }
        throw AiException.unavailable();
    }

    // ---------- infraestrutura ----------

    private ObjectNode base(String system, List<String[]> turns) {
        ObjectNode body = mapper.createObjectNode();
        body.putObject("systemInstruction").putArray("parts").addObject().put("text", system);
        ArrayNode contents = body.putArray("contents");
        for (String[] t : turns) {
            ObjectNode c = contents.addObject();
            c.put("role", t[0]);
            c.putArray("parts").addObject().put("text", t[1]);
        }
        return body;
    }

    private JsonNode call(RestClient client, String model, ObjectNode body) {
        if (!props.configured()) throw AiException.unavailable();
        try {
            return client.post().uri("/models/{m}:generateContent", model)
                .header("x-goog-api-key", props.apiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange((req, res) -> {
                    int code = res.getStatusCode().value();
                    if (code == 429) {
                        throw AiException.limit(retryAfter(res.getHeaders()));
                    }
                    if (code < 200 || code >= 300) {
                        // 4xx (chave/modelo/pedido inválido) e 5xx: tudo "indisponível" para o cliente.
                        log.warn("gemini: status {} (modelo {})", code, model);
                        throw AiException.unavailable();
                    }
                    return mapper.readTree(res.getBody());
                });
        } catch (AiException e) {
            throw e;
        } catch (Exception e) {
            // timeout, conexão recusada, corpo ilegível: sem mensagem (poderia conter a URL).
            log.warn("gemini: falha de transporte ({})", e.getClass().getSimpleName());
            throw AiException.unavailable();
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

    private static JsonNode parts(JsonNode resp) {
        JsonNode p = resp.path("candidates").path(0).path("content").path("parts");
        return p.isArray() ? p : mapperEmpty();
    }

    private static JsonNode mapperEmpty() {
        return com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    }

    private static String joinText(JsonNode resp) {
        StringBuilder sb = new StringBuilder();
        for (JsonNode part : parts(resp)) {
            if (part.path("thought").asBoolean(false)) continue;
            if (part.hasNonNull("text")) sb.append(part.get("text").asText());
        }
        return sb.toString();
    }
}
