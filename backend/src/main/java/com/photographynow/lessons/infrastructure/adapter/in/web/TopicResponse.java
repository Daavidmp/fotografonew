package com.photographynow.lessons.infrastructure.adapter.in.web;

import com.photographynow.lessons.domain.Topic;

record TopicResponse(String code, String name, int sortOrder) {

    static TopicResponse from(Topic topic) {
        return new TopicResponse(topic.code(), topic.name(), topic.sortOrder());
    }
}
