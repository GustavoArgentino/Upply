package br.com.upply.bff;

import java.io.IOException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

/**
 * Direitos do titular (LGPD): exportar e excluir os proprios dados.
 * A exclusao acontece no core; aqui o BFF so repassa com o JWT e, se der certo, encerra a sessao (cookie).
 */
@RestController
class AccountController {
    private static final int MAX_EXPORT = 20 * 1024 * 1024;
    private final RestClient core;
    private final TokenService tokens;

    AccountController(@Qualifier("core") RestClient core, TokenService tokens) {
        this.core = core;
        this.tokens = tokens;
    }

    @GetMapping("/api/account/export")
    ResponseEntity<byte[]> export(@AuthenticationPrincipal Jwt jwt) {
        return core.get().uri("/api/account/export")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getTokenValue())
            .exchange((request, response) -> {
                var out = ResponseEntity.status(response.getStatusCode());
                MediaType ct = response.getHeaders().getContentType();
                if (ct != null) out.contentType(ct);
                for (String h : new String[] {HttpHeaders.CONTENT_DISPOSITION, HttpHeaders.CACHE_CONTROL}) {
                    String v = response.getHeaders().getFirst(h);
                    if (v != null) out.header(h, v);
                }
                byte[] data = response.getBody().readNBytes(MAX_EXPORT + 1);
                if (data.length > MAX_EXPORT) return ResponseEntity.status(507).build(); // nunca entrega arquivo truncado
                return out.body(data.length == 0 ? null : data);
            });
    }

    @DeleteMapping("/api/account")
    ResponseEntity<byte[]> delete(@AuthenticationPrincipal Jwt jwt) throws IOException {
        return core.delete().uri("/api/account")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getTokenValue())
            .exchange((request, response) -> {
                var out = ResponseEntity.status(response.getStatusCode());
                // Conta apagada: a sessao nao serve mais. Limpa o cookie junto com a resposta.
                if (response.getStatusCode().is2xxSuccessful() || response.getStatusCode().value() == 404) {
                    out.header(HttpHeaders.SET_COOKIE, tokens.clearCookieHeader());
                }
                byte[] data = response.getBody().readNBytes(64 * 1024);
                return out.body(data.length == 0 ? null : data);
            });
    }
}
