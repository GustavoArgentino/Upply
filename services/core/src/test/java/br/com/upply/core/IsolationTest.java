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
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = "upply.internal-api-key=test-key")
@AutoConfigureMockMvc
@Testcontainers
class IsolationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");

    @MockitoBean JwtDecoder decoder; // a chave real não é necessária: jwt() injeta a autenticação
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    @Test
    void cadaUsuarioSoEnxergaOProprioPerfil() throws Exception {
        var a = users.upsert("sub-a", "a@teste.com", "Ana", null);
        var b = users.upsert("sub-b", "b@teste.com", "Bia", null);

        mvc.perform(get("/api/me").with(jwt().jwt(j -> j.subject(a.id().toString()))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("a@teste.com"));
        mvc.perform(get("/api/me").with(jwt().jwt(j -> j.subject(b.id().toString()))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("b@teste.com"));
    }

    @Test
    void upsertDescartaFotoELimitaTamanhos() throws Exception {
        String h = "X-Internal-Key";
        mvc.perform(post("/internal/users/upsert").header(h, "test-key").contentType(MediaType.APPLICATION_JSON)
                .content("{\"googleSub\":\"pic-1\",\"email\":\"pic1@teste.com\",\"name\":\"N\","
                    + "\"pictureUrl\":\"https://img.exemplo.com/a.png\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.pictureUrl").value(org.hamcrest.Matchers.nullValue()))
            .andExpect(jsonPath("$.name").value("N"));
        mvc.perform(post("/internal/users/upsert").header(h, "test-key").contentType(MediaType.APPLICATION_JSON)
                .content("{\"googleSub\":\"pic-2\",\"email\":\"pic2@teste.com\",\"name\":\"" + "n".repeat(201) + "\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/internal/users/upsert").header(h, "test-key").contentType(MediaType.APPLICATION_JSON)
                .content("{\"googleSub\":\"pic-3\",\"email\":\"pic3@teste.com\",\"pictureUrl\":\"" + "p".repeat(1001) + "\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void internoExigeChave() throws Exception {
        String body = "{\"googleSub\":\"x\",\"email\":\"x@teste.com\"}";
        mvc.perform(post("/internal/users/upsert").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/internal/users/upsert").header("X-Internal-Key", "test-key")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk());
    }
}
