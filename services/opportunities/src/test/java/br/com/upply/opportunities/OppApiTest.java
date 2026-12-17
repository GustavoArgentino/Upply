package br.com.upply.opportunities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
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

@SpringBootTest
@AutoConfigureMockMvc
class OppApiTest {
    static final FakeJSearch fake = new FakeJSearch();
    static final String KEY = "SECRET-KEY-123";

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("upply.jsearch.base-url", fake::baseUrl);
        r.add("upply.jsearch.api-key", () -> KEY);
        r.add("upply.jsearch.per-hour", () -> "1000");
        r.add("upply.jsearch.per-day", () -> "1000");
        r.add("upply.jsearch.per-month", () -> "1000");
        r.add("upply.jsearch.monthly-cap", () -> "1000");
    }

    @AfterAll
    static void stop() {
        fake.server.stop(0);
    }

    @MockitoBean JwtDecoder decoder;
    @Autowired MockMvc mvc;

    @BeforeEach
    void before() {
        fake.reset();
    }

    org.springframework.test.web.servlet.ResultActions search(String json) throws Exception {
        return mvc.perform(post("/api/opportunities/search").with(jwt().jwt(j -> j.subject("u-api")))
            .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void semJwtRetorna401() throws Exception {
        mvc.perform(get("/api/opportunities/status")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/opportunities/search").contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"java\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void statusConfiguradoEPingUnificado() throws Exception {
        mvc.perform(get("/api/opportunities/status").with(jwt())).andExpect(status().isOk())
            .andExpect(jsonPath("$.configured").value(true));
        mvc.perform(get("/api/ping").with(jwt())).andExpect(jsonPath("$.externalConfigured").value(true));
    }

    @Test
    void buscaMapeiaEEnviaChaveSoNoCabecalho() throws Exception {
        search("{\"query\":\"desenvolvedor java\",\"type\":\"internship\",\"modality\":\"remote\"}").andExpect(status().isOk())
            .andExpect(jsonPath("$.cached").value(false)).andExpect(jsonPath("$.nextCursor").value(org.hamcrest.Matchers.startsWith("CURSOR-1.")))
            .andExpect(jsonPath("$.results.length()").value(0)); // vaga "presencial" não é remota
        assertEquals("/search-v2", fake.lastPath);
        assertEquals(KEY, fake.lastKeyHeader);
        assertEquals("jsearch.p.rapidapi.com", fake.lastHostHeader);
        String q = java.net.URLDecoder.decode(fake.lastQuery, java.nio.charset.StandardCharsets.UTF_8);
        assertFalse(fake.lastQuery.contains(KEY));
        assertTrue(q.contains("query=desenvolvedor java Brasil"), q);
        assertTrue(q.contains("country=br") && q.contains("language=pt"), q);
        assertFalse(q.contains("cursor") || q.contains("page=") || q.contains("employment_types") || q.contains("work_from_home"), q);
    }

    @Test
    void buscaRetornaVagaMapeada() throws Exception {
        search("{\"query\":\"analista\",\"location\":\"Campinas\"}").andExpect(status().isOk())
            .andExpect(jsonPath("$.results[0].id").value("j1"))
            .andExpect(jsonPath("$.results[0].postedText").value("há 2 dias"))
            .andExpect(jsonPath("$.results[0].title").value("Desenvolvedor Java"))
            .andExpect(jsonPath("$.results[0].applyUrl").value("https://empresa.com.br/vaga/1"))
            .andExpect(jsonPath("$.results[0].type").value("full_time"))
            .andExpect(jsonPath("$.results[0].modality").value("onsite"))
            .andExpect(jsonPath("$.results[0].snippet").value("Atuação presencial no time."));
        assertTrue(java.net.URLDecoder.decode(fake.lastQuery, java.nio.charset.StandardCharsets.UTF_8).contains("analista Campinas"));
    }

    @Test
    void jovemAprendizNaQueryEFiltroLocal() throws Exception {
        fake.body = FakeJSearch.response(FakeJSearch.job("a1", "Jovem Aprendiz Financeiro", "https://x.com.br/a1"),
            FakeJSearch.job("a2", "Contador", "https://x.com.br/a2"));
        search("{\"query\":\"financeiro\",\"type\":\"apprenticeship\"}").andExpect(status().isOk())
            .andExpect(jsonPath("$.results.length()").value(1)).andExpect(jsonPath("$.results[0].id").value("a1"));
        assertTrue(java.net.URLDecoder.decode(fake.lastQuery, java.nio.charset.StandardCharsets.UTF_8).contains("jovem aprendiz financeiro Brasil"));
        assertFalse(fake.lastQuery.contains("employment_types"));
    }

    @Test
    void descartaVagaSemLinkSeguro() throws Exception {
        fake.body = FakeJSearch.response(FakeJSearch.job("s1", "Insegura", "http://x.com/1"),
            FakeJSearch.job("s2", "Segura", "https://x.com.br/2"));
        search("{\"query\":\"links seguros\"}").andExpect(jsonPath("$.results.length()").value(1))
            .andExpect(jsonPath("$.results[0].id").value("s2"));
    }

    @Test
    void segundaBuscaIgualVemDoCache() throws Exception {
        String first = search("{\"query\":\"Cache Teste\"}").andExpect(jsonPath("$.cached").value(false))
            .andReturn().getResponse().getContentAsString();
        String next = com.jayway.jsonpath.JsonPath.read(first, "$.nextCursor");
        assertEquals(1, fake.calls.get());
        search("{\"query\":\"  CACHÉ   tèste \",\"location\":\"brasil\",\"type\":\"any\"}")
            .andExpect(status().isOk()).andExpect(jsonPath("$.cached").value(true))
            .andExpect(jsonPath("$.results[0].id").value("j1"));
        assertEquals(1, fake.calls.get());
        search("{\"query\":\"cache teste\",\"cursor\":\"" + next + "\"}").andExpect(jsonPath("$.cached").value(false)); // outro cursor
        assertEquals(2, fake.calls.get());
    }

    @Test
    void cursorEPassadoAoProvedorEDevolvidoNaProximaPagina() throws Exception {
        String cur = "AbC+/=_-" + "z".repeat(800);
        fake.body = FakeJSearch.responseWithCursor("NEXT-2", FakeJSearch.job("p1", "Vaga p1", "https://x.com.br/p1"));
        String r1 = search("{\"query\":\"paginacao\"}").andExpect(jsonPath("$.nextCursor").value(org.hamcrest.Matchers.startsWith("NEXT-2.")))
            .andReturn().getResponse().getContentAsString();
        String next2 = com.jayway.jsonpath.JsonPath.read(r1, "$.nextCursor");
        fake.body = FakeJSearch.responseWithCursor(cur, FakeJSearch.job("p1", "Vaga p1", "https://x.com.br/p1"));
        String r2 = search("{\"query\":\"paginacao\",\"cursor\":\"" + next2 + "\"}").andExpect(status().isOk())
            .andExpect(jsonPath("$.cached").value(false)).andReturn().getResponse().getContentAsString();
        assertTrue(fake.lastQuery.contains("cursor=NEXT-2"), fake.lastQuery);
        String signedBig = com.jayway.jsonpath.JsonPath.read(r2, "$.nextCursor");
        assertTrue(signedBig.length() <= 4000);
        search("{\"query\":\"paginacao\",\"cursor\":\"" + signedBig + "\"}").andExpect(status().isOk());
        assertTrue(fake.lastQuery.contains("cursor=AbC%2B%2F%3D_-zzz"), fake.lastQuery);
        fake.body = FakeJSearch.responseWithCursor(null, FakeJSearch.job("p2", "Vaga p2", "https://x.com.br/p2"));
        search("{\"query\":\"paginacao dois\",\"cursor\":\"" + next2 + "\"}").andExpect(jsonPath("$.nextCursor").doesNotExist())
            .andExpect(jsonPath("$.results[0].id").value("p2"));
    }

    @Test
    void amostraRealComJobUidEPostedText() throws Exception {
        fake.body = FakeJSearch.sample();
        search("{\"query\":\"jovem aprendiz\",\"location\":\"Sao Paulo\"}").andExpect(status().isOk())
            .andExpect(jsonPath("$.results.length()").value(3))
            .andExpect(jsonPath("$.results[0].id").value("DPmfDOWm5NdDADx6AAAAAA=="))
            .andExpect(jsonPath("$.results[0].postedText").value("há 17 horas"))
            .andExpect(jsonPath("$.results[0].postedAt").doesNotExist())
            .andExpect(jsonPath("$.nextCursor").isString());
    }

    @Test
    void remainingDoProvedorApareceNoStatus() throws Exception {
        fake.remaining = "42";
        fake.limit = "200";
        search("{\"query\":\"remaining info\"}").andExpect(status().isOk());
        mvc.perform(get("/api/opportunities/status").with(jwt())).andExpect(jsonPath("$.remaining").value(42))
            .andExpect(jsonPath("$.limit").value(200));
    }

    @Test
    void provedor429ViraLimiteComRetryAfter() throws Exception {
        fake.status = 429;
        fake.retryAfter = "30";
        fake.body = "{\"message\":\"PROVIDER-RAW-BODY " + KEY + "\"}";
        var res = search("{\"query\":\"erro 429\"}").andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.error").value("limite")).andExpect(header().string("Retry-After", "30")).andReturn();
        String out = res.getResponse().getContentAsString();
        assertFalse(out.contains("PROVIDER-RAW-BODY") || out.contains(KEY), out);
    }

    @Test
    void provedor5xxEJsonInvalidoViram503SemVazar() throws Exception {
        fake.status = 500;
        fake.body = "{\"message\":\"PROVIDER-RAW-BODY " + KEY + "\"}";
        var res = search("{\"query\":\"erro 500\"}").andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.error").value("indisponivel")).andReturn();
        String out = res.getResponse().getContentAsString();
        assertFalse(out.contains("PROVIDER-RAW-BODY") || out.contains(KEY), out);
        // 200 com corpo ilegível ou sem "data" também é indisponível
        fake.status = 200;
        fake.body = "nao e json";
        search("{\"query\":\"erro json\"}").andExpect(status().isServiceUnavailable());
        fake.body = "{\"status\":\"OK\",\"data\":[]}"; // formato antigo (data array)
        search("{\"query\":\"erro formato\"}").andExpect(status().isServiceUnavailable());
        fake.body = "{\"status\":\"ERROR\",\"error\":{\"message\":\"x\"}}";
        search("{\"query\":\"erro status\"}").andExpect(status().isServiceUnavailable());
    }

    @Test
    void falhaNaoEhCacheada() throws Exception {
        fake.status = 500;
        search("{\"query\":\"retry apos falha\"}").andExpect(status().isServiceUnavailable());
        fake.status = 200;
        search("{\"query\":\"retry apos falha\"}").andExpect(status().isOk()).andExpect(jsonPath("$.cached").value(false));
    }

    @Test
    void validacaoRetorna400ComNomesDeCampos() throws Exception {
        search("{\"query\":\"a\"}").andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("requisicao_invalida")).andExpect(jsonPath("$.campos[0]").value("query"));
        search("{\"query\":\"   \"}").andExpect(status().isBadRequest());
        search("{\"query\":\"" + "x".repeat(121) + "\"}").andExpect(status().isBadRequest());
        var res = search("{\"query\":\"java\",\"location\":\"" + "l".repeat(81) + "\",\"type\":\"SEGREDO\",\"modality\":\"x\",\"cursor\":\"\\u0001ruim\"}")
            .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();
        assertTrue(res.contains("location") && res.contains("type") && res.contains("modality") && res.contains("cursor"), res);
        assertFalse(res.contains("SEGREDO"), res);
        search("{}").andExpect(status().isBadRequest());
        search("{\"query\":\"java\",\"cursor\":\"" + "c".repeat(4001) + "\"}").andExpect(status().isBadRequest());
        assertEquals(0, fake.calls.get());
    }
}
