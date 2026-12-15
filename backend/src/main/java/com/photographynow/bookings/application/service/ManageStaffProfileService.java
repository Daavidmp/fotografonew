package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.port.in.ManageStaffProfileUseCase;
import com.photographynow.bookings.application.port.out.StaffProfilePort;
import com.photographynow.bookings.domain.BookingNotFoundException;
import com.photographynow.bookings.domain.InvalidBookingDataException;
import com.photographynow.bookings.domain.StaffProfile;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ManageStaffProfileService implements ManageStaffProfileUseCase {

    private final StaffProfilePort profiles;

    ManageStaffProfileService(StaffProfilePort profiles) {
        this.profiles = profiles;
    }

    @Override
    public StaffProfile save(Actor actor, Command command) {
        BookingAccess.requireStaff(actor);
        StaffProfile profile = new StaffProfile(actor.userId(), command.headline(), command.bio(),
                command.acceptsCorrections(), command.acceptsBookings(), command.sessionPriceCents(),
                command.sessionMinutes(), command.topics() == null ? Set.of() : Set.copyOf(command.topics()));
        Set<String> unknown = profiles.unknownTopics(profile.topics());
        if (!unknown.isEmpty()) {
            throw new InvalidBookingDataException("Temas desconocidos: " + String.join(", ", unknown));
        }
        profiles.save(profile);
        return profile;
    }

    @Override
    @Transactional(readOnly = true)
    public StaffProfile get(Actor actor) {
        BookingAccess.requireStaff(actor);
        return profiles.find(actor.userId()).orElseThrow(() -> new BookingNotFoundException("Aún no has creado tu perfil"));
    }
}
