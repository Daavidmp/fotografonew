package com.photographynow.lessons.application.service;

import com.photographynow.lessons.application.Actor;
import com.photographynow.lessons.application.LessonItem;
import com.photographynow.lessons.application.Paging;
import com.photographynow.lessons.application.port.in.ManageLessonsUseCase;
import com.photographynow.lessons.application.port.out.LessonCatalogPort;
import com.photographynow.lessons.application.port.out.LoadLessonPort;
import com.photographynow.lessons.application.port.out.SaveLessonPort;
import com.photographynow.lessons.application.port.out.TopicCatalogPort;
import com.photographynow.lessons.domain.InvalidLessonException;
import com.photographynow.lessons.domain.Lesson;
import com.photographynow.lessons.domain.LessonContent;
import com.photographynow.lessons.domain.LessonNotEditableException;
import com.photographynow.lessons.domain.LessonNotFoundException;
import com.photographynow.lessons.domain.NotAllowedToManageException;
import com.photographynow.lessons.domain.Topic;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ManageLessonsService implements ManageLessonsUseCase {

    private final LoadLessonPort load;
    private final SaveLessonPort save;
    private final TopicCatalogPort topics;
    private final LessonCatalogPort catalog;
    private final Clock clock;

    ManageLessonsService(LoadLessonPort load, SaveLessonPort save, TopicCatalogPort topics,
                         LessonCatalogPort catalog, Clock clock) {
        this.load = load;
        this.save = save;
        this.topics = topics;
        this.catalog = catalog;
        this.clock = clock;
    }

    @Override
    public Lesson create(Actor actor, LessonContent content) {
        requireManager(actor);
        checkTopicsExist(content);
        Lesson lesson = Lesson.draft(actor.userId(), content, clock.instant());
        save.insert(lesson);
        return lesson;
    }

    @Override
    public Lesson update(Actor actor, UUID lessonId, LessonContent content) {
        Lesson current = manageable(actor, lessonId);
        checkTopicsExist(content);
        Lesson edited = current.edited(content, clock.instant());
        if (!save.update(edited)) {
            throw new LessonNotEditableException("Una clase archivada no se puede editar");
        }
        return load.findById(lessonId).orElseThrow(LessonNotFoundException::new);
    }

    @Override
    @Transactional(readOnly = true)
    public Lesson get(Actor actor, UUID lessonId) {
        return manageable(actor, lessonId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LessonItem> mine(Actor actor, Paging paging) {
        requireManager(actor);
        return catalog.byInstructor(actor.userId(), paging).stream().map(l -> new LessonItem(l, false)).toList();
    }

    /** Carga la clase si es de la persona (o es administradora); si no, 404 para no revelar que existe. */
    private Lesson manageable(Actor actor, UUID lessonId) {
        requireManager(actor);
        return load.findById(lessonId)
                .filter(l -> l.isManageableBy(actor.userId(), actor.admin()))
                .orElseThrow(LessonNotFoundException::new);
    }

    private static void requireManager(Actor actor) {
        if (!actor.canManage()) {
            throw new NotAllowedToManageException();
        }
    }

    private void checkTopicsExist(LessonContent content) {
        if (content.topics().isEmpty()) {
            return;
        }
        Set<String> known = topics.findAll().stream().map(Topic::code).collect(Collectors.toSet());
        for (String code : content.topics()) {
            if (!known.contains(code)) {
                throw new InvalidLessonException("El tema " + code + " no existe");
            }
        }
    }
}
