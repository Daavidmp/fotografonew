package com.photographynow.photos.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.photographynow.photos.application.service.PhotosTestKit.FakeSigner;
import com.photographynow.photos.application.service.PhotosTestKit.InMemoryFileStore;
import org.junit.jupiter.api.Test;

class DownloadPhotoFileServiceTest {

    private final InMemoryFileStore store = new InMemoryFileStore();
    private final DownloadPhotoFileService service = new DownloadPhotoFileService(new FakeSigner(), store);
    private final long later = PhotosTestKit.NOW.getEpochSecond() + 60;

    @Test
    void entrega_el_archivo_de_un_enlace_bien_firmado() {
        store.put("fotos/a.jpg", new byte[] {1, 2, 3}, "image/jpeg");

        var file = service.open("fotos/a.jpg", later, "abc");

        assertThat(file).hasValueSatisfying(f -> {
            assertThat(f.content()).containsExactly(1, 2, 3);
            assertThat(f.contentType()).isEqualTo("image/jpeg");
        });
    }

    @Test
    void no_entrega_nada_con_una_firma_falsa() {
        store.put("fotos/a.jpg", new byte[] {1}, "image/jpeg");

        assertThat(service.open("fotos/a.jpg", later, "falsa")).isEmpty();
    }

    @Test
    void no_entrega_nada_si_el_enlace_caduco() {
        store.put("fotos/a.jpg", new byte[] {1}, "image/jpeg");

        assertThat(service.open("fotos/a.jpg", PhotosTestKit.NOW.getEpochSecond() - 1, "abc")).isEmpty();
    }

    @Test
    void no_entrega_nada_si_el_archivo_ya_no_existe() {
        assertThat(service.open("fotos/borrada.jpg", later, "abc")).isEmpty();
    }
}
