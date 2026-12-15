package com.photographynow.photos.application.port.in;

import com.photographynow.photos.application.PhotoSummary;
import com.photographynow.photos.application.SignedUrl;
import com.photographynow.photos.domain.PhotoId;
import java.util.Optional;

/**
 * Consulta de fotos pensada para <b>otros contextos</b> (por ejemplo, correcciones). No está expuesta por HTTP.
 * <p>
 * No comprueba quién pregunta: quien la usa es responsable de haber decidido antes si esa persona puede ver la
 * foto (el alumno dueño, el corrector asignado...). Las fotos borradas no existen para este puerto.
 * <p>
 * Devuelve {@link Optional} y no lanza excepciones cuando la foto no existe: que ya no esté es un caso normal
 * para quien llama, y una excepción que cruza un método transaccional marcaría la transacción de quien llama
 * como "solo rollback" aunque la atrape.
 */
public interface PhotoLookupUseCase {

    Optional<PhotoSummary> findActive(PhotoId id);

    /** Enlace temporal de lectura; vacío si la foto no existe o está borrada. */
    Optional<SignedUrl> findSignedUrl(PhotoId id);
}
