package br.com.upply.ai;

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

@SpringBootTest(properties = "upply.gemini.api-key=")
@AutoConfigureMockMvc
class AiNoKeyTest {
    @MockitoBean JwtDecoder decoder;
    @Autowired MockMvc mvc;

    @Test
    void semChaveRetorna503EStatusNaoConfigurado() throws Exception {
        mvc.perform(get("/api/ai/status").with(jwt())).andExpect(status().isOk())
            .andExpect(jsonPath("$.configured").value(false))
            .andExpect(jsonPath("$.textModel").value("gemini-3.5-flash-lite"))
            .andExpect(jsonPath("$.ttsModel").value("gemini-3.8-flash-tts"));
        mvc.perform(post("/api/ai/chat").with(jwt()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"messages\":[{\"role\":\"user\",\"content\":\"oi\"}]}"))
            .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.error").value("ia_indisponivel"));
        mvc.perform(post("/api/ai/tts").with(jwt()).contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"oi\"}"))
            .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.error").value("ia_indisponivel"));
        mvc.perform(get("/api/ping").with(jwt())).andExpect(jsonPath("$.externalConfigured").value(false));
    }
}
