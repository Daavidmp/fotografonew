package com.photographynow.photos.infrastructure.adapter.out.imaging;

import com.photographynow.photos.application.port.out.ImageInspector;
import com.photographynow.photos.domain.ImageFormat;
import com.photographynow.photos.domain.ImageInfo;
import com.photographynow.photos.domain.UnsupportedImageException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.stereotype.Component;

/**
 * Identifica la imagen por su contenido: primero los bytes de cabecera ("números mágicos") y después lee
 * las dimensiones con ImageIO sin decodificar los píxeles, así una imagen "bomba" no agota la memoria.
 */
@Component
class ImageIoImageInspector implements ImageInspector {

    private static final byte[] JPEG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MAGIC = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    @Override
    public ImageInfo inspect(byte[] content) {
        ImageFormat format = detectFormat(content);
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new UnsupportedImageException("No se puede leer la imagen");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                return new ImageInfo(format, reader.getWidth(0), reader.getHeight(0));
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof UnsupportedImageException unsupported) {
                throw unsupported;
            }
            throw new UnsupportedImageException("La imagen está dañada o no se puede leer");
        }
    }

    private static ImageFormat detectFormat(byte[] content) {
        if (startsWith(content, JPEG_MAGIC)) {
            return ImageFormat.JPEG;
        }
        if (startsWith(content, PNG_MAGIC)) {
            return ImageFormat.PNG;
        }
        throw new UnsupportedImageException("Solo se admiten fotos JPEG o PNG");
    }

    private static boolean startsWith(byte[] content, byte[] prefix) {
        if (content.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (content[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
