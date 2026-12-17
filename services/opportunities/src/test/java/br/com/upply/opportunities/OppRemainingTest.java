package br.com.upply.opportunities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

@SpringBootTest
@AutoConfigureMockMvc
class OppRemainingTest {
    static final FakeJSearch fake = new FakeJSearch();

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("upply.jsearch.base-url", fake::baseUrl);
        r.add("upply.jsearch.api-key", () -> "k");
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

    org.springframework.test.web.servlet.ResultActions search(String q) throws Exception {
        return mvc.perform(post("/api/opportunities/search").with(jwt().jwt(j -> j.subject("u")))
            .contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"" + q + "\"}"));
    }

    @Test
    void restantesZeroBloqueiaNovasChamadasAteOutroDia() throws Exception {
        fake.remaining = "0";
        search("primeira").andExpect(status().isOk()); // a resposta chegou; o 0 vale para as próximas
        assertEquals(1, fake.calls.get());
        search("segunda").andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.error").value("limite"))
            .andExpect(header().exists("Retry-After"));
        assertEquals(1, fake.calls.get());
        search("primeira").andExpect(status().isOk()).andExpect(jsonPath("$.cached").value(true));
        mvc.perform(get("/api/opportunities/status").with(jwt())).andExpect(jsonPath("$.remaining").value(0));
    }
}
