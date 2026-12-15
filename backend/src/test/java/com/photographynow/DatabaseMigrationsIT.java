package com.photographynow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Aplica las migraciones Flyway sobre un PostgreSQL real y comprueba las reglas de negocio
 * que el esquema garantiza por sí solo. Necesita Docker: se ejecuta con {@code mvn verify}.
 */
@Testcontainers
class DatabaseMigrationsIT {

    // SQLSTATE de PostgreSQL
    private static final String UNIQUE_VIOLATION = "23505";
    private static final String CHECK_VIOLATION = "23514";
    private static final String EXCLUSION_VIOLATION = "23P01";

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    @BeforeAll
    static void migrate() {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();
    }

    @Test
    void all_migrations_are_applied() throws SQLException {
        try (Connection c = connect()) {
            assertThat(scalar(c, "SELECT count(*) FROM flyway_schema_history WHERE success")).isEqualTo(10);
        }
    }

    @Test
    void reference_data_is_seeded() throws SQLException {
        try (Connection c = connect()) {
            assertThat(scalar(c, "SELECT count(*) FROM topics")).isEqualTo(11);
            assertThat(scalar(c, "SELECT count(*) FROM levels")).isEqualTo(6);
            assertThat(scalar(c, "SELECT count(*) FROM plans")).isEqualTo(2);
            assertThat(scalar(c, "SELECT count(*) FROM badges")).isEqualTo(6);
        }
    }

    @Test
    void email_is_unique_ignoring_case() throws SQLException {
        try (Connection c = connect()) {
            newUser(c, "Case@Test.com");
            assertSqlState(UNIQUE_VIOLATION, () -> newUser(c, "case@test.com"));
        }
    }

    @Test
    void a_user_has_at_most_one_live_subscription() throws SQLException {
        try (Connection c = connect()) {
            UUID user = newUser(c, uniqueEmail());
            execute(c, "INSERT INTO subscriptions(user_id, plan_code, status, billing_interval, current_period_end) "
                    + "VALUES ('" + user + "', 'PREMIUM', 'ACTIVE', 'MONTH', now() + interval '30 days')");

            assertSqlState(UNIQUE_VIOLATION, () -> execute(c,
                    "INSERT INTO subscriptions(user_id, plan_code, status, billing_interval, current_period_end) "
                            + "VALUES ('" + user + "', 'PREMIUM', 'TRIALING', 'MONTH', now() + interval '7 days')"));

            // una caducada sí puede convivir con la vigente
            execute(c, "INSERT INTO subscriptions(user_id, plan_code, status, billing_interval, current_period_end) "
                    + "VALUES ('" + user + "', 'FREE', 'EXPIRED', 'MONTH', now() + interval '1 day')");
        }
    }

    @Test
    void a_correction_cannot_be_in_progress_without_corrector_nor_corrected_by_its_author() throws SQLException {
        try (Connection c = connect()) {
            UUID student = newUser(c, uniqueEmail());
            UUID photo = newPhoto(c, student);

            assertSqlState(CHECK_VIOLATION, () -> execute(c,
                    "INSERT INTO corrections(photo_id, student_id, status) VALUES ('" + photo + "', '" + student + "', 'IN_PROGRESS')"));
            assertSqlState(CHECK_VIOLATION, () -> execute(c,
                    "INSERT INTO corrections(photo_id, student_id, corrector_id, status) "
                            + "VALUES ('" + photo + "', '" + student + "', '" + student + "', 'IN_PROGRESS')"));
        }
    }

    @Test
    void a_correction_has_at_most_three_marks() throws SQLException {
        try (Connection c = connect()) {
            UUID student = newUser(c, uniqueEmail());
            UUID correction = newCorrection(c, student);

            execute(c, "INSERT INTO correction_marks VALUES ('" + correction + "', 3, 62, 40)");
            assertSqlState(CHECK_VIOLATION, () -> execute(c,
                    "INSERT INTO correction_marks VALUES ('" + correction + "', 4, 10, 10)"));
            assertSqlState(CHECK_VIOLATION, () -> execute(c,
                    "INSERT INTO correction_marks VALUES ('" + correction + "', 1, 120, 10)"));
        }
    }

    @Test
    void a_staff_member_cannot_have_overlapping_slots() throws SQLException {
        try (Connection c = connect()) {
            UUID staff = newUser(c, uniqueEmail());
            execute(c, "INSERT INTO staff_profiles(user_id, headline) VALUES ('" + staff + "', 'Corrector')");
            execute(c, slot(staff, "17:00", "17:30"));

            assertSqlState(EXCLUSION_VIOLATION, () -> execute(c, slot(staff, "17:15", "17:45")));
            execute(c, slot(staff, "17:30", "18:00")); // contiguo: permitido
        }
    }

    @Test
    void there_is_at_most_one_direct_conversation_per_pair_of_people() throws SQLException {
        try (Connection c = connect()) {
            String pair = UUID.randomUUID() + ":" + UUID.randomUUID();
            execute(c, "INSERT INTO conversations(kind, direct_key) VALUES ('DIRECT', '" + pair + "')");

            assertSqlState(UNIQUE_VIOLATION, () -> execute(c, "INSERT INTO conversations(kind, direct_key) VALUES ('DIRECT', '" + pair + "')"));
        }
    }

