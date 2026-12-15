package com.photographynow.photos.infrastructure.adapter.out.imaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.photos.TestImages;
import com.photographynow.photos.domain.ImageFormat;
import com.photographynow.photos.domain.ImageInfo;
import com.photographynow.photos.domain.UnsupportedImageException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class ImageIoImageInspectorTest {

    private final ImageIoImageInspector inspector = new ImageIoImageInspector();

    @Test
    void recognizes_a_jpeg_and_reads_its_dimensions() {
        assertThat(inspector.inspect(TestImages.jpeg(640, 480))).isEqualTo(new ImageInfo(ImageFormat.JPEG, 640, 480));
    }

    @Test
    void recognizes_a_png_and_reads_its_dimensions() {
        assertThat(inspector.inspect(TestImages.png(300, 200))).isEqualTo(new ImageInfo(ImageFormat.PNG, 300, 200));
    }

    @Test
    void rejects_text_even_if_it_pretends_to_be_a_picture() {
        byte[] text = "<html>esto no es una foto</html>".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> inspector.inspect(text)).isInstanceOf(UnsupportedImageException.class);
    }

    @Test
    void rejects_other_image_formats_such_as_gif() {
        byte[] gif = "GIF89a....................".getBytes(StandardCharsets.US_ASCII);

        assertThatThrownBy(() -> inspector.inspect(gif))
                .isInstanceOf(UnsupportedImageException.class)
                .hasMessageContaining("JPEG o PNG");
    }

    @Test
    void rejects_an_empty_or_tiny_file() {
        assertThatThrownBy(() -> inspector.inspect(new byte[0])).isInstanceOf(UnsupportedImageException.class);
        assertThatThrownBy(() -> inspector.inspect(new byte[] {(byte) 0xFF})).isInstanceOf(UnsupportedImageException.class);
    }

    @Test
    void rejects_a_file_with_a_jpeg_header_and_garbage_after_it() {
        byte[] fake = new byte[200];
        Arrays.fill(fake, (byte) 7);
        fake[0] = (byte) 0xFF;
        fake[1] = (byte) 0xD8;
        fake[2] = (byte) 0xFF;

        assertThatThrownBy(() -> inspector.inspect(fake)).isInstanceOf(UnsupportedImageException.class);
    }

    @Test
    void rejects_a_truncated_image() {
        byte[] whole = TestImages.png(400, 400);
        byte[] cut = Arrays.copyOf(whole, 20);

        assertThatThrownBy(() -> inspector.inspect(cut)).isInstanceOf(UnsupportedImageException.class);
    }

    @Test
    void rejects_a_tiny_png_that_declares_a_gigantic_size_without_decoding_it() {
        byte[] bomb = TestImages.pngDeclaring(20_000, 20_000);   // 400 megapíxeles en unos pocos bytes

        assertThat(bomb.length).isLessThan(100);
        assertThatThrownBy(() -> inspector.inspect(bomb))
                .isInstanceOf(UnsupportedImageException.class)
                .hasMessageContaining("píxeles");
    }
}
