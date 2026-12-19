package com.photographynow.lessons.application.port.out;

import com.photographynow.lessons.application.CatalogFilter;
import com.photographynow.lessons.application.LessonSummary;
import com.photographynow.lessons.application.Paging;
import java.util.List;
import java.util.UUID;

/** Consultas de lectura para los listados (cada una en pocas consultas, sin pedir fila a fila). */
public interface LessonCatalogPort {

    /** Clases PUBLISHED con el progreso y el favorito de {@code userId}, la más reciente primero. */
    List<LessonSummary> search(UUID userId, CatalogFilter filter, Paging paging);

    /** Mis favoritas publicadas, la última marcada primero. */
    List<LessonSummary> favorites(UUID userId, Paging paging);

    /** Mis clases completadas y publicadas, la última terminada primero. */
    List<LessonSummary> completed(UUID userId, Paging paging);

    /** Publicadas con progreso mayor que 0 y sin completar, la última vista primero. */
    List<LessonSummary> inProgress(UUID userId, int limit);

    /** Las de una instructora en cualquier estado, la más reciente primero. */
    List<LessonSummary> byInstructor(UUID instructorId, Paging paging);
}