    @Test
    void the_pair_key_exists_exactly_when_the_conversation_is_direct() throws SQLException {
        try (Connection c = connect()) {
            assertSqlState(CHECK_VIOLATION, () -> execute(c, "INSERT INTO conversations(kind) VALUES ('DIRECT')"));                      // directa sin clave
            assertSqlState(CHECK_VIOLATION, () -> execute(c, "INSERT INTO conversations(kind, correction_id, direct_key) "
                    + "VALUES ('CORRECTION', gen_random_uuid(), 'a:b')"));                                                                // de corrección con clave
        }
    }

    @Test
    void a_slot_can_only_be_booked_once() throws SQLException {
        try (Connection c = connect()) {
            UUID staff = newUser(c, uniqueEmail());
            UUID student = newUser(c, uniqueEmail());
            execute(c, "INSERT INTO staff_profiles(user_id, headline) VALUES ('" + staff + "', 'Profe')");
            UUID slot = insertReturningId(c, slot(staff, "19:00", "19:30") + " RETURNING id");

            execute(c, "INSERT INTO bookings(slot_id, student_id, price_cents) VALUES ('" + slot + "', '" + student + "', 2500)");
            assertSqlState(UNIQUE_VIOLATION, () -> execute(c,
                    "INSERT INTO bookings(slot_id, student_id, price_cents) VALUES ('" + slot + "', '" + student + "', 2500)"));
        }
    }

    @Test
    void a_payment_belongs_to_a_subscription_or_a_booking_but_not_neither() throws SQLException {
        try (Connection c = connect()) {
            UUID user = newUser(c, uniqueEmail());
            assertSqlState(CHECK_VIOLATION, () -> execute(c,
                    "INSERT INTO payments(user_id, amount_cents, status, provider) VALUES ('" + user + "', 100, 'PENDING', 'STRIPE')"));
        }
    }

    @Test
    void the_same_achievement_never_gives_xp_twice() throws SQLException {
        try (Connection c = connect()) {
            UUID user = newUser(c, uniqueEmail());
            UUID source = UUID.randomUUID();
            execute(c, "INSERT INTO xp_events(user_id, amount, source_type, source_id) VALUES ('" + user + "', 120, 'CHALLENGE', '" + source + "')");

            assertSqlState(UNIQUE_VIOLATION, () -> execute(c,
                    "INSERT INTO xp_events(user_id, amount, source_type, source_id) VALUES ('" + user + "', 120, 'CHALLENGE', '" + source + "')"));
        }
    }

    @Test
    void user_progress_derives_the_level_from_the_xp() throws SQLException {
        try (Connection c = connect()) {
            UUID withXp = newUser(c, uniqueEmail());
            UUID withoutXp = newUser(c, uniqueEmail());
            execute(c, "INSERT INTO xp_events(user_id, amount, source_type, source_id) VALUES "
                    + "('" + withXp + "', 1000, 'LESSON', gen_random_uuid()), ('" + withXp + "', 280, 'CHALLENGE', gen_random_uuid())");

            assertThat(scalar(c, "SELECT total_xp FROM user_progress WHERE user_id = '" + withXp + "'")).isEqualTo(1280);
            assertThat(scalar(c, "SELECT level_number FROM user_progress WHERE user_id = '" + withXp + "'")).isEqualTo(3);
            assertThat(scalar(c, "SELECT level_number FROM user_progress WHERE user_id = '" + withoutXp + "'")).isEqualTo(1);
        }
    }

    // ---------------------------------------------------------------- utilidades

    private static Connection connect() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private static String uniqueEmail() {
        return UUID.randomUUID() + "@test.com";
    }

    private static UUID newUser(Connection c, String email) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO users(email, display_name) VALUES (?, 'Test') RETURNING id")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getObject(1, UUID.class);
            }
        }
    }

    private static UUID newPhoto(Connection c, UUID owner) throws SQLException {
        return insertReturningId(c, "INSERT INTO photos(owner_id, storage_key, content_type, size_bytes) "
                + "VALUES ('" + owner + "', '" + UUID.randomUUID() + "', 'image/jpeg', 100) RETURNING id");
    }

    private static UUID newCorrection(Connection c, UUID student) throws SQLException {
        UUID photo = newPhoto(c, student);
        return insertReturningId(c, "INSERT INTO corrections(photo_id, student_id) VALUES ('" + photo + "', '" + student + "') RETURNING id");
    }

    private static String slot(UUID staff, String from, String to) {
        return "INSERT INTO availability_slots(staff_id, starts_at, ends_at) VALUES ('" + staff
                + "', '2030-01-15 " + from + "+00', '2030-01-15 " + to + "+00')";
    }

    private static UUID insertReturningId(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getObject(1, UUID.class);
        }
    }

    private static void execute(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.execute(sql);
        }
    }

    private static int scalar(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @FunctionalInterface
    private interface SqlAction {
        void run() throws SQLException;
    }

    private static void assertSqlState(String expected, SqlAction action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(SQLException.class)
                .extracting(e -> ((SQLException) e).getSQLState())
                .isEqualTo(expected);
    }
}
