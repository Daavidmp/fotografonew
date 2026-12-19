package com.photographynow.lessons.application.service;

import com.photographynow.lessons.application.CatalogFilter;
import com.photographynow.lessons.application.LessonItem;
import com.photographynow.lessons.application.LessonSummary;
import com.photographynow.lessons.application.Paging;
import com.photographynow.lessons.application.port.in.BrowseLessonsUseCase;
import com.photographynow.lessons.application.port.out.LessonAccessPort;
import com.photographynow.lessons.application.port.out.LessonCatalogPort;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class BrowseLessonsService implements BrowseLessonsUseCase {

    static final int CONTINUE_LIMIT = 10;

    private final LessonCatalogPort catalog;
    private final LessonAccessPort access;

    BrowseLessonsService(LessonCatalogPort catalog, LessonAccessPort access) {
        this.catalog = catalog;
        this.access = access;
    }

    @Override
    public List<LessonItem> catalog(UUID userId, CatalogFilter filter, Paging paging) {
        return withLocks(userId, catalog.search(userId, filter == null ? CatalogFilter.none() : filter, paging));
    }

    @Override
    public List<LessonItem> favorites(UUID userId, Paging paging) {
        return withLocks(userId, catalog.favorites(userId, paging));
    }

    @Override
    public List<LessonItem> completed(UUID userId, Paging paging) {
        return withLocks(userId, catalog.completed(userId, paging));
    }

    @Override
    public List<LessonItem> continueWatching(UUID userId) {
        return withLocks(userId, catalog.inProgress(userId, CONTINUE_LIMIT));
    }

    /** Solo pregunta por el plan si hay alguna clase premium en la página. */
    private List<LessonItem> withLocks(UUID userId, List<LessonSummary> lessons) {
        boolean anyPremium = lessons.stream().anyMatch(LessonSummary::premiumOnly);
        boolean premium = anyPremium && access.hasPremium(userId);
        return lessons.stream().map(l -> new LessonItem(l, l.premiumOnly() && !premium)).toList();
    }
}
