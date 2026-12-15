package com.photographynow.challenges.infrastructure.adapter.in.web;

import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.application.port.in.BrowseChallengesUseCase;
import com.photographynow.challenges.application.port.in.GetDailyChallengeUseCase;
import com.photographynow.challenges.application.port.in.ListMySubmissionsUseCase;
import com.photographynow.challenges.application.port.in.SubmitChallengeUseCase;
import com.photographynow.challenges.domain.ChallengeCategory;
import jakarta.validation.Valid;
import java.util.List;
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
import org.springframework.web.bind.annotation.RestController;

/** Retos para el alumnado: catálogo, reto del día, envíos. */
@RestController
@RequestMapping("/api/challenges")
class ChallengeController {

    private final BrowseChallengesUseCase browse;
    private final GetDailyChallengeUseCase daily;
    private final SubmitChallengeUseCase submit;
    private final ListMySubmissionsUseCase mySubmissions;

    ChallengeController(BrowseChallengesUseCase browse, GetDailyChallengeUseCase daily, SubmitChallengeUseCase submit,
                        ListMySubmissionsUseCase mySubmissions) {
        this.browse = browse;
        this.daily = daily;
        this.submit = submit;
        this.mySubmissions = mySubmissions;
    }

    @GetMapping
    List<ChallengeSummaryResponse> list(@RequestParam(required = false) ChallengeCategory category,
                                        @RequestParam(required = false) Integer page,
                                        @RequestParam(required = false) Integer size,
                                        @AuthenticationPrincipal Jwt token) {
        return browse.list(userId(token), category, Paging.of(page, size)).stream().map(ChallengeSummaryResponse::from).toList();
    }

    @GetMapping("/daily")
    ChallengeDetailResponse daily(@AuthenticationPrincipal Jwt token) {
        return ChallengeDetailResponse.from(daily.today(userId(token)));
    }

    @GetMapping("/submissions/mine")
    List<MySubmissionResponse> mine(@RequestParam(required = false) Integer page,
                                    @RequestParam(required = false) Integer size,
                                    @AuthenticationPrincipal Jwt token) {
        return mySubmissions.list(userId(token), Paging.of(page, size)).stream().map(MySubmissionResponse::from).toList();
    }

    @GetMapping("/{id}")
    ChallengeDetailResponse get(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return ChallengeDetailResponse.from(browse.get(userId(token), id));
    }

    @PostMapping("/{id}/submissions")
    ResponseEntity<SubmissionResponse> submit(@PathVariable UUID id, @Valid @RequestBody SubmitChallengeRequest body,
                                              @AuthenticationPrincipal Jwt token) {
        var submission = submit.submit(userId(token), id, body.photoId());
        return ResponseEntity.status(HttpStatus.CREATED).body(SubmissionResponse.from(submission));
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
