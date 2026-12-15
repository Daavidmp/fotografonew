package com.photographynow.photos.infrastructure.adapter.in.web;

import com.photographynow.photos.application.port.in.DeletePhotoUseCase;
import com.photographynow.photos.application.port.in.GetPhotoUseCase;
import com.photographynow.photos.application.port.in.UploadPhotoUseCase;
import com.photographynow.photos.domain.PhotoId;
import java.io.IOException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Las fotos de quien hace la petición. El propietario sale siempre del token, nunca de la URL. */
@RestController
@RequestMapping("/api/photos")
class PhotoController {

    private final UploadPhotoUseCase uploadPhoto;
    private final GetPhotoUseCase getPhoto;
    private final DeletePhotoUseCase deletePhoto;

    PhotoController(UploadPhotoUseCase uploadPhoto, GetPhotoUseCase getPhoto, DeletePhotoUseCase deletePhoto) {
        this.uploadPhoto = uploadPhoto;
        this.getPhoto = getPhoto;
        this.deletePhoto = deletePhoto;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<PhotoResponse> upload(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal Jwt token)
            throws IOException {
        var photo = uploadPhoto.upload(new UploadPhotoUseCase.Command(owner(token), file.getBytes()));
        return ResponseEntity.status(HttpStatus.CREATED).body(PhotoResponse.from(photo));
    }

    @GetMapping("/{id}")
    PhotoWithUrlResponse get(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return PhotoWithUrlResponse.from(getPhoto.get(owner(token), new PhotoId(id)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        deletePhoto.delete(owner(token), new PhotoId(id));
    }

    private static UUID owner(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
