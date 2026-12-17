package br.com.upply.opportunities;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(OppException.class)
    ResponseEntity<Map<String, Object>> opp(OppException e) {
        var b = ResponseEntity.status(e.status);
        if (e.retryAfterSeconds != null) b = b.header("Retry-After", String.valueOf(e.retryAfterSeconds));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", e.code);
        if (e.detail != null) body.put("mensagem", e.detail);
        if (e.fields != null) body.put("campos", e.fields);
        return b.body(body);
    }

    /** Só nomes de campos: nunca ecoa o valor enviado. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> invalid(MethodArgumentNotValidException e) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "requisicao_invalida");
        body.put("campos", e.getBindingResult().getFieldErrors().stream().map(f -> f.getField()).distinct().toList());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, Object>> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "requisicao_invalida"));
    }
}
