package br.com.upply.opportunities;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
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
class OppLimitTest {
    static final FakeJSearch fake = new FakeJSearch();

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("upply.jsearch.base-url", fake::baseUrl);
        r.add("upply.jsearch.api-key", () -> "k");
        r.add("upply.jsearch.per-hour", () -> "2");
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

    void search(String sub, String q, int expected) throws Exception {
        var res = mvc.perform(post("/api/opportunities/search").with(jwt().jwt(j -> j.subject(sub)))
            .contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"" + q + "\"}")).andExpect(status().is(expected));
        if (expected == 429) res.andExpect(jsonPath("$.error").value("limite")).andExpect(header().exists("Retry-After"));
    }

    @Test
    void limitePorUsuario() throws Exception {
        search("u1", "um", 200);
        search("u1", "dois", 200);
        int before = fake.calls.get();
        search("u1", "tres", 429); // N+1
        Assertions.assertEquals(before, fake.calls.get(), "não deve chamar o provedor");
        search("u2", "quatro", 200); // outro usuário não é afetado
    }
}
