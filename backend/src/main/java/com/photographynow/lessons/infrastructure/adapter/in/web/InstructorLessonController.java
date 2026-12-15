package com.photographynow.lessons.infrastructure.adapter.in.web;

import com.photographynow.lessons.application.Actor;
import com.photographynow.lessons.application.Paging;
import com.photographynow.lessons.application.port.in.ManageLessonsUseCase;
import com.photographynow.lessons.application.port.in.PublishLessonUseCase;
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
import org.springframework.web.bind.annotation.RestController;

/** Gestión de clases por instructoras y administradoras. La comprobación del rol la hace el caso de uso. */
@RestController
@RequestMapping("/api/instructor/lessons")
class InstructorLessonController {

    private final ManageLessonsUseCase manage;
    private final PublishLessonUseCase publish;

    InstructorLessonController(ManageLessonsUseCase manage, PublishLessonUseCase publish) {
        this.manage = manage;
        this.publish = publish;
    }

    @PostMapping
    ResponseEntity<LessonDetailResponse> create(@RequestBody LessonRequest body, @AuthenticationPrincipal Jwt token) {
        var lesson = manage.create(actor(token), body.toContent());
        return ResponseEntity.status(HttpStatus.CREATED).body(LessonDetailResponse.forManager(lesson));
    }

    @PutMapping("/{id}")
    LessonDetailResponse update(@PathVariable UUID id, @RequestBody LessonRequest body, @AuthenticationPrincipal Jwt token) {
        return LessonDetailResponse.forManager(manage.update(actor(token), id, body.toContent()));
    }

    @GetMapping
    List<LessonItemResponse> mine(@RequestParam(required = false) Integer page,
                                  @RequestParam(required = false) Integer size,
                                  @AuthenticationPrincipal Jwt token) {
        return manage.mine(actor(token), Paging.of(page, size)).stream().map(LessonItemResponse::from).toList();
    }

    @GetMapping("/{id}")
    LessonDetailResponse get(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return LessonDetailResponse.forManager(manage.get(actor(token), id));
    }

    @PostMapping("/{id}/publish")
    LessonDetailResponse publish(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return LessonDetailResponse.forManager(publish.publish(actor(token), id));
    }

    @PostMapping("/{id}/archive")
    LessonDetailResponse archive(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return LessonDetailResponse.forManager(publish.archive(actor(token), id));
    }

    /** Los roles viajan en el token (claim "roles"); este contexto solo mira si es instructora o administradora. */
    private static Actor actor(Jwt token) {
        List<String> roles = token.getClaimAsStringList("roles");
        List<String> safe = roles == null ? List.of() : roles;
        return new Actor(UUID.fromString(token.getSubject()), safe.contains("INSTRUCTOR"), safe.contains("ADMIN"));
    }
}
