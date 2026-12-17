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
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

record ResumeRequest(
    @NotBlank @Size(max = 120) String title,
    @NotNull @Pattern(regexp = "classico|moderno|minimalista") String template,
    @NotNull @Pattern(regexp = "^#[0-9a-fA-F]{6}$") String accentColor,
    Map<String, Object> content) {}

@RestController
class ResumeController {
    private static final int MAX_CONTENT_BYTES = 64 * 1024;

    private final ResumeRepository resumes;
    private final ObjectMapper mapper;

    ResumeController(ResumeRepository resumes, ObjectMapper mapper) {
        this.resumes = resumes;
        this.mapper = mapper;
    }

    @GetMapping("/api/resumes")
    List<ResumeSummary> list(@AuthenticationPrincipal Jwt jwt) {
        return resumes.list(uid(jwt));
    }

    @PostMapping("/api/resumes")
    @ResponseStatus(HttpStatus.CREATED)
    Resume create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ResumeRequest r) {
        var content = checkContent(r.content());
        return resumes.create(uid(jwt), r.title(), r.template(), r.accentColor(), content)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                "limite de " + ResumeRepository.MAX_PER_USER + " currículos atingido"));
    }

    @GetMapping("/api/resumes/{id}")
    Resume get(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return resumes.find(uid(jwt), rid(id)).orElseThrow(ResumeController::notFound);
    }

    @PutMapping("/api/resumes/{id}")
    Resume put(@AuthenticationPrincipal Jwt jwt, @PathVariable String id, @Valid @RequestBody ResumeRequest r) {
        var content = checkContent(r.content());
        return resumes.update(uid(jwt), rid(id), r.title(), r.template(), r.accentColor(), content)
            .orElseThrow(ResumeController::notFound);
    }

    @DeleteMapping("/api/resumes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        if (!resumes.delete(uid(jwt), rid(id))) {
            throw notFound();
        }
    }

    private Map<String, Object> checkContent(Map<String, Object> c) {
        Map<String, Object> content = c == null ? Map.of() : c;
        try {
            if (mapper.writeValueAsString(content).getBytes(StandardCharsets.UTF_8).length > MAX_CONTENT_BYTES) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "content excede 64 KB");
            }
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "content inválido");
        }
        return content;
    }

    private static UUID uid(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    private static UUID rid(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw notFound();
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
