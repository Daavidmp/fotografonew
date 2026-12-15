package com.photographynow.bookings.infrastructure.adapter.in.web;

import com.photographynow.bookings.application.Paging;
import com.photographynow.bookings.application.TeacherDetail;
import com.photographynow.bookings.application.TeacherSummary;
import com.photographynow.bookings.application.port.in.BrowseTeachersUseCase;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Escaparate de profesores con reservas abiertas. Basta con estar identificado. */
@RestController
@RequestMapping("/api/teachers")
class TeacherController {

    private final BrowseTeachersUseCase browse;

    TeacherController(BrowseTeachersUseCase browse) {
        this.browse = browse;
    }

    @GetMapping
    List<TeacherSummary> list(@RequestParam(required = false) String topic, @RequestParam(required = false) Integer page,
                              @RequestParam(required = false) Integer size) {
        return browse.list(topic, Paging.of(page, size));
    }

    @GetMapping("/{userId}")
    TeacherDetail get(@PathVariable UUID userId) {
        return browse.get(userId);
    }
}
