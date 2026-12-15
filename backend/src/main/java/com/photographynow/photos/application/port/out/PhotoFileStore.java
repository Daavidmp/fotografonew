package com.photographynow.photos.application.port.out;

/** Almacén donde viven los archivos de las fotos (hoy, cualquier servicio compatible con S3). */
public interface PhotoFileStore {

    void put(String key, byte[] content, String contentType);

    /** Es idempotente: borrar algo que no existe no es un error. */
    void delete(String key);
}
