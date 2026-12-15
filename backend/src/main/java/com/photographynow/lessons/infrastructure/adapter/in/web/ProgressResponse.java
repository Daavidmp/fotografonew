package com.photographynow.lessons.infrastructure.adapter.in.web;

import com.photographynow.lessons.application.LessonProgress;

record ProgressResponse(int positionSeconds, boolean completed) {

    static ProgressResponse from(LessonProgress progress) {
        return progress == null ? null : new ProgressResponse(progress.positionSeconds(), progress.completed());
    }
}
