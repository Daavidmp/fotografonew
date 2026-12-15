package com.photographynow.photos.infrastructure.adapter.out.storage.database;

import com.photographynow.photos.application.PhotoFile;
import com.photographynow.photos.application.port.out.PhotoFileStore;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Guarda los archivos en la tabla {@code photo_files} de la propia base de datos, para desplegar sin un almacén
 * externo ({@code app.storage.type=database}). Sencillo y sin cuentas aparte, a cambio de ocupar la base de datos.
 */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "database")
class DatabasePhotoFileStore implements PhotoFileStore {

    private final JdbcClient jdbc;

    DatabasePhotoFileStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void put(String key, byte[] content, String contentType) {
        jdbc.sql("""
                INSERT INTO photo_files (storage_key, content_type, content) VALUES (:key, :type, :content)
                ON CONFLICT (storage_key) DO UPDATE SET content_type = EXCLUDED.content_type, content = EXCLUDED.content
                """)
                .param("key", key).param("type", contentType).param("content", content)
                .update();
    }

    @Override
    public Optional<PhotoFile> read(String key) {
        return jdbc.sql("SELECT content, content_type FROM photo_files WHERE storage_key = :key")
                .param("key", key)
                .query((rs, row) -> new PhotoFile(rs.getBytes("content"), rs.getString("content_type")))
                .optional();
    }

    @Override
    public void delete(String key) {
        jdbc.sql("DELETE FROM photo_files WHERE storage_key = :key").param("key", key).update();
    }
}
