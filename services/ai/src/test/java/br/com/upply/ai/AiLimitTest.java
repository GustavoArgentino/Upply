package br.com.upply.ai;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
class AiLimitTest {
    static final FakeGemini fake = new FakeGemini();

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("upply.gemini.base-url", fake::baseUrl);
        r.add("upply.gemini.api-key", () -> "k");
        r.add("upply.gemini.text-per-hour", () -> "2");
        r.add("upply.gemini.tts-per-hour", () -> "1");
        r.add("upply.gemini.text-per-day", () -> "6");
        r.add("upply.gemini.tts-per-day", () -> "100");
    }

    @AfterAll
    static void stop() {
        fake.server.stop(0);
    }

    @MockitoBean JwtDecoder decoder;
    @Autowired MockMvc mvc;
    @Autowired GlobalQuota quota;

    static RequestPostProcessor as(String sub) {
        return jwt().jwt(j -> j.subject(sub));
    }

    void gloss(String sub, int expected) throws Exception {
        fake.body = FakeGemini.text("{\"explanation\":\"e\",\"example\":\"x\"}");
        var res = mvc.perform(post("/api/ai/glossary").with(as(sub)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"term\":\"CLT\"}")).andExpect(status().is(expected));
        if (expected == 429) {
            res.andExpect(jsonPath("$.error").value("limite")).andExpect(header().exists("Retry-After"));
        }
    }

    @Test
    void limiteTextoPorUsuario() throws Exception {
        gloss("u1", 200);
        gloss("u1", 200);
        int before = fake.calls.get();
        gloss("u1", 429); // N+1
        org.junit.jupiter.api.Assertions.assertEquals(before, fake.calls.get(), "não deve chamar o Gemini");
        gloss("u2", 200); // outro usuário não é afetado
    }

    @Test
    void limiteTtsSeparadoDoTexto() throws Exception {
        fake.body = FakeGemini.audio(new byte[100]);
        mvc.perform(post("/api/ai/tts").with(as("u3")).contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"oi\"}"))
            .andExpect(status().isOk());
        mvc.perform(post("/api/ai/tts").with(as("u3")).contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"oi\"}"))
            .andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
        gloss("u3", 200); // texto ainda livre
    }

    @Test
    void limiteGlobalDiarioEChecadoAntesDoGemini() throws Exception {
        quota.reset();
        for (int i = 0; i < 6; i++) gloss("g" + i, 200);
        int before = fake.calls.get();
        gloss("g-outro", 429); // usuario novo, mas o global estourou
        org.junit.jupiter.api.Assertions.assertEquals(before, fake.calls.get(), "não deve chamar o Gemini");
        quota.reset();
    }

    @Test
    void gemini429BloqueiaPorBackoffSemInsistir() throws Exception {
        quota.reset();
        fake.status = 429;
        fake.body = "{}";
        mvc.perform(post("/api/ai/glossary").with(as("b1")).contentType(MediaType.APPLICATION_JSON).content("{\"term\":\"CLT\"}"))
            .andExpect(status().isTooManyRequests());
        fake.status = 200;
        int before = fake.calls.get();
        var res = mvc.perform(post("/api/ai/glossary").with(as("b2")).contentType(MediaType.APPLICATION_JSON).content("{\"term\":\"CLT\"}"))
            .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.error").value("limite")).andReturn();
        org.junit.jupiter.api.Assertions.assertEquals(before, fake.calls.get(), "não deve insistir no Gemini");
        long ra = Long.parseLong(res.getResponse().getHeader("Retry-After"));
        org.junit.jupiter.api.Assertions.assertTrue(ra > 290 && ra <= 300);
        quota.reset();
    }
}
