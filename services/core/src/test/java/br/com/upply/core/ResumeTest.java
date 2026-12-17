package br.com.upply.core;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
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
class ResumeTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");

    @MockitoBean JwtDecoder decoder;
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    private RequestPostProcessor as(AppUser u) {
        return jwt().jwt(j -> j.subject(u.id().toString()));
    }

    private static String body(String title, String template, String color, String content) {
        return "{\"title\":\"" + title + "\",\"template\":\"" + template + "\",\"accentColor\":\"" + color
            + "\",\"content\":" + content + "}";
    }

    private static final String OK = body("CV 1", "moderno", "#AABBCC", "{\"name\":\"Ana\",\"skills\":[\"java\"]}");

    private String create(AppUser u, String json) throws Exception {
        var res = mvc.perform(post("/api/resumes").with(as(u)).contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isCreated()).andReturn();
        return JsonPath.read(res.getResponse().getContentAsString(), "$.id");
    }

    @Test
    void crudCompleto() throws Exception {
        var u = users.upsert("r-crud", "rcrud@teste.com", "C", null);
        String id = create(u, OK);

        mvc.perform(get("/api/resumes/" + id).with(as(u)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("CV 1"))
            .andExpect(jsonPath("$.template").value("moderno"))
            .andExpect(jsonPath("$.accentColor").value("#AABBCC"))
            .andExpect(jsonPath("$.content.skills[0]").value("java"))
            .andExpect(jsonPath("$.updatedAt").exists());

        mvc.perform(get("/api/resumes").with(as(u)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(id))
            .andExpect(jsonPath("$[0].content").doesNotExist());

        mvc.perform(put("/api/resumes/" + id).with(as(u)).contentType(MediaType.APPLICATION_JSON)
                .content(body("Novo", "minimalista", "#112233", "{\"x\":1}")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("Novo"))
            .andExpect(jsonPath("$.template").value("minimalista"))
            .andExpect(jsonPath("$.content.x").value(1))
            .andExpect(jsonPath("$.content.name").doesNotExist());

        mvc.perform(delete("/api/resumes/" + id).with(as(u))).andExpect(status().isNoContent());
        mvc.perform(get("/api/resumes/" + id).with(as(u))).andExpect(status().isNotFound());
        mvc.perform(get("/api/resumes").with(as(u))).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listaMaisRecentesPrimeiro() throws Exception {
        var u = users.upsert("r-order", "rorder@teste.com", "O", null);
        String first = create(u, body("Primeiro", "classico", "#000000", "{}"));
        create(u, body("Segundo", "classico", "#000000", "{}"));
        mvc.perform(put("/api/resumes/" + first).with(as(u)).contentType(MediaType.APPLICATION_JSON)
            .content(body("Primeiro editado", "classico", "#000000", "{}"))).andExpect(status().isOk());
        mvc.perform(get("/api/resumes").with(as(u)))
            .andExpect(jsonPath("$[0].title").value("Primeiro editado"))
            .andExpect(jsonPath("$[1].title").value("Segundo"));
    }

    @Test
    void limiteDeCinco() throws Exception {
        var u = users.upsert("r-limit", "rlimit@teste.com", "L", null);
        for (int i = 0; i < 5; i++) {
            create(u, OK);
        }
        mvc.perform(post("/api/resumes").with(as(u)).contentType(MediaType.APPLICATION_JSON).content(OK))
            .andExpect(status().isConflict());
        mvc.perform(get("/api/resumes").with(as(u))).andExpect(jsonPath("$.length()").value(5));
    }

    @Test
    void validacoesRetornam400() throws Exception {
        var u = users.upsert("r-val", "rval@teste.com", "V", null);
        String[] bad = {
            body("CV", "moderno", "AABBCC", "{}"),
            body("CV", "moderno", "#GGGGGG", "{}"),
            body("CV", "moderno", "#AABBC", "{}"),
            body("CV", "futurista", "#AABBCC", "{}"),
            body("", "moderno", "#AABBCC", "{}"),
            body("x".repeat(121), "moderno", "#AABBCC", "{}"),
            body("CV", "moderno", "#AABBCC", "{\"k\":\"" + "x".repeat(70_000) + "\"}"),
            body("CV", "moderno", "#AABBCC", "[1,2]"),
            "{\"template\":\"moderno\",\"accentColor\":\"#AABBCC\",\"content\":{}}",
        };
        for (String b : bad) {
            mvc.perform(post("/api/resumes").with(as(u)).contentType(MediaType.APPLICATION_JSON).content(b))
                .andExpect(status().isBadRequest());
        }
        String id = create(u, OK);
        mvc.perform(put("/api/resumes/" + id).with(as(u)).contentType(MediaType.APPLICATION_JSON)
                .content(body("CV", "moderno", "red", "{}")))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/resumes").with(as(u))).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void isolamentoEntreUsuarios() throws Exception {
        var a = users.upsert("r-a", "ra@teste.com", "A", null);
        var b = users.upsert("r-b", "rb@teste.com", "B", null);
        String id = create(a, OK);

        mvc.perform(get("/api/resumes").with(as(b)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/resumes/" + id).with(as(b))).andExpect(status().isNotFound());
        mvc.perform(put("/api/resumes/" + id).with(as(b)).contentType(MediaType.APPLICATION_JSON)
                .content(body("Hack", "classico", "#000000", "{}")))
            .andExpect(status().isNotFound());
        mvc.perform(delete("/api/resumes/" + id).with(as(b))).andExpect(status().isNotFound());
        mvc.perform(get("/api/resumes/nao-e-uuid").with(as(b))).andExpect(status().isNotFound());

        mvc.perform(get("/api/resumes/" + id).with(as(a)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("CV 1"))
            .andExpect(jsonPath("$.content.name").value("Ana"));
        // limite é por usuário: B não é afetado pelos currículos de A
        for (int i = 0; i < 4; i++) {
            create(a, OK);
        }
        create(b, OK);
    }

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get("/api/resumes")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/resumes").contentType(MediaType.APPLICATION_JSON).content(OK))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/resumes/00000000-0000-0000-0000-000000000000")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/resumes/00000000-0000-0000-0000-000000000000")).andExpect(status().isUnauthorized());
    }
}
