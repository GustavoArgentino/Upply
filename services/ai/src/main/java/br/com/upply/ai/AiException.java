package br.com.upply.ai;

import org.springframework.http.HttpStatus;

/** Erro de negócio com código estável para o cliente; nunca carrega corpo cru do Google. */
class AiException extends RuntimeException {
    final HttpStatus status;
    final String code;
    final Long retryAfterSeconds;

    AiException(HttpStatus status, String code, Long retryAfterSeconds) {
        super(code);
        this.status = status;
        this.code = code;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    static AiException unavailable() {
        return new AiException(HttpStatus.SERVICE_UNAVAILABLE, "ia_indisponivel", null);
    }

    static AiException limit(Long retryAfter) {
        return new AiException(HttpStatus.TOO_MANY_REQUESTS, "limite", retryAfter);
    }

    static AiException badRequest() {
        return new AiException(HttpStatus.BAD_REQUEST, "requisicao_invalida", null);
    }
}
