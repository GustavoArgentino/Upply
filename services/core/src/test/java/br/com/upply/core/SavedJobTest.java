package br.com.upply.core;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = "upply.internal-api-key=test-key")
@AutoConfigureMockMvc
@Testcontainers
class SavedJobTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");

    @MockitoBean JwtDecoder decoder;
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    private RequestPostProcessor as(AppUser u) {
        return jwt().jwt(j -> j.subject(u.id().toString()));
    }

    private static String body(String ext, String url) {
        return "{\"externalId\":\"" + ext + "\",\"title\":\"Dev Java\",\"company\":\"Acme\","
            + "\"location\":\"Remoto\",\"url\":\"" + url + "\",\"source\":\"adzuna\"}";
    }

    private ResultActions postJob(AppUser u, String json) throws Exception {
        return mvc.perform(post("/api/jobs/saved").with(as(u)).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String save(AppUser u, String ext) throws Exception {
        var res = postJob(u, body(ext, "https://vagas.exemplo.com/" + ext)).andExpect(status().isCreated()).andReturn();
        return JsonPath.read(res.getResponse().getContentAsString(), "$.id");
    }

    @Test
    void salvarListarRemover() throws Exception {
        var u = users.upsert("sj-crud", "sjcrud@teste.com", "C", null);
        postJob(u, body("ext-1", "https://vagas.exemplo.com/1"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.externalId").value("ext-1"))
            .andExpect(jsonPath("$.title").value("Dev Java"))
            .andExpect(jsonPath("$.company").value("Acme"))
            .andExpect(jsonPath("$.location").value("Remoto"))
            .andExpect(jsonPath("$.url").value("https://vagas.exemplo.com/1"))
            .andExpect(jsonPath("$.source").value("adzuna"))
            .andExpect(jsonPath("$.savedAt").exists());
        String id2 = save(u, "ext-2");
        mvc.perform(get("/api/jobs/saved").with(as(u)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].externalId").value("ext-2"))
            .andExpect(jsonPath("$[1].externalId").value("ext-1"));
        mvc.perform(delete("/api/jobs/saved/" + id2).with(as(u))).andExpect(status().isNoContent());
        mvc.perform(delete("/api/jobs/saved/" + id2).with(as(u))).andExpect(status().isNotFound());
        mvc.perform(get("/api/jobs/saved").with(as(u))).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void camposOpcionaisAusentes() throws Exception {
        var u = users.upsert("sj-opt", "sjopt@teste.com", "O", null);
        postJob(u, "{\"externalId\":\"x\",\"title\":\"T\",\"url\":\"https://a.com/x\"}")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.company").doesNotExist());
    }

    @Test
    void mesmoExternalIdEhIdempotente() throws Exception {
        var u = users.upsert("sj-idem", "sjidem@teste.com", "I", null);
        String id = save(u, "dup");
        postJob(u, body("dup", "https://vagas.exemplo.com/outra"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.url").value("https://vagas.exemplo.com/dup"));
        mvc.perform(get("/api/jobs/saved").with(as(u))).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void mesmoExternalIdEmDoisUsuariosNaoConflita() throws Exception {
        var a = users.upsert("sj-two-a", "sjtwoa@teste.com", "A", null);
        var b = users.upsert("sj-two-b", "sjtwob@teste.com", "B", null);
        String ida = save(a, "comum");
        String idb = save(b, "comum");
        Assertions.assertNotEquals(ida, idb);
        mvc.perform(get("/api/jobs/saved").with(as(a))).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/jobs/saved").with(as(b))).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void limiteDeCem() throws Exception {
        var u = users.upsert("sj-limit", "sjlimit@teste.com", "L", null);
        for (int i = 0; i < 100; i++) {
            save(u, "job-" + i);
        }
        postJob(u, body("job-101", "https://vagas.exemplo.com/101")).andExpect(status().isConflict());
        // idempotência continua valendo no limite
        postJob(u, body("job-5", "https://vagas.exemplo.com/5")).andExpect(status().isOk());
        mvc.perform(get("/api/jobs/saved").with(as(u))).andExpect(jsonPath("$.length()").value(100));
    }

    @Test
    void validacoesRetornam400() throws Exception {
        var u = users.upsert("sj-val", "sjval@teste.com", "V", null);
        String[] urls = {
            "http://vagas.exemplo.com/1", "javascript:alert(1)", "ftp://vagas.exemplo.com/1",
            "https://127.0.0.1/x", "https://192.168.0.10/x", "https://8.8.8.8/x", "https://[::1]/x",
            "https://localhost/x", "https://intranet/x", "https://127.1/x", "https://user:pw@vagas.exemplo.com/x",
            "https://0x7f.0x0.0x0.0x1/x", "https://2130706433/x", "https://0177.0.0.1/x", "https://127.0.1/x",
            "https://a.b.123/x", "https://exemplo.c/x", "https://exemplo.c0m/x", "https://-a.com/x", "https://a_b.com/x",
            "https://", "//vagas.exemplo.com/x", "vagas.exemplo.com", "https://a.com/" + "x".repeat(1000),
        };
        for (String url : urls) {
            postJob(u, body("e", url)).andExpect(status().isBadRequest());
        }
        String ok = "https://vagas.exemplo.com/1";
        postJob(u, body("", ok)).andExpect(status().isBadRequest());
        postJob(u, body("x".repeat(201), ok)).andExpect(status().isBadRequest());
        postJob(u, body("a\\u0000b", ok)).andExpect(status().isBadRequest());
        postJob(u, "{\"externalId\":\"e\",\"url\":\"" + ok + "\"}").andExpect(status().isBadRequest());
        postJob(u, "{\"externalId\":\"e\",\"title\":\"a\\nb\",\"url\":\"" + ok + "\"}").andExpect(status().isBadRequest());
        postJob(u, "{\"externalId\":\"e\",\"title\":\"T\"}").andExpect(status().isBadRequest());
        postJob(u, "{\"externalId\":\"e\",\"title\":\"T\",\"url\":\"" + ok + "\",\"source\":\"" + "s".repeat(101)
            + "\"}").andExpect(status().isBadRequest());
        mvc.perform(get("/api/jobs/saved").with(as(u))).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void isolamentoEntreUsuarios() throws Exception {
        var a = users.upsert("sj-a", "sja@teste.com", "A", null);
        var b = users.upsert("sj-b", "sjb@teste.com", "B", null);
        String id = save(a, "privada");
        mvc.perform(get("/api/jobs/saved").with(as(b)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(delete("/api/jobs/saved/" + id).with(as(b))).andExpect(status().isNotFound());
        mvc.perform(delete("/api/jobs/saved/nao-e-uuid").with(as(b))).andExpect(status().isNotFound());
        mvc.perform(get("/api/jobs/saved").with(as(a)))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(id));
    }

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get("/api/jobs/saved")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/jobs/saved").contentType(MediaType.APPLICATION_JSON)
            .content(body("e", "https://a.com/x"))).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/jobs/saved/00000000-0000-0000-0000-000000000000"))
            .andExpect(status().isUnauthorized());
    }
}
