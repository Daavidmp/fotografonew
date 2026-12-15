package com.photographynow.lessons.application.port.out;

import com.photographynow.lessons.domain.Topic;
import java.util.List;

public interface TopicCatalogPort {

    /** Todos los temas, por orden de {@code sort_order}. */
    List<Topic> findAll();
}
