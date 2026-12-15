package com.photographynow.photos.infrastructure.adapter.in.web;

import com.photographynow.photos.application.port.in.DownloadPhotoFileUseCase;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sirve los archivos de los enlaces firmados cuando las fotos viven en la base de datos. Es público porque una
 * etiqueta {@code <img>} no envía el token: la firma del enlace es la autorización. Mal firmado o caducado: 404,
 * para no decir si el archivo existe.
 */
@RestController
class PhotoFileController {

    private final DownloadPhotoFileUseCase download;

    PhotoFileController(DownloadPhotoFileUseCase download) {
        this.download = download;
    }

    @GetMapping("/api/files")
    ResponseEntity<byte[]> file(@RequestParam String key, @RequestParam long expires, @RequestParam String signature) {
        return download.open(key, expires, signature)
                .map(file -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(file.contentType()))
                        .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)).cachePrivate())
                        .header("X-Content-Type-Options", "nosniff")
                        .body(file.content()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
