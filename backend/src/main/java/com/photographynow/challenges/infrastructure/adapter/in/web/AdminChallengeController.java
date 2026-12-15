package com.photographynow.challenges.infrastructure.adapter.in.web;

import com.photographynow.challenges.application.Actor;
import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.application.port.in.ChangeChallengeStatusUseCase;
import com.photographynow.challenges.application.port.in.ManageChallengesUseCase;
import com.photographynow.challenges.application.port.in.SetDailyChallengeUseCase;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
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

/** Gestión de retos. Quién puede entrar lo decide el caso de uso (instructor o administrador). */
@RestController
@RequestMapping("/api/admin/challenges")
class AdminChallengeController {

    private final ManageChallengesUseCase manage;
    private final ChangeChallengeStatusUseCase status;
    private final SetDailyChallengeUseCase setDaily;

    AdminChallengeController(ManageChallengesUseCase manage, ChangeChallengeStatusUseCase status, SetDailyChallengeUseCase setDaily) {
        this.manage = manage;
        this.status = status;
        this.setDaily = setDaily;
    }

    @GetMapping
    List<AdminChallengeResponse> list(@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size,
                                      @AuthenticationPrincipal Jwt token) {
        return manage.listAll(actor(token), Paging.of(page, size)).stream().map(AdminChallengeResponse::from).toList();
    }

    @PostMapping
    ResponseEntity<AdminChallengeResponse> create(@RequestBody ChallengeRequest body, @AuthenticationPrincipal Jwt token) {
        var created = manage.create(actor(token), body.toContent());
        return ResponseEntity.status(HttpStatus.CREATED).body(AdminChallengeResponse.from(created));
    }

    @PutMapping("/{id}")
    AdminChallengeResponse update(@PathVariable UUID id, @RequestBody ChallengeRequest body, @AuthenticationPrincipal Jwt token) {
        return AdminChallengeResponse.from(manage.update(actor(token), id, body.toContent()));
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

    /** Fija el reto de un día; solo retos publicados. */
    @PutMapping("/daily/{day}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void setDaily(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                  @Valid @RequestBody SetDailyRequest body, @AuthenticationPrincipal Jwt token) {
        setDaily.set(actor(token), day, body.challengeId());
    }

    /** Los roles viajan en el token (claim "roles"); este contexto solo mira si es instructor o administrador. */
    private static Actor actor(Jwt token) {
        List<String> roles = token.getClaimAsStringList("roles");
        List<String> safeRoles = roles == null ? List.of() : roles;
        return new Actor(UUID.fromString(token.getSubject()), safeRoles.contains("INSTRUCTOR") || safeRoles.contains("ADMIN"));
    }
}
