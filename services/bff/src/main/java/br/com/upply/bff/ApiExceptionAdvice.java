package br.com.upply.bff;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

/** Erros de chamadas aos servicos internos, para todos os controllers. Nunca vaza o corpo interno. */
@RestControllerAdvice
class ApiExceptionAdvice {
    @ExceptionHandler(RestClientResponseException.class)
    ResponseEntity<Map<String, String>> upstream(RestClientResponseException e) {
        if (e.getStatusCode().is4xxClientError()) {
            return ResponseEntity.status(e.getStatusCode()).body(Map.of("error", "Requisicao recusada pelo servico interno"));
        }
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", "Falha no servico interno"));
    }

    @ExceptionHandler(ResourceAccessException.class)
    ResponseEntity<Map<String, String>> unavailable(ResourceAccessException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "Servico interno indisponivel"));
    }
}
