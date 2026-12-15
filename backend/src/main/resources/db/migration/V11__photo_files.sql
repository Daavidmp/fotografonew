-- Archivos de las fotos cuando se guardan en la propia base de datos (app.storage.type=database).
-- Con un almacén S3 esta tabla se queda vacía.
CREATE TABLE photo_files (
    storage_key  text         PRIMARY KEY,
    content_type text         NOT NULL,
    content      bytea        NOT NULL,
    created_at   timestamptz  NOT NULL DEFAULT now()
);
