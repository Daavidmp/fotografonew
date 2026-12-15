package com.photographynow.lessons.application.port.in;

import com.photographynow.lessons.domain.Topic;
import java.util.List;

/** El catálogo de temas, ordenado. */
public interface ListTopicsUseCase {

    List<Topic> list();
}
