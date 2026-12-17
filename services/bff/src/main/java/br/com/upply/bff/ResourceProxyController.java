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
 * Repassa /api/resumes/**, /api/progress/** /api/jobs/** e /api/profile ao core, sempre com o JWT do usuario.
 * O BFF nao interpreta o corpo: validacao e autorizacao ficam no core.
 */
@RestController
class ResourceProxyController {
    private static final int MAX_BODY = 128 * 1024;
    private final RestClient core;

    ResourceProxyController(@Qualifier("core") RestClient core) {
        this.core = core;
    }

    @RequestMapping({"/api/resumes", "/api/resumes/**", "/api/progress", "/api/progress/**", "/api/jobs", "/api/jobs/**", "/api/profile"})
    ResponseEntity<byte[]> forward(HttpServletRequest req, @AuthenticationPrincipal Jwt jwt) throws IOException {
        HttpMethod method = HttpMethod.valueOf(req.getMethod());
        String uri = req.getRequestURI() + (req.getQueryString() == null ? "" : "?" + req.getQueryString());
        byte[] body = null;
        if (method != HttpMethod.GET && method != HttpMethod.DELETE && method != HttpMethod.HEAD) {
            body = req.getInputStream().readNBytes(MAX_BODY + 1);
            if (body.length > MAX_BODY) return ResponseEntity.status(413).build();
        }
        var spec = core.method(method).uri(uri)
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getTokenValue());
        if (body != null && body.length > 0) spec = spec.contentType(MediaType.APPLICATION_JSON).body(body);

        return spec.exchange((request, response) -> {
            var out = ResponseEntity.status(response.getStatusCode());
            MediaType ct = response.getHeaders().getContentType();
            if (ct != null) out.contentType(ct);
            byte[] data = response.getBody().readAllBytes();
            return out.body(data.length == 0 ? null : data);
        });
    }
}
