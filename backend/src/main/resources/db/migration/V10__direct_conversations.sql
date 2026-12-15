-- ============================================================
-- V10 · Conversaciones directas (sin corrección de por medio)
-- ============================================================
-- Una conversación DIRECT es entre dos personas, sea quien sea el que escribe primero.
-- direct_key identifica a la pareja ("<id menor>:<id mayor>") para que no pueda haber dos chats entre las mismas
-- dos personas, ni siquiera si ambas lo abren a la vez: lo garantiza el índice único, no el código.
ALTER TABLE conversations ADD COLUMN direct_key varchar(73);

CREATE UNIQUE INDEX uq_conversations_direct_key ON conversations (direct_key) WHERE kind = 'DIRECT';

-- Mismo criterio que ya existe para correction_id: la clave de pareja está si y solo si la conversación es directa.
ALTER TABLE conversations
    ADD CONSTRAINT conversations_direct_key_matches_kind CHECK ((kind = 'DIRECT') = (direct_key IS NOT NULL));
