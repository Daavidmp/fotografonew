package com.photographynow.bookings.application.port.out;

import com.photographynow.bookings.application.Paging;
import com.photographynow.bookings.application.TeacherRow;
import java.time.Instant;
import java.util.List;

public interface TeacherQueryPort {

    /**
     * Perfiles que aceptan reservas, con su próximo hueco libre posterior a {@code now} (los que lo tienen,
     * primero, el más próximo antes). No sabe si la cuenta está activa: eso lo decide el directorio.
     *
     * @param topic código de tema; nulo = todos
     */
    List<TeacherRow> findBookable(String topic, Instant now, Paging paging);
}
