package com.photographynow.lessons.application.service;

import com.photographynow.lessons.application.port.in.ListTopicsUseCase;
import com.photographynow.lessons.application.port.out.TopicCatalogPort;
import com.photographynow.lessons.domain.Topic;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ListTopicsService implements ListTopicsUseCase {

    private final TopicCatalogPort topics;

    ListTopicsService(TopicCatalogPort topics) {
        this.topics = topics;
    }

    @Override
    public List<Topic> list() {
        return topics.findAll();
    }
}
