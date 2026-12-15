package com.photographynow.challenges.infrastructure.adapter.in.web;

import com.photographynow.challenges.domain.Tip;

record TipResponse(String topicCode, String title, String body) {

    static TipResponse from(Tip tip) {
        return new TipResponse(tip.topicCode(), tip.title(), tip.body());
    }
}
