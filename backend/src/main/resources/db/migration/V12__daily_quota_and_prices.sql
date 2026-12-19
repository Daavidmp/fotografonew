-- ============================================================
-- V12 · Cupo diario y precios de Premium
-- ============================================================
-- El plan gratuito pasa a una corrección AL DÍA (con anuncios) y Premium tiene precio: 19,99 € al mes o 210 € al año.
ALTER TABLE plans RENAME COLUMN monthly_correction_quota TO daily_correction_quota;

UPDATE plans SET daily_correction_quota = 1 WHERE code = 'FREE';
UPDATE plans SET monthly_price_cents = 1999, yearly_price_cents = 21000 WHERE code = 'PREMIUM';
