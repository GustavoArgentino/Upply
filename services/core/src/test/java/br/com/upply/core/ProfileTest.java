package br.com.upply.core;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = "upply.internal-api-key=test-key")
@AutoConfigureMockMvc
@Testcontainers
class ProfileTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");

    @MockitoBean JwtDecoder decoder;
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    private RequestPostProcessor as(AppUser u) {
        return jwt().jwt(j -> j.subject(u.id().toString()));
    }

    private static final String BODY = """
        {"ageRange":"18-24","goal":"Estagio","course":"ADS",
         "interests":["dados","backend"],"skills":["java"],
         "extra":{"a":1,"nested":{"x":["y"]}},"onboardingCompleted":true}
        """;

    @Test
    void getSemPerfilDevolveVazio() throws Exception {
        var u = users.upsert("p-empty", "empty@teste.com", "E", null);
        mvc.perform(get("/api/profile").with(as(u)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.onboardingCompleted").value(false))
            .andExpect(jsonPath("$.interests").isEmpty())
            .andExpect(jsonPath("$.learnNow").isEmpty())
            .andExpect(jsonPath("$.goal").isEmpty())
            .andExpect(jsonPath("$.ageRange").isEmpty());
    }

    @Test
    void putDepoisGetDevolveMesmoConteudo() throws Exception {
        var u = users.upsert("p-rt", "rt@teste.com", "R", null);
        mvc.perform(put("/api/profile").with(as(u)).contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isOk()).andExpect(jsonPath("$.goal").value("Estagio"));
        mvc.perform(get("/api/profile").with(as(u)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ageRange").value("18-24"))
            .andExpect(jsonPath("$.course").value("ADS"))
            .andExpect(jsonPath("$.interests[0]").value("dados"))
            .andExpect(jsonPath("$.interests[1]").value("backend"))
            .andExpect(jsonPath("$.skills[0]").value("java"))
            .andExpect(jsonPath("$.seeking").isEmpty())
            .andExpect(jsonPath("$.extra.a").value(1))
            .andExpect(jsonPath("$.extra.nested.x[0]").value("y"))
            .andExpect(jsonPath("$.onboardingCompleted").value(true));
    }

    @Test
    void isolamentoEntreUsuarios() throws Exception {
        var a = users.upsert("p-a", "pa@teste.com", "A", null);
        var b = users.upsert("p-b", "pb@teste.com", "B", null);
        mvc.perform(put("/api/profile").with(as(a)).contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isOk());

        mvc.perform(get("/api/profile").with(as(b)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.goal").isEmpty())
            .andExpect(jsonPath("$.interests").isEmpty())
            .andExpect(jsonPath("$.onboardingCompleted").value(false));

        // userId no corpo é ignorado: o PUT de B grava só no perfil de B
        mvc.perform(put("/api/profile").with(as(b)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"goal\":\"Do B\",\"userId\":\"" + a.id() + "\"}"))
            .andExpect(status().isOk());

        mvc.perform(get("/api/profile").with(as(a)))
            .andExpect(jsonPath("$.goal").value("Estagio"))
            .andExpect(jsonPath("$.interests[0]").value("dados"));
        mvc.perform(get("/api/profile").with(as(b)))
            .andExpect(jsonPath("$.goal").value("Do B"));
    }

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get("/api/profile")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/profile").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void violacoesRetornam400() throws Exception {
        var u = users.upsert("p-big", "big@teste.com", "G", null);
        String items = IntStream.range(0, 31).mapToObj(i -> "\"i" + i + "\"").collect(Collectors.joining(","));
        mvc.perform(put("/api/profile").with(as(u)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"interests\":[" + items + "]}"))
            .andExpect(status().isBadRequest());
        mvc.perform(put("/api/profile").with(as(u)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"skills\":[\"" + "x".repeat(101) + "\"]}"))
            .andExpect(status().isBadRequest());
        mvc.perform(put("/api/profile").with(as(u)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"goal\":\"" + "x".repeat(301) + "\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(put("/api/profile").with(as(u)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"extra\":{\"k\":\"" + "x".repeat(9000) + "\"}}"))
            .andExpect(status().isBadRequest());
    }
}
