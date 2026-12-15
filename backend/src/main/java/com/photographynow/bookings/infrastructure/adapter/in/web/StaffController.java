package com.photographynow.bookings.infrastructure.adapter.in.web;

import com.photographynow.bookings.application.BookingView;
import com.photographynow.bookings.application.MySlotView;
import com.photographynow.bookings.application.Paging;
import com.photographynow.bookings.application.port.in.ManageAvailabilityUseCase;
import com.photographynow.bookings.application.port.in.ManageStaffProfileUseCase;
import com.photographynow.bookings.application.port.in.ReadBookingsUseCase;
import com.photographynow.bookings.domain.InvalidBookingDataException;
import com.photographynow.bookings.domain.Slot;
import com.photographynow.bookings.domain.StaffProfile;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Lo que el equipo (correctores, instructores, administradores) hace con su perfil, su disponibilidad y sus reservas. */
@RestController
@RequestMapping("/api/staff/me")
class StaffController {

    private static final int DEFAULT_SESSION_MINUTES = 30;

    private final ManageStaffProfileUseCase profile;
    private final ManageAvailabilityUseCase availability;
    private final ReadBookingsUseCase readBookings;

    StaffController(ManageStaffProfileUseCase profile, ManageAvailabilityUseCase availability,
                    ReadBookingsUseCase readBookings) {
        this.profile = profile;
        this.availability = availability;
        this.readBookings = readBookings;
    }

    @PutMapping
    StaffProfile saveProfile(@Valid @RequestBody StaffProfileRequest body, @AuthenticationPrincipal Jwt token) {
        List<String> topics = body.topics() == null ? List.of() : body.topics().stream().filter(Objects::nonNull).toList();
        return profile.save(Actors.from(token), new ManageStaffProfileUseCase.Command(body.headline(), body.bio(),
                body.acceptsCorrections(), body.acceptsBookings(), body.sessionPriceCents(),
                body.sessionMinutes() == null ? DEFAULT_SESSION_MINUTES : body.sessionMinutes(), topics));
    }

    @GetMapping
    StaffProfile getProfile(@AuthenticationPrincipal Jwt token) {
        return profile.get(Actors.from(token));
    }

    @PostMapping("/slots")
    ResponseEntity<List<Slot>> addSlots(@RequestBody SlotsRequest body, @AuthenticationPrincipal Jwt token) {
        boolean single = body.startsAt() != null || body.endsAt() != null;
        boolean many = body.slots() != null;
        if (single == many) {
            throw new InvalidBookingDataException("Indica un hueco (startsAt y endsAt) o una lista (slots), no ambas cosas");
        }
        List<ManageAvailabilityUseCase.Interval> intervals = single
                ? List.of(new ManageAvailabilityUseCase.Interval(body.startsAt(), body.endsAt()))
                : body.slots().stream()
                        .map(s -> s == null ? null : new ManageAvailabilityUseCase.Interval(s.startsAt(), s.endsAt()))
                        .toList();
        return ResponseEntity.status(HttpStatus.CREATED).body(availability.add(Actors.from(token), intervals));
    }

    @DeleteMapping("/slots/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeSlot(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        availability.remove(Actors.from(token), id);
    }

    @GetMapping("/slots")
    List<MySlotView> slots(@AuthenticationPrincipal Jwt token) {
        return availability.list(Actors.from(token));
    }

    @GetMapping("/bookings")
    List<BookingView> bookings(@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size,
                               @AuthenticationPrincipal Jwt token) {
        return readBookings.teaching(Actors.from(token), Paging.of(page, size));
    }
}
