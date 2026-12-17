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

@SpringBootTest(properties = {"upply.internal-api-key=test-key", "upply.progress.max-events=3"})
@AutoConfigureMockMvc
@Testcontainers
class ProgressCapTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");

    @MockitoBean JwtDecoder decoder;
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    private RequestPostProcessor as(AppUser u) {
        return jwt().jwt(j -> j.subject(u.id().toString()));
    }

    private org.springframework.test.web.servlet.ResultActions send(AppUser u, int i) throws Exception {
        return mvc.perform(post("/api/progress").with(as(u)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"kind\":\"module\",\"ref\":\"m" + i + "\",\"done\":true}"));
    }

    @Test
    void acimaDoTetoRetorna429EOutroUsuarioNaoEhAfetado() throws Exception {
        var a = users.upsert("cap-a", "capa@teste.com", "A", null);
        var b = users.upsert("cap-b", "capb@teste.com", "B", null);
        for (int i = 0; i < 3; i++) {
            send(a, i).andExpect(status().isCreated());
        }
        send(a, 3).andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.error").value("limite_progresso"));
        send(a, 4).andExpect(status().isTooManyRequests());
        mvc.perform(get("/api/progress/history").with(as(a))).andExpect(jsonPath("$.length()").value(3));
        send(b, 0).andExpect(status().isCreated());
    }
}
