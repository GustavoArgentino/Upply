package br.com.upply.bff;

import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

/**
 * Login de desenvolvimento. So existe com o perfil "dev" E upply.dev-login.enabled=true
 * (DEV_LOGIN_ENABLED). Nunca em servidor: com cookie Secure ligado a aplicacao nao sobe.
 */
@RestController
@Profile("dev")
@ConditionalOnProperty(name = "upply.dev-login.enabled", havingValue = "true")
class DevLoginController {
    private final RestClient core;
    private final TokenService tokens;
    private final String internalKey;

    DevLoginController(@Qualifier("core") RestClient core, TokenService tokens,
                       @Value("${upply.internal-api-key}") String internalKey,
                       @Value("${upply.cookie-secure:false}") boolean cookieSecure) {
        if (cookieSecure) {
            throw new IllegalStateException("dev-login habilitado (DEV_LOGIN_ENABLED=true) com COOKIE_SECURE=true: "
                + "isso indica ambiente de producao. Desligue DEV_LOGIN_ENABLED e o perfil dev.");
        }
        this.core = core; this.tokens = tokens; this.internalKey = internalKey;
    }

    record DevLogin(String email, String name) {}

    @PostMapping("/api/auth/dev-login")
    ResponseEntity<Map<String, Object>> devLogin(@RequestBody DevLogin body) {
        if (body.email() == null || !body.email().contains("@")) {
            return ResponseEntity.badRequest().body(Map.of("error", "email invalido"));
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> user = core.post().uri("/internal/users/upsert")
            .header("X-Internal-Key", internalKey)
            .body(Map.of("googleSub", "dev:" + body.email().toLowerCase(), "email", body.email(),
                "name", body.name() == null ? body.email() : body.name()))
            .retrieve().body(Map.class);
        String token = tokens.issue((String) user.get("id"), body.email());
        return ResponseEntity.ok().headers(TokenService.withCookie(tokens.cookieHeader(token))).body(user);
    }
}
