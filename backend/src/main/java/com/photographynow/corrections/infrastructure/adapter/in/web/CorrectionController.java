package com.photographynow.corrections.infrastructure.adapter.in.web;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.application.Paging;
import com.photographynow.corrections.application.port.in.AcceptCorrectionUseCase;
import com.photographynow.corrections.application.port.in.CancelCorrectionUseCase;
import com.photographynow.corrections.application.port.in.CompleteCorrectionUseCase;
import com.photographynow.corrections.application.port.in.GetCorrectionUseCase;
import com.photographynow.corrections.application.port.in.ListCorrectionQueueUseCase;
import com.photographynow.corrections.application.port.in.ListMyCorrectionsUseCase;
import com.photographynow.corrections.application.port.in.RequestCorrectionUseCase;
import com.photographynow.corrections.domain.CorrectionId;
import com.photographynow.corrections.domain.Crop;
import com.photographynow.corrections.domain.InvalidCorrectionException;
import com.photographynow.corrections.domain.Mark;
import com.photographynow.corrections.domain.Suggestion;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/corrections")
class CorrectionController {

    private final RequestCorrectionUseCase requestCorrection;
    private final GetCorrectionUseCase getCorrection;
    private final ListMyCorrectionsUseCase listMine;
    private final ListCorrectionQueueUseCase listQueue;
    private final AcceptCorrectionUseCase acceptCorrection;
    private final CancelCorrectionUseCase cancelCorrection;
    private final CompleteCorrectionUseCase completeCorrection;

    CorrectionController(RequestCorrectionUseCase requestCorrection, GetCorrectionUseCase getCorrection,
                         ListMyCorrectionsUseCase listMine, ListCorrectionQueueUseCase listQueue,
                         AcceptCorrectionUseCase acceptCorrection, CancelCorrectionUseCase cancelCorrection,
                         CompleteCorrectionUseCase completeCorrection) {
        this.requestCorrection = requestCorrection;
        this.getCorrection = getCorrection;
        this.listMine = listMine;
        this.listQueue = listQueue;
        this.acceptCorrection = acceptCorrection;
        this.cancelCorrection = cancelCorrection;
        this.completeCorrection = completeCorrection;
    }

    @PostMapping
    ResponseEntity<CorrectionResponse> request(@Valid @RequestBody RequestCorrectionRequest body, @AuthenticationPrincipal Jwt token) {
        List<Mark> marks = body.marks() == null ? List.of()
                : body.marks().stream().map(m -> new Mark(m.x(), m.y())).toList();
        var correction = requestCorrection.request(new RequestCorrectionUseCase.Command(
                userId(token), body.photoId(), body.topics() == null ? Set.of() : body.topics(), marks, body.note()));
        return ResponseEntity.status(HttpStatus.CREATED).body(CorrectionResponse.from(correction));
    }

    /** Las correcciones que he pedido, de la más reciente a la más antigua. */
    @GetMapping("/mine")
    List<CorrectionSummaryResponse> mine(@RequestParam(required = false) Integer page,
                                         @RequestParam(required = false) Integer size,
                                         @AuthenticationPrincipal Jwt token) {
        return listMine.list(userId(token), Paging.of(page, size)).stream().map(CorrectionSummaryResponse::from).toList();
    }

    /** La cola de correcciones sin coger. Solo correctores. */
    @GetMapping("/queue")
    List<CorrectionSummaryResponse> queue(@RequestParam(required = false) Integer page,
                                          @RequestParam(required = false) Integer size,
                                          @AuthenticationPrincipal Jwt token) {
        return listQueue.queue(actor(token), Paging.of(page, size)).stream().map(CorrectionSummaryResponse::from).toList();
    }

    @GetMapping("/{id}")
    CorrectionResponse get(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return CorrectionResponse.from(getCorrection.get(actor(token), new CorrectionId(id)));
    }

    @PostMapping("/{id}/accept")
    CorrectionResponse accept(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return CorrectionResponse.from(acceptCorrection.accept(actor(token), new CorrectionId(id)));
    }

    /** El corrector que la lleva entrega sus sugerencias (y un recorte, si quiere). Solo se completa una vez. */
    @PostMapping("/{id}/complete")
    CorrectionResponse complete(@PathVariable UUID id, @Valid @RequestBody CompleteCorrectionRequest body,
                                @AuthenticationPrincipal Jwt token) {
        List<Suggestion> suggestions = body.suggestions() == null ? List.of()
                : body.suggestions().stream().map(CorrectionController::toSuggestion).toList();
        Crop crop = body.crop() == null ? null
                : new Crop(body.crop().x(), body.crop().y(), body.crop().width(), body.crop().height());
        return CorrectionResponse.from(completeCorrection.complete(actor(token), new CorrectionId(id),
                new CompleteCorrectionUseCase.Command(suggestions, crop)));
    }

    private static Suggestion toSuggestion(CompleteCorrectionRequest.SuggestionRequest s) {
        if ((s.x() == null) != (s.y() == null)) {
            throw new InvalidCorrectionException("La posición de una sugerencia necesita x e y, o ninguna de las dos");
        }
        return new Suggestion(s.title(), s.detail(), s.x() == null ? null : new Mark(s.x(), s.y()));
    }

    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        cancelCorrection.cancel(userId(token), new CorrectionId(id));
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }

    /** Los roles viajan en el token (claim "roles"); este contexto solo mira si es corrector o administrador. */
    private static Actor actor(Jwt token) {
        List<String> roles = token.getClaimAsStringList("roles");
        List<String> safeRoles = roles == null ? List.of() : roles;
        return new Actor(userId(token), safeRoles.contains("CORRECTOR"), safeRoles.contains("ADMIN"));
    }
}
