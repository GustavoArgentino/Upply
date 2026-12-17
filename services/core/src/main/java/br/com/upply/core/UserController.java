package br.com.upply.core;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

record UpsertRequest(@NotBlank String googleSub, @NotBlank @Email String email,
                     @Size(max = 200) String name, @Size(max = 1000) String pictureUrl) {}

@RestController
class UserController {
    private final UserRepository users;

    UserController(UserRepository users) {
        this.users = users;
    }

    /** Chamado só pelo BFF (chave interna), no login. A foto não é usada (LGPD): pictureUrl é aceito mas descartado. */
    @PostMapping("/internal/users/upsert")
    AppUser upsert(@Valid @RequestBody UpsertRequest r) {
        return users.upsert(r.googleSub(), r.email(), r.name(), null);
    }

    /** Sempre retorna o usuário do token; nunca recebe id por parâmetro. */
    @GetMapping("/api/me")
    AppUser me(@AuthenticationPrincipal Jwt jwt) {
        return users.findById(UUID.fromString(jwt.getSubject()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
