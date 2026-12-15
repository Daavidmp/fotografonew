package com.photographynow.photos.application.port.out;

import com.photographynow.photos.application.PhotoFile;
import java.util.Optional;

/** Almacén donde viven los archivos de las fotos: un servicio compatible con S3 o la propia base de datos. */
public interface PhotoFileStore {

    void put(String key, byte[] content, String contentType);

    /** El archivo guardado con esa clave, o vacío si no existe. */
    Optional<PhotoFile> read(String key);

    /** Es idempotente: borrar algo que no existe no es un error. */
    void delete(String key);
}
