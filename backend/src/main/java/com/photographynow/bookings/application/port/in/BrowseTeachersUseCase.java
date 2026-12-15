package com.photographynow.bookings.application.port.in;

import com.photographynow.bookings.application.Paging;
import com.photographynow.bookings.application.TeacherDetail;
import com.photographynow.bookings.application.TeacherSummary;
import java.util.List;
import java.util.UUID;

/** Escaparate de profesores que aceptan reservas y tienen la cuenta activa. */
public interface BrowseTeachersUseCase {

    /** @param topic código de tema para filtrar; nulo = todos */
    List<TeacherSummary> list(String topic, Paging paging);

    /** No encontrado si no existe el perfil, no acepta reservas o la cuenta no está activa. */
    TeacherDetail get(UUID teacherId);
}
