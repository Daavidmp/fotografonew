package com.photographynow.lessons.application.port.in;

import com.photographynow.lessons.application.CatalogFilter;
import com.photographynow.lessons.application.LessonItem;
import com.photographynow.lessons.application.Paging;
import java.util.List;
import java.util.UUID;

/** Los listados de clases para una alumna: catálogo, favoritas (guardadas para luego), completadas y "seguir viendo". */
public interface BrowseLessonsUseCase {

    /** Solo PUBLISHED, la más reciente primero. */
    List<LessonItem> catalog(UUID userId, CatalogFilter filter, Paging paging);

    List<LessonItem> favorites(UUID userId, Paging paging);

    /** Las que ha terminado, la última completada primero. */
    List<LessonItem> completed(UUID userId, Paging paging);

    /** Con progreso mayor que 0 y sin completar, la última vista primero (máximo 10). */
    List<LessonItem> continueWatching(UUID userId);
}
