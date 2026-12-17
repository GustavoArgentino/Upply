package br.com.upply.bff;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
class ApiController {
    private final RestClient core, ai, opportunities;
    private final TokenService tokens;

    ApiController(@Qualifier("core") RestClient core, @Qualifier("ai") RestClient ai,
                  @Qualifier("opportunities") RestClient opportunities, TokenService tokens) {
        this.core = core; this.ai = ai; this.opportunities = opportunities;
        this.tokens = tokens;
    }

    @PostMapping("/api/auth/logout")
    ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().headers(TokenService.withCookie(tokens.clearCookieHeader())).build();
    }

    @GetMapping("/api/me")
    Object me(@AuthenticationPrincipal Jwt jwt) {
        return core.get().uri("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getTokenValue())
            .retrieve().body(Object.class);
    }

    @GetMapping("/api/health")
    Map<String, String> health() {
        Map<String, String> r = new LinkedHashMap<>();
        r.put("bff", "UP");
        r.put("core", probe(core));
        r.put("ai", probe(ai));
        r.put("opportunities", probe(opportunities));
        return r;
    }

    private static String probe(RestClient c) {
        try {
            c.get().uri("/actuator/health").retrieve().toBodilessEntity();
            return "UP";
        } catch (Exception e) {
            return "DOWN";
        }
    }
}
