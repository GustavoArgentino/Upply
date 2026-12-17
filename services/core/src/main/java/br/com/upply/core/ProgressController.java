package br.com.upply.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

record ProgressRequest(
    @NotNull @Pattern(regexp = "module|checklist|interview|test") String kind,
    @NotBlank @Size(max = 100) String ref,
    @NotNull Boolean done,
    Map<String, Object> payload) {}

record ProgressList(List<ProgressItem> items) {}

@RestController
class ProgressController {
    private static final int MAX_PAYLOAD_BYTES = 4 * 1024;

    private final ProgressRepository progress;
    private final ObjectMapper mapper;

    private final int maxEvents;

    ProgressController(ProgressRepository progress, ObjectMapper mapper,
                       @Value("${upply.progress.max-events:5000}") int maxEvents) {
        this.progress = progress;
        this.mapper = mapper;
        this.maxEvents = maxEvents;
    }

    @PostMapping("/api/progress")
    ResponseEntity<?> post(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProgressRequest r) {
        Map<String, Object> payload = r.payload() == null ? Map.of() : r.payload();
        try {
            if (mapper.writeValueAsString(payload).getBytes(StandardCharsets.UTF_8).length > MAX_PAYLOAD_BYTES) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "payload excede 4 KB");
            }
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "payload inválido");
        }
        return progress.appendLimited(uid(jwt), r.kind(), r.ref(), r.done(), payload, maxEvents)
            .<ResponseEntity<?>>map(i -> ResponseEntity.status(HttpStatus.CREATED).body(i))
            .orElseGet(() -> ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(Map.of("error", "limite_progresso")));
    }

    @GetMapping("/api/progress")
    ProgressList current(@AuthenticationPrincipal Jwt jwt) {
        return new ProgressList(progress.current(uid(jwt)));
    }

    @GetMapping("/api/progress/history")
    List<ProgressEvent> history(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "50") int limit) {
        return progress.history(uid(jwt), Math.max(1, Math.min(limit, 200)));
    }

    private static UUID uid(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
