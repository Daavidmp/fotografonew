package com.photographynow.references.infrastructure.adapter.in.web;

import com.photographynow.references.application.Paging;
import com.photographynow.references.application.port.in.BrowseReferencesUseCase;
import com.photographynow.references.application.port.in.ListMyAttemptsUseCase;
import com.photographynow.references.application.port.in.ManageFavoritesUseCase;
import com.photographynow.references.application.port.in.RecreateReferenceUseCase;
import com.photographynow.references.domain.Difficulty;
import com.photographynow.references.domain.ReferenceKind;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Zona de referencias para el alumnado: catálogo, favoritos e intentos de recrearlas. */
@RestController
@RequestMapping("/api/references")
class ReferenceController {

    private final BrowseReferencesUseCase browse;
    private final ManageFavoritesUseCase favorites;
    private final RecreateReferenceUseCase recreate;
    private final ListMyAttemptsUseCase myAttempts;

    ReferenceController(BrowseReferencesUseCase browse, ManageFavoritesUseCase favorites, RecreateReferenceUseCase recreate,
                        ListMyAttemptsUseCase myAttempts) {
        this.browse = browse;
        this.favorites = favorites;
        this.recreate = recreate;
        this.myAttempts = myAttempts;
    }

    @GetMapping
    List<ReferenceSummaryResponse> list(@RequestParam(required = false) ReferenceKind kind,
                                        @RequestParam(required = false) Difficulty difficulty,
                                        @RequestParam(required = false) Integer page,
                                        @RequestParam(required = false) Integer size,
                                        @AuthenticationPrincipal Jwt token) {
        return browse.list(userId(token), kind, difficulty, Paging.of(page, size)).stream().map(ReferenceSummaryResponse::from).toList();
    }

    @GetMapping("/favorites")
    List<ReferenceSummaryResponse> favorites(@RequestParam(required = false) Integer page,
                                             @RequestParam(required = false) Integer size,
                                             @AuthenticationPrincipal Jwt token) {
        return favorites.list(userId(token), Paging.of(page, size)).stream().map(ReferenceSummaryResponse::from).toList();
    }

    @GetMapping("/attempts/mine")
    List<MyAttemptResponse> mine(@RequestParam(required = false) Integer page,
                                 @RequestParam(required = false) Integer size,
                                 @AuthenticationPrincipal Jwt token) {
        return myAttempts.list(userId(token), Paging.of(page, size)).stream().map(MyAttemptResponse::from).toList();
    }

    @GetMapping("/{id}")
    ReferenceDetailResponse get(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return ReferenceDetailResponse.from(browse.get(userId(token), id));
    }

    @PutMapping("/{id}/favorite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void addFavorite(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        favorites.add(userId(token), id);
    }

    @DeleteMapping("/{id}/favorite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeFavorite(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        favorites.remove(userId(token), id);
    }

    @PostMapping("/{id}/attempts")
    ResponseEntity<AttemptResponse> attempt(@PathVariable UUID id, @Valid @RequestBody AttemptRequest body,
                                            @AuthenticationPrincipal Jwt token) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(AttemptResponse.from(recreate.recreate(userId(token), id, body.photoId())));
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
