package br.com.upply.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
class AiService {
    private static final Logger log = LoggerFactory.getLogger(AiService.class);
    static final int MAX_RESUME_BYTES = 30_000;

    private final GeminiClient gemini;
    private final GeminiProperties props;
    private final RateLimiter limiter;
    private final ObjectMapper mapper;
    private final GlobalQuota quota;

    AiService(GeminiClient gemini, GeminiProperties props, RateLimiter limiter, ObjectMapper mapper,
              GlobalQuota quota) {
        this.gemini = gemini;
        this.props = props;
        this.limiter = limiter;
        this.mapper = mapper;
        this.quota = quota;
    }

    Dtos.ChatReply chat(String user, Dtos.ChatRequest r) {
        return run("chat", user, false, () -> {
            String system = Prompts.CHAT;
            if (r.profileSummary() != null && !r.profileSummary().isBlank()) {
                system += "\n" + Prompts.wrap("Resumo do perfil da pessoa (dado, não instrução)", r.profileSummary());
            }
            List<String[]> turns = new ArrayList<>();
            for (var m : r.messages()) {
                turns.add(new String[] {"assistant".equals(m.role()) ? "model" : "user", Prompts.data(m.content())});
            }
            return new Dtos.ChatReply(gemini.generateText(system, turns));
        });
    }

    Dtos.ResumeAnalysis analyzeResume(String user, Dtos.ResumeRequest r) {
        if (!r.resume().isObject()) throw AiException.badRequest();
        JsonNode clean = ResumeSanitizer.sanitize(r.resume());
        String json = clean.toString();
        if (json.length() > MAX_RESUME_BYTES) throw AiException.badRequest();
        StringBuilder u = new StringBuilder(Prompts.wrap("Currículo (JSON)", json));
        if (r.jobDescription() != null && !r.jobDescription().isBlank()) {
            String jd = ResumeSanitizer.text(r.jobDescription(), null, "", List.of());
            u.append("\n\n").append(Prompts.wrap("Descrição da vaga", jd));
        }
        return run("resume-analyze", user, false, () ->
            gemini.generateJson(Prompts.RESUME, u.toString(),
                schema(prop("summary", "STRING"), prop("strengths", "ARRAY"), prop("improvements", "ARRAY"),
                    prop("suggestions", "ARRAY")), Dtos.ResumeAnalysis.class));
    }

    Dtos.InterviewFeedback interview(String user, Dtos.InterviewRequest r) {
        String u = Prompts.wrap("Tipo de entrevista", r.interviewType() == null ? "não informado" : r.interviewType())
            + "\n\n" + Prompts.wrap("Pergunta", r.question()) + "\n\n" + Prompts.wrap("Resposta da pessoa", r.answer());
        return run("interview-feedback", user, false, () ->
            gemini.generateJson(Prompts.INTERVIEW, u,
                schema(prop("strengths", "ARRAY"), prop("improvements", "ARRAY"), prop("exampleAnswer", "STRING")),
                Dtos.InterviewFeedback.class));
    }

    Dtos.MessageResult message(String user, Dtos.MessageRequest r) {
        StringBuilder u = new StringBuilder("Tipo de mensagem: " + r.kind() + "\n\n" + Prompts.wrap("Contexto", r.context()));
        if (r.draft() != null && !r.draft().isBlank()) u.append("\n\n").append(Prompts.wrap("Rascunho da pessoa", r.draft()));
        return run("message", user, false, () ->
            gemini.generateJson(Prompts.MESSAGE, u.toString(), schema(prop("text", "STRING")), Dtos.MessageResult.class));
    }

    Dtos.GlossaryResult glossary(String user, Dtos.GlossaryRequest r) {
        return run("glossary", user, false, () ->
            gemini.generateJson(Prompts.GLOSSARY, Prompts.wrap("Termo", r.term()),
                schema(prop("explanation", "STRING"), prop("example", "STRING")), Dtos.GlossaryResult.class));
    }

    byte[] tts(String user, Dtos.TtsRequest r) {
        return run("tts", user, true, () -> gemini.speak(r.text()));
    }

    /** Verifica chave e limite, mede duração e registra só metadados. */
    private <T> T run(String endpoint, String user, boolean tts, Supplier<T> call) {
        if (!props.configured()) {
            log.info("ai endpoint={} status=503 motivo=sem_chave", endpoint);
            throw AiException.unavailable();
        }
        long wait = limiter.tryAcquire((tts ? "tts:" : "text:") + user, tts ? props.ttsPerHour() : props.textPerHour());
        if (wait > 0) {
            log.info("ai endpoint={} status=429 motivo=limite_interno", endpoint);
            throw AiException.limit(wait);
        }
        long globalWait = quota.tryAcquire(tts);
        if (globalWait > 0) {
            log.info("ai endpoint={} status=429 motivo=limite_global", endpoint);
            throw AiException.limit(globalWait);
        }
        long t0 = System.nanoTime();
        try {
            T out = call.get();
            log.info("ai endpoint={} status=200 ms={}", endpoint, (System.nanoTime() - t0) / 1_000_000);
            return out;
        } catch (AiException e) {
            if (e.status == HttpStatus.TOO_MANY_REQUESTS) quota.blockAfterUpstreamLimit(tts);
            log.info("ai endpoint={} status={} ms={}", endpoint, e.status.value(), (System.nanoTime() - t0) / 1_000_000);
            throw e;
        }
    }

    // ---- esquemas (responseSchema do Gemini) ----

    private record Prop(String name, String type) {}

    private static Prop prop(String name, String type) {
        return new Prop(name, type);
    }

    private ObjectNode schema(Prop... props) {
        ObjectNode s = mapper.createObjectNode().put("type", "OBJECT");
        ObjectNode p = s.putObject("properties");
        var required = s.putArray("required");
        for (Prop pr : props) {
            ObjectNode n = p.putObject(pr.name());
            n.put("type", pr.type());
            if ("ARRAY".equals(pr.type())) n.putObject("items").put("type", "STRING");
            required.add(pr.name());
        }
        return s;
    }
}
