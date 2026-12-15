package com.photographynow.references.infrastructure.adapter.in.web;

import com.photographynow.references.application.Actor;
import com.photographynow.references.application.Paging;
import com.photographynow.references.application.port.in.ChangeReferenceStatusUseCase;
import com.photographynow.references.application.port.in.ManageReferencesUseCase;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Gestión de referencias. Quién puede entrar lo decide el caso de uso (instructor o administrador). */
@RestController
@RequestMapping("/api/admin/references")
class AdminReferenceController {

    private final ManageReferencesUseCase manage;
    private final ChangeReferenceStatusUseCase status;

    AdminReferenceController(ManageReferencesUseCase manage, ChangeReferenceStatusUseCase status) {
        this.manage = manage;
        this.status = status;
    }

    @GetMapping
    List<AdminReferenceResponse> list(@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size,
                                      @AuthenticationPrincipal Jwt token) {
        return manage.listAll(actor(token), Paging.of(page, size)).stream().map(AdminReferenceResponse::from).toList();
    }

    @PostMapping
    ResponseEntity<AdminReferenceResponse> create(@RequestBody ReferenceRequest body, @AuthenticationPrincipal Jwt token) {
        var created = manage.create(actor(token), body.toContent());
        return ResponseEntity.status(HttpStatus.CREATED).body(AdminReferenceResponse.from(created));
    }

    @PutMapping("/{id}")
    AdminReferenceResponse update(@PathVariable UUID id, @RequestBody ReferenceRequest body, @AuthenticationPrincipal Jwt token) {
        return AdminReferenceResponse.from(manage.update(actor(token), id, body.toContent()));
    }

    @PostMapping("/{id}/publish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void publish(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        status.publish(actor(token), id);
    }

    @PostMapping("/{id}/archive")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void archive(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        status.archive(actor(token), id);
    }

    /** Los roles viajan en el token (claim "roles"); este contexto solo mira si es instructor o administrador. */
    private static Actor actor(Jwt token) {
        List<String> roles = token.getClaimAsStringList("roles");
        List<String> safeRoles = roles == null ? List.of() : roles;
        return new Actor(UUID.fromString(token.getSubject()), safeRoles.contains("INSTRUCTOR") || safeRoles.contains("ADMIN"));
    }
}
