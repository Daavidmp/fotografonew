package com.photographynow.references.infrastructure.adapter.in.web;

import com.photographynow.references.domain.Guide;

record GuideResponse(String aspect, String body) {

    static GuideResponse from(Guide guide) {
        return new GuideResponse(guide.aspect().name(), guide.body());
    }
}
