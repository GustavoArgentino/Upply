package br.com.upply.core;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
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
class AccountTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");

    @MockitoBean JwtDecoder decoder;
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired JdbcClient jdbc;

    private RequestPostProcessor as(AppUser u) {
        return jwt().jwt(j -> j.subject(u.id().toString()));
    }

    private void populate(AppUser u, String tag) throws Exception {
        mvc.perform(put("/api/profile").with(as(u)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"course\":\"curso-" + tag + "\",\"skills\":[\"java\"],\"onboardingCompleted\":true}"))
            .andExpect(status().isOk());
        mvc.perform(post("/api/resumes").with(as(u)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"cv-" + tag + "\",\"template\":\"classico\",\"accentColor\":\"#112233\","
                + "\"content\":{\"nome\":\"nome-" + tag + "\"}}")).andExpect(status().isCreated());
        mvc.perform(post("/api/jobs/saved").with(as(u)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"externalId\":\"ext-" + tag + "\",\"title\":\"vaga-" + tag
                + "\",\"url\":\"https://vagas.exemplo.com/" + tag + "\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/progress").with(as(u)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"kind\":\"module\",\"ref\":\"m-" + tag + "\",\"done\":true,\"payload\":{\"s\":1}}"))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/progress").with(as(u)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"kind\":\"module\",\"ref\":\"m-" + tag + "\",\"done\":false}"))
            .andExpect(status().isCreated());
    }

    private long count(String table, String col, UUID id) {
        return jdbc.sql("select count(*) from core." + table + " where " + col + " = :id")
            .param("id", id).query(Long.class).single();
    }

    /** app_user, profile, resume, saved_job, progress_event */
    private long[] counts(UUID id) {
        return new long[] {count("app_user", "id", id), count("profile", "user_id", id),
            count("resume", "user_id", id), count("saved_job", "user_id", id), count("progress_event", "user_id", id)};
    }

    @Test
    void exportTrazSoDadosDoUsuarioETudo() throws Exception {
        var a = users.upsert("acc-exp-a", "expa@teste.com", "Ana", "https://img.exemplo.com/a.png") /* foto descartada */;
        var b = users.upsert("acc-exp-b", "expb@teste.com", "Beto", null);
        populate(a, "A");
        populate(b, "B");
        mvc.perform(get("/api/account/export").with(as(a)))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", "attachment; filename=\"upply-meus-dados.json\""))
            .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
            .andExpect(jsonPath("$.exportedAt").exists())
            .andExpect(jsonPath("$.user.id").value(a.id().toString()))
            .andExpect(jsonPath("$.user.email").value("expa@teste.com"))
            .andExpect(jsonPath("$.user.name").value("Ana"))
            .andExpect(jsonPath("$.user.pictureUrl").doesNotExist())
            .andExpect(jsonPath("$.user.createdAt").exists())
            .andExpect(jsonPath("$.profile.course").value("curso-A"))
            .andExpect(jsonPath("$.profile.onboardingCompleted").value(true))
            .andExpect(jsonPath("$.resumes.length()").value(1))
            .andExpect(jsonPath("$.resumes[0].title").value("cv-A"))
            .andExpect(jsonPath("$.resumes[0].content.nome").value("nome-A"))
            .andExpect(jsonPath("$.savedJobs.length()").value(1))
            .andExpect(jsonPath("$.savedJobs[0].externalId").value("ext-A"))
            .andExpect(jsonPath("$.progress.length()").value(2))
            .andExpect(jsonPath("$.progress[0].ref").value("m-A"))
            .andExpect(jsonPath("$.progress[0].done").value(true))
            .andExpect(jsonPath("$.progress[0].payload.s").value(1))
            .andExpect(jsonPath("$.progress[0].createdAt").exists())
            .andExpect(jsonPath("$.progress[1].done").value(false))
            .andExpect(jsonPath("$.progress[?(@.ref=='m-B')]").isEmpty());
    }

    @Test
    void deleteRemoveTudoDeAEPreservaB() throws Exception {
        var a = users.upsert("acc-del-a", "dela@teste.com", "A", null);
        var b = users.upsert("acc-del-b", "delb@teste.com", "B", null);
        populate(a, "A");
        populate(b, "B");
        long[] cheio = {1, 1, 1, 1, 2};
        Assertions.assertArrayEquals(cheio, counts(a.id()));
        Assertions.assertArrayEquals(cheio, counts(b.id()));
        mvc.perform(delete("/api/account").with(as(a))).andExpect(status().isNoContent());
        Assertions.assertArrayEquals(new long[] {0, 0, 0, 0, 0}, counts(a.id()));
        Assertions.assertArrayEquals(cheio, counts(b.id()));
        mvc.perform(get("/api/me").with(as(a))).andExpect(status().isNotFound());
        mvc.perform(get("/api/me").with(as(b))).andExpect(status().isOk());
        mvc.perform(delete("/api/account").with(as(a))).andExpect(status().isNotFound());
        mvc.perform(get("/api/account/export").with(as(a))).andExpect(status().isNotFound());
    }

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(delete("/api/account")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/account/export")).andExpect(status().isUnauthorized());
    }
}
