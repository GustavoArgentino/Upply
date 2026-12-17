package br.com.upply.opportunities;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "upply.jsearch.api-key=")
@AutoConfigureMockMvc
class OppNoKeyTest {
    @MockitoBean JwtDecoder decoder;
    @Autowired MockMvc mvc;
    @Autowired JSearchProperties props;

    @Test
    void semChaveRetorna503EStatusNaoConfigurado() throws Exception {
        mvc.perform(get("/api/opportunities/status").with(jwt())).andExpect(status().isOk())
            .andExpect(jsonPath("$.configured").value(false)).andExpect(jsonPath("$.remaining").doesNotExist());
        mvc.perform(post("/api/opportunities/search").with(jwt()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"query\":\"java\"}"))
            .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.error").value("indisponivel"));
        mvc.perform(get("/api/ping").with(jwt())).andExpect(jsonPath("$.externalConfigured").value(false));
    }

    @Test
    void toStringNaoVazaChave() {
        var p = new JSearchProperties("TOP-SECRET", null, null, null, null, null, null, null, null, null, null, null);
        org.junit.jupiter.api.Assertions.assertFalse(p.toString().contains("TOP-SECRET"));
    }
}
