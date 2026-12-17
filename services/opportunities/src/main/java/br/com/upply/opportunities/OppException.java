package br.com.upply.opportunities;

import java.util.List;
import org.springframework.http.HttpStatus;

/** Erro de negócio com código estável para o cliente; nunca carrega corpo cru do provedor. */
class OppException extends RuntimeException {
    final HttpStatus status;
    final String code;
    final Long retryAfterSeconds;
    final String detail;
    final List<String> fields;

    OppException(HttpStatus status, String code, Long retryAfterSeconds, String detail, List<String> fields) {
        super(code);
        this.status = status;
        this.code = code;
        this.retryAfterSeconds = retryAfterSeconds;
        this.detail = detail;
        this.fields = fields;
    }

    static OppException unavailable() {
        return new OppException(HttpStatus.SERVICE_UNAVAILABLE, "indisponivel", null, null, null);
    }

    static OppException limit(Long retryAfter, String detail) {
        return new OppException(HttpStatus.TOO_MANY_REQUESTS, "limite", retryAfter, detail, null);
    }

    static OppException badRequest(List<String> fields) {
        return new OppException(HttpStatus.BAD_REQUEST, "requisicao_invalida", null, null, fields);
    }
}
