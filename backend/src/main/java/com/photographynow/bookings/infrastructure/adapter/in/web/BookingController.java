package com.photographynow.bookings.infrastructure.adapter.in.web;

import com.photographynow.bookings.application.BookingView;
import com.photographynow.bookings.application.Paging;
import com.photographynow.bookings.application.port.in.CancelBookingUseCase;
import com.photographynow.bookings.application.port.in.CreateBookingUseCase;
import com.photographynow.bookings.application.port.in.ReadBookingsUseCase;
import com.photographynow.bookings.application.port.in.ResolveBookingUseCase;
import com.photographynow.bookings.application.port.in.SetMeetingUrlUseCase;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
class BookingController {

    private final CreateBookingUseCase create;
    private final ReadBookingsUseCase read;
    private final CancelBookingUseCase cancel;
    private final ResolveBookingUseCase resolve;
    private final SetMeetingUrlUseCase meetingUrl;

    BookingController(CreateBookingUseCase create, ReadBookingsUseCase read, CancelBookingUseCase cancel,
                      ResolveBookingUseCase resolve, SetMeetingUrlUseCase meetingUrl) {
        this.create = create;
        this.read = read;
        this.cancel = cancel;
        this.resolve = resolve;
        this.meetingUrl = meetingUrl;
    }

    /** Reserva un hueco: 201 con la reserva pendiente de pago y el id de su pago. */
    @PostMapping
    ResponseEntity<BookingView> book(@Valid @RequestBody CreateBookingRequest body, @AuthenticationPrincipal Jwt token) {
        BookingView booking = create.create(Actors.from(token), new CreateBookingUseCase.Command(body.slotId(), body.note()));
        return ResponseEntity.status(HttpStatus.CREATED).body(booking);
    }

    /** Las reservas que he hecho, de la más reciente a la más antigua. */
    @GetMapping("/mine")
    List<BookingView> mine(@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size,
                           @AuthenticationPrincipal Jwt token) {
        return read.mine(Actors.from(token), Paging.of(page, size));
    }

    @GetMapping("/{id}")
    BookingView get(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return read.get(Actors.from(token), id);
    }

    @PostMapping("/{id}/cancel")
    BookingView cancel(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return cancel.cancel(Actors.from(token), id);
    }

    @PostMapping("/{id}/complete")
    BookingView complete(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return resolve.complete(Actors.from(token), id);
    }

    @PostMapping("/{id}/no-show")
    BookingView noShow(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return resolve.noShow(Actors.from(token), id);
    }

    @PutMapping("/{id}/meeting-url")
    BookingView setMeetingUrl(@PathVariable UUID id, @Valid @RequestBody MeetingUrlRequest body,
                              @AuthenticationPrincipal Jwt token) {
        return meetingUrl.set(Actors.from(token), id, body.url());
    }
}
