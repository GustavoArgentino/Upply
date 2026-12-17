package br.com.upply.bff;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.web.client.RestClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

class SecurityFiltersTest {

    @RestController
    static class Ping {
        @PostMapping("/api/x") String x() { return "ok"; }
        @PostMapping("/api/auth/y") String y() { return "ok"; }
    }

    private static MockMvc mvc(jakarta.servlet.Filter... f) {
        return MockMvcBuilders.standaloneSetup(new Ping()).addFilters(f).build();
    }

    private static final List<String> ORIGINS = List.of("http://localhost:5173");

    @Test
    void bodyLimitReturns413() throws Exception {
        MockMvc m = mvc(new SecurityConfig.BodyLimitFilter());
        m.perform(post("/api/x").content(new byte[300 * 1024])).andExpect(status().isPayloadTooLarge());
        m.perform(post("/api/x").content(new byte[1024])).andExpect(status().isOk());
    }

    @Test
    void csrfRules() throws Exception {
        MockMvc m = mvc(new SecurityConfig.CsrfHeaderFilter(ORIGINS));
        m.perform(post("/api/x")).andExpect(status().isForbidden());
        m.perform(post("/api/x").header("X-Upply-Client", "web")).andExpect(status().isOk());
        m.perform(post("/api/x").header("X-Upply-Client", "web").header("Sec-Fetch-Site", "cross-site"))
            .andExpect(status().isForbidden());
        m.perform(post("/api/x").header("X-Upply-Client", "web").header("Origin", "http://localhost:5173"))
            .andExpect(status().isOk());
        m.perform(post("/api/x").header("X-Upply-Client", "web").header("Origin", "http://evil.example"))
            .andExpect(status().isForbidden());
        m.perform(post("/api/x").header("X-Upply-Client", "web").header("Origin", "http://app.test:9000")
            .header("Host", "app.test:9000")).andExpect(status().isOk());
        m.perform(post("/api/x").header("X-Upply-Client", "web").header("Origin", "null"))
            .andExpect(status().isForbidden());
    }

    @Test
    void authRateLimitByIpWith429() throws Exception {
        MockMvc m = mvc(new SecurityConfig.RateLimitFilter(120, 3));
        for (int i = 0; i < 3; i++) m.perform(post("/api/auth/y")).andExpect(status().isOk());
        m.perform(post("/api/auth/y")).andExpect(status().isTooManyRequests())
            .andExpect(header().exists("Retry-After"));
    }

    @Test
    void trustProxyUsesForwardedIpOnlyFromLoopback() throws Exception {
        // sem trust-proxy: o X-Forwarded-For e ignorado, todos dividem o IP do proxy
        MockMvc off = mvc(new SecurityConfig.RateLimitFilter(120, 1, false));
        off.perform(post("/api/auth/y").header("X-Forwarded-For", "1.1.1.1")).andExpect(status().isOk());
        off.perform(post("/api/auth/y").header("X-Forwarded-For", "2.2.2.2")).andExpect(status().isTooManyRequests());
        // com trust-proxy e conexao do loopback: cada IP tem o seu limite
        MockMvc on = mvc(new SecurityConfig.RateLimitFilter(120, 1, true));
        on.perform(post("/api/auth/y").header("X-Forwarded-For", "1.1.1.1")).andExpect(status().isOk());
        on.perform(post("/api/auth/y").header("X-Forwarded-For", "2.2.2.2")).andExpect(status().isOk());
        on.perform(post("/api/auth/y").header("X-Forwarded-For", "1.1.1.1")).andExpect(status().isTooManyRequests());
        // valor forjado pelo cliente vem antes: vale o ultimo (o do proxy)
        on.perform(post("/api/auth/y").header("X-Forwarded-For", "9.9.9.9, 3.3.3.3")).andExpect(status().isOk());
        on.perform(post("/api/auth/y").header("X-Forwarded-For", "8.8.8.8, 3.3.3.3")).andExpect(status().isTooManyRequests());
        // conexao que nao e do loopback: o cabecalho nunca vale
        var remoto = post("/api/auth/y").with(r -> { r.setRemoteAddr("203.0.113.5"); return r; });
        MockMvc ext = mvc(new SecurityConfig.RateLimitFilter(120, 1, true));
        ext.perform(remoto.header("X-Forwarded-For", "4.4.4.4")).andExpect(status().isOk());
        var remoto2 = post("/api/auth/y").with(r -> { r.setRemoteAddr("203.0.113.5"); return r; });
        ext.perform(remoto2.header("X-Forwarded-For", "5.5.5.5")).andExpect(status().isTooManyRequests());
    }

    @Test
    void limiterSlidesAndSweeps() {
        var l = new SlidingWindowLimiter(2, 1000);
        assertThat(l.tryAcquire("a", 0)).isZero();
        assertThat(l.tryAcquire("a", 10)).isZero();
        assertThat(l.tryAcquire("a", 20)).isPositive();
        assertThat(l.tryAcquire("b", 20)).isZero();
        assertThat(l.tryAcquire("a", 1500)).isZero();
    }

    @Test
    void devLoginOffByDefaultAndFailsWithSecureCookie() {
        var base = new ApplicationContextRunner()
            .withUserConfiguration(DevLoginController.class)
            .withBean("core", RestClient.class, () -> mock(RestClient.class))
            .withBean(TokenService.class, () -> mock(TokenService.class))
            .withPropertyValues("upply.internal-api-key=k");
        // sem a propriedade: nao existe, mesmo com perfil dev
        base.withInitializer(c -> c.getEnvironment().setActiveProfiles("dev"))
            .run(ctx -> assertThat(ctx).doesNotHaveBean(DevLoginController.class));
        // propriedade sem perfil dev: nao existe
        base.withPropertyValues("upply.dev-login.enabled=true")
            .run(ctx -> assertThat(ctx).doesNotHaveBean(DevLoginController.class));
        // as duas condicoes: existe
        base.withInitializer(c -> c.getEnvironment().setActiveProfiles("dev"))
            .withPropertyValues("upply.dev-login.enabled=true")
            .run(ctx -> assertThat(ctx).hasSingleBean(DevLoginController.class));
        // com cookie secure: falha
        base.withInitializer(c -> c.getEnvironment().setActiveProfiles("dev"))
            .withPropertyValues("upply.dev-login.enabled=true", "upply.cookie-secure=true")
            .run(ctx -> assertThat(ctx).hasFailed());
    }
}
