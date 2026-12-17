package br.com.upply.core;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
class ProgressTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");

    @MockitoBean JwtDecoder decoder;
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    private RequestPostProcessor as(AppUser u) {
        return jwt().jwt(j -> j.subject(u.id().toString()));
    }

    private void send(AppUser u, String json) throws Exception {
        mvc.perform(post("/api/progress").with(as(u)).contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isCreated());
    }

    @Test
    void toggleMantemHistoricoEEstadoAtualReflete() throws Exception {
        var u = users.upsert("pg-toggle", "pgt@teste.com", "T", null);
        mvc.perform(post("/api/progress").with(as(u)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"kind\":\"module\",\"ref\":\"m1\",\"done\":true,\"payload\":{\"score\":9}}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.kind").value("module"))
            .andExpect(jsonPath("$.ref").value("m1"))
            .andExpect(jsonPath("$.done").value(true))
            .andExpect(jsonPath("$.payload.score").value(9))
            .andExpect(jsonPath("$.updatedAt").exists());
        send(u, "{\"kind\":\"module\",\"ref\":\"m1\",\"done\":false}");
        send(u, "{\"kind\":\"checklist\",\"ref\":\"c1\",\"done\":true}");

        mvc.perform(get("/api/progress").with(as(u)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items.length()").value(2))
            .andExpect(jsonPath("$.items[0].ref").value("c1"))
            .andExpect(jsonPath("$.items[0].done").value(true))
            .andExpect(jsonPath("$.items[1].ref").value("m1"))
            .andExpect(jsonPath("$.items[1].done").value(false));

        mvc.perform(get("/api/progress/history").with(as(u)))
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].ref").value("c1"))
            .andExpect(jsonPath("$[1].done").value(false))
            .andExpect(jsonPath("$[2].done").value(true))
            .andExpect(jsonPath("$[2].payload.score").value(9));

        mvc.perform(get("/api/progress/history?limit=2").with(as(u)))
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void isolamentoEntreUsuarios() throws Exception {
        var a = users.upsert("pg-a", "pga@teste.com", "A", null);
        var b = users.upsert("pg-b", "pgb@teste.com", "B", null);
        send(a, "{\"kind\":\"test\",\"ref\":\"t1\",\"done\":true}");

        mvc.perform(get("/api/progress").with(as(b)))
            .andExpect(jsonPath("$.items.length()").value(0));
        mvc.perform(get("/api/progress/history").with(as(b)))
            .andExpect(jsonPath("$.length()").value(0));

        // mesmo (kind, ref) de B não interfere no estado de A
        send(b, "{\"kind\":\"test\",\"ref\":\"t1\",\"done\":false}");
        mvc.perform(get("/api/progress").with(as(a)))
            .andExpect(jsonPath("$.items.length()").value(1))
            .andExpect(jsonPath("$.items[0].done").value(true));
        mvc.perform(get("/api/progress").with(as(b)))
            .andExpect(jsonPath("$.items[0].done").value(false));
    }

    @Test
    void validacoesRetornam400() throws Exception {
        var u = users.upsert("pg-val", "pgv@teste.com", "V", null);
        String[] bad = {
            "{\"kind\":\"outro\",\"ref\":\"r\",\"done\":true}",
            "{\"ref\":\"r\",\"done\":true}",
            "{\"kind\":\"module\",\"done\":true}",
            "{\"kind\":\"module\",\"ref\":\"" + "x".repeat(101) + "\",\"done\":true}",
            "{\"kind\":\"module\",\"ref\":\"r\"}",
            "{\"kind\":\"module\",\"ref\":\"r\",\"done\":true,\"payload\":{\"k\":\"" + "x".repeat(5000) + "\"}}",
        };
        for (String b : bad) {
            mvc.perform(post("/api/progress").with(as(u)).contentType(MediaType.APPLICATION_JSON).content(b))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(get("/api/progress/history").with(as(u))).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get("/api/progress")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/progress/history")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/progress").contentType(MediaType.APPLICATION_JSON)
                .content("{\"kind\":\"module\",\"ref\":\"r\",\"done\":true}"))
            .andExpect(status().isUnauthorized());
    }
}
