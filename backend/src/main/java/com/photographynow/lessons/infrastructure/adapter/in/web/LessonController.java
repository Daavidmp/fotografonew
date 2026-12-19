package com.photographynow.lessons.infrastructure.adapter.in.web;

import com.photographynow.lessons.application.CatalogFilter;
import com.photographynow.lessons.application.Paging;
import com.photographynow.lessons.application.port.in.BrowseLessonsUseCase;
import com.photographynow.lessons.application.port.in.FavoriteLessonUseCase;
import com.photographynow.lessons.application.port.in.GetLessonUseCase;
import com.photographynow.lessons.application.port.in.ListTopicsUseCase;
import com.photographynow.lessons.application.port.in.WatchLessonUseCase;
import com.photographynow.lessons.domain.InvalidLessonException;
import com.photographynow.lessons.domain.Level;
import java.util.List;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Las clases grabadas vistas por una alumna: catálogo, detalle, progreso, favoritas y temas. */
@RestController
@RequestMapping("/api")
class LessonController {

    private final BrowseLessonsUseCase browse;
    private final GetLessonUseCase getLesson;
    private final WatchLessonUseCase watch;
    private final FavoriteLessonUseCase favorite;
    private final ListTopicsUseCase listTopics;

    LessonController(BrowseLessonsUseCase browse, GetLessonUseCase getLesson, WatchLessonUseCase watch,
                     FavoriteLessonUseCase favorite, ListTopicsUseCase listTopics) {
        this.browse = browse;
        this.getLesson = getLesson;
        this.watch = watch;
        this.favorite = favorite;
        this.listTopics = listTopics;
    }

    /** Catálogo de publicadas, la más reciente primero. Sin vídeo. */
    @GetMapping("/lessons")
    List<LessonItemResponse> catalog(@RequestParam(required = false) String topic,
                                     @RequestParam(required = false) Level level,
                                     @RequestParam(required = false) String q,
                                     @RequestParam(required = false) Integer page,
                                     @RequestParam(required = false) Integer size,
                                     @AuthenticationPrincipal Jwt token) {
        return browse.catalog(userId(token), new CatalogFilter(topic, level, q), Paging.of(page, size))
                .stream().map(LessonItemResponse::from).toList();
    }

    @GetMapping("/lessons/favorites")
    List<LessonItemResponse> favorites(@RequestParam(required = false) Integer page,
                                       @RequestParam(required = false) Integer size,
                                       @AuthenticationPrincipal Jwt token) {
        return browse.favorites(userId(token), Paging.of(page, size)).stream().map(LessonItemResponse::from).toList();
    }

    /** Las clases que ya ha terminado, para la pestaña "Mis cursos" del perfil. */
    @GetMapping("/lessons/completed")
    List<LessonItemResponse> completed(@RequestParam(required = false) Integer page,
                                       @RequestParam(required = false) Integer size,
                                       @AuthenticationPrincipal Jwt token) {
        return browse.completed(userId(token), Paging.of(page, size)).stream().map(LessonItemResponse::from).toList();
    }

    @GetMapping("/lessons/continue")
    List<LessonItemResponse> continueWatching(@AuthenticationPrincipal Jwt token) {
        return browse.continueWatching(userId(token)).stream().map(LessonItemResponse::from).toList();
    }

    /** El detalle se sirve también con candado (sin vídeo) para poder enseñarlo. */
    @GetMapping("/lessons/{id}")
    LessonDetailResponse get(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return LessonDetailResponse.from(getLesson.get(userId(token), id));
    }

    @PutMapping("/lessons/{id}/progress")
    ProgressResponse saveProgress(@PathVariable UUID id, @RequestBody ProgressRequest body,
                                  @AuthenticationPrincipal Jwt token) {
        if (body == null || body.positionSeconds() == null) {
            throw new InvalidLessonException("Falta positionSeconds");
        }
        return ProgressResponse.from(watch.saveProgress(userId(token), id, body.positionSeconds()));
    }

    @PostMapping("/lessons/{id}/complete")
    ProgressResponse complete(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return ProgressResponse.from(watch.complete(userId(token), id));
    }

    @PutMapping("/lessons/{id}/favorite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void addFavorite(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        favorite.add(userId(token), id);
    }

    @DeleteMapping("/lessons/{id}/favorite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeFavorite(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        favorite.remove(userId(token), id);
    }

    @GetMapping("/topics")
    List<TopicResponse> topics() {
        return listTopics.list().stream().map(TopicResponse::from).toList();
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
