package com.photographynow.bookings.infrastructure.adapter.out.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** Utilidades de JDBC compartidas por los adaptadores de persistencia de reservas. */
final class Sql {

    /** SQLSTATE de PostgreSQL para la violación de una restricción de exclusión (solape de huecos). */
    static final String EXCLUSION_VIOLATION = "23P01";

    private Sql() {
    }

    /** El controlador de PostgreSQL no acepta {@link Instant} como parámetro: se pasa como OffsetDateTime en UTC. */
    static OffsetDateTime ts(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }

    static Instant instant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    /** ¿Alguna causa de la excepción es una {@link SQLException} con ese SQLSTATE? */
    static boolean hasSqlState(Throwable error, String sqlState) {
        for (Throwable t = error; t != null; t = t.getCause() == t ? null : t.getCause()) {
            if (t instanceof SQLException sql && sqlState.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
