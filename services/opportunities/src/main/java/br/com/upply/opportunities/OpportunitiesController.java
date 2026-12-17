package br.com.upply.opportunities;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class OpportunitiesController {
    private final OpportunitiesService service;

    OpportunitiesController(OpportunitiesService service) {
        this.service = service;
    }

    @GetMapping("/api/opportunities/status")
    Dtos.Status status() {
        return service.status();
    }

    @PostMapping("/api/opportunities/search")
    Dtos.SearchResponse search(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Dtos.SearchRequest r) {
        return service.search(jwt.getSubject(), r);
    }
}
