package br.com.upply.opportunities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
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
import org.springframework.test.web.servlet.ResultActions;

/** Limites por usuario (dia), cursor assinado e normalizacao da chave de cache. */
@SpringBootTest
@AutoConfigureMockMvc
class OppUserLimitTest {
    static final FakeJSearch fake = new FakeJSearch();

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("upply.jsearch.base-url", fake::baseUrl);
        r.add("upply.jsearch.api-key", () -> "k");
        r.add("upply.jsearch.per-hour", () -> "1000");
        r.add("upply.jsearch.per-day", () -> "3");
        r.add("upply.jsearch.per-month", () -> "1000");
        r.add("upply.jsearch.monthly-cap", () -> "1000");
    }

    @AfterAll
    static void stop() {
        fake.server.stop(0);
    }

    @MockitoBean JwtDecoder decoder;
    @Autowired MockMvc mvc;

    ResultActions search(String sub, String json) throws Exception {
        return mvc.perform(post("/api/opportunities/search").with(jwt().jwt(j -> j.subject(sub)))
            .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void limiteDiarioContaTambemCacheHitMasNaoOGlobal() throws Exception {
        String q = "{\"query\":\"limite diario\"}";
        search("d1", q).andExpect(status().isOk());
        search("d1", q).andExpect(status().isOk()).andExpect(jsonPath("$.cached").value(true));
        search("d1", q).andExpect(status().isOk());
        int calls = fake.calls.get();
        search("d1", q).andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.error").value("limite"))
            .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.containsString("diário")))
            .andExpect(header().exists("Retry-After"));
        assertEquals(calls, fake.calls.get());
        search("d2", q).andExpect(status().isOk()); // outro usuário não é afetado
    }

    @Test
    void cursorSoValeParaQuemRecebeuEComAssinaturaValida() throws Exception {
        String body = search("c1", "{\"query\":\"cursor assinado\"}").andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String cur = JsonPath.read(body, "$.nextCursor");
        String req = "{\"query\":\"cursor assinado\",\"cursor\":\"";
        search("c1", req + cur + "\"}").andExpect(status().isOk());
        // outro usuário
        search("c2", req + cur + "\"}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos[0]").value("cursor"));
        // sem assinatura, adulterado, truncado
        search("c1", req + "CURSOR-1\"}").andExpect(status().isBadRequest());
        search("c1", req + "ADULTERADO" + cur.substring(5) + "\"}").andExpect(status().isBadRequest());
        search("c1", req + cur.substring(0, cur.length() - 3) + "\"}").andExpect(status().isBadRequest());
        search("c1", req + cur + ".\"}").andExpect(status().isBadRequest());
        search("c1", req + ".\"}").andExpect(status().isBadRequest());
    }

    @Test
    void chaveDeCacheNormalizaCaixaAcentosEEspacos() {
        assertEquals("sao paulo", OpportunitiesService.cacheKey("  São\t PAULO \n"));
        assertEquals(OpportunitiesService.cacheKey("Analista de Informática"),
            OpportunitiesService.cacheKey("analista   de informatica"));
    }

    @Test
    void cursorSignerLigadoAoSub() {
        var s = new CursorSigner();
        String c = s.sign("a", "xyz");
        assertEquals("xyz", s.verify("a", c).orElseThrow());
        assertFalse(s.verify("b", c).isPresent());
        assertTrue(c.length() - "xyz".length() == CursorSigner.OVERHEAD);
        assertFalse(new CursorSigner().verify("a", c).isPresent()); // outro segredo (outra partida)
    }

    static final class MutableClock extends Clock {
        Instant now;

        MutableClock(String iso) {
            now = Instant.parse(iso);
        }

        @Override public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override public Clock withZone(ZoneId z) {
            return this;
        }

        @Override public Instant instant() {
            return now;
        }
    }

    @Test
    void limitesDiaMesEHoraComRelogioControlado() {
        var clock = new MutableClock("2026-11-28T10:00:00Z");
        var props = new JSearchProperties("k", null, null, null, null, 2, 3, 4, null, null, null, null);
        var l = new UserLimits(clock, props);
        l.acquire("u");
        l.acquire("u");
        var hour = assertThrows(OppException.class, () -> l.acquire("u")); // hora = 2
        assertTrue(hour.detail.contains("nesta hora"));
        assertEquals(3600L, hour.retryAfterSeconds);
        clock.now = clock.now.plusSeconds(3601);
        l.acquire("u"); // dia = 3
        clock.now = clock.now.plusSeconds(3601 * 2);
        var day = assertThrows(OppException.class, () -> l.acquire("u"));
        assertTrue(day.detail.contains("diário"));
        clock.now = Instant.parse("2026-11-29T00:00:00Z"); // dia novo, mês acumulou 3 de 4
        l.acquire("u");
        clock.now = Instant.parse("2026-11-30T00:00:00Z");
        var month = assertThrows(OppException.class, () -> l.acquire("u")); // mês = 4
        assertTrue(month.detail.contains("mensal"));
        assertEquals(24 * 3600L, month.retryAfterSeconds); // até 01/12 00:00 UTC
        clock.now = Instant.parse("2026-12-01T00:00:00Z");
        l.acquire("u");
        l.acquire("outro");
    }
}
