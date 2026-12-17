package br.com.upply.opportunities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

/** Teto mensal e bloqueio quando o provedor informa 0 requisições restantes. */
@SpringBootTest
@AutoConfigureMockMvc
class OppCapTest {
    static final FakeJSearch fake = new FakeJSearch();

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("upply.jsearch.base-url", fake::baseUrl);
        r.add("upply.jsearch.api-key", () -> "k");
        r.add("upply.jsearch.per-hour", () -> "1000");
        r.add("upply.jsearch.per-day", () -> "1000");
        r.add("upply.jsearch.per-month", () -> "1000");
        r.add("upply.jsearch.monthly-cap", () -> "2");
    }

    @AfterAll
    static void stop() {
        fake.server.stop(0);
    }

    @MockitoBean JwtDecoder decoder;
    @Autowired MockMvc mvc;

    org.springframework.test.web.servlet.ResultActions search(String q) throws Exception {
        return mvc.perform(post("/api/opportunities/search").with(jwt().jwt(j -> j.subject("u")))
            .contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"" + q + "\"}"));
    }

    @Test
    void tetoMensalContaSoChamadasAoProvedor() throws Exception {
        search("aaa").andExpect(status().isOk());
        search("aaa").andExpect(status().isOk()).andExpect(jsonPath("$.cached").value(true)); // não conta
        search("bbb").andExpect(status().isOk());
        assertEquals(2, fake.calls.get());
        search("ccc").andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.error").value("limite"))
            .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.containsString("mensal")));
        assertEquals(2, fake.calls.get());
        search("aaa").andExpect(status().isOk()).andExpect(jsonPath("$.cached").value(true)); // cache segue servindo
    }
}
