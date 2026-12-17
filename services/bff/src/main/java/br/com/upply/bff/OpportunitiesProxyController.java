package br.com.upply.bff;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

/**
 * Repassa /api/opportunities/** ao servico `opportunities` com o JWT do usuario. O corpo nao e interpretado aqui
 * (validacao, limites e chave do JSearch ficam no `opportunities`); a resposta passa intacta.
 */
@RestController
class OpportunitiesProxyController {
    private static final int MAX_REQUEST = 128 * 1024;
    private static final int MAX_RESPONSE = 20 * 1024 * 1024;
    private final RestClient upstream;

    OpportunitiesProxyController(@Qualifier("opportunities") RestClient upstream) {
        this.upstream = upstream;
    }

    @RequestMapping({"/api/opportunities/**"})
    ResponseEntity<byte[]> forward(HttpServletRequest req, @AuthenticationPrincipal Jwt jwt) throws IOException {
        HttpMethod method = HttpMethod.valueOf(req.getMethod());
        String uri = req.getRequestURI() + (req.getQueryString() == null ? "" : "?" + req.getQueryString());
        byte[] body = null;
        if (method != HttpMethod.GET && method != HttpMethod.HEAD) {
            body = req.getInputStream().readNBytes(MAX_REQUEST + 1);
            if (body.length > MAX_REQUEST) return ResponseEntity.status(413).build();
        }
        var spec = upstream.method(method).uri(uri).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getTokenValue());
        if (body != null && body.length > 0) spec = spec.contentType(MediaType.APPLICATION_JSON).body(body);

        return spec.exchange((request, response) -> {
            var out = ResponseEntity.status(response.getStatusCode());
            MediaType ct = response.getHeaders().getContentType();
            if (ct != null) out.contentType(ct);
            String retry = response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER);
            if (retry != null) out.header(HttpHeaders.RETRY_AFTER, retry);
            byte[] data = response.getBody().readNBytes(MAX_RESPONSE);
            return out.body(data.length == 0 ? null : data);
        });
    }
}
