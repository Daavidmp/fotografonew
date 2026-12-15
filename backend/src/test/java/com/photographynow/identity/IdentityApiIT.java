package com.photographynow.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.photographynow.identity.application.port.out.SaveUserPort;
import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.EmailAlreadyRegisteredException;
import com.photographynow.identity.domain.User;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Recorrido completo: HTTP → seguridad → casos de uso → PostgreSQL real con las migraciones reales. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class IdentityApiIT {

    private static final String PASSWORD = "clave-segura-1";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired SaveUserPort saveUser;
    @Autowired JwtEncoder realEncoder;

    // ------------------------------------------------------------------ registro

    @Test
    void register_creates_a_student_account_and_never_returns_the_password() throws Exception {
        String email = uniqueEmail();

        register(email, PASSWORD, "Ana")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.displayName").value("Ana"))
                .andExpect(jsonPath("$.roles[0]").value("STUDENT"))
                .andExpect(jsonPath("$.experienceLevel").value("BEGINNER"))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void the_password_is_stored_as_a_bcrypt_hash() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());

        String stored = jdbc.queryForObject("SELECT password_hash FROM users WHERE email = ?", String.class, email);

        assertThat(stored).startsWith("$2").isNotEqualTo(PASSWORD).doesNotContain(PASSWORD);
    }

    @Test
    void register_rejects_a_repeated_email_even_with_different_capitalization() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());

        register(email.toUpperCase(), PASSWORD, "Otra").andExpect(status().isConflict());
    }

    @Test
    void register_rejects_a_short_password_with_a_clear_message() throws Exception {
        register(uniqueEmail(), "corta", "Ana")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("al menos 8")));
    }

    @Test
    void register_rejects_a_request_with_missing_fields() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ login

    @Test
    void login_returns_a_bearer_token_and_records_the_login() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());

        login(email, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresAt").exists())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshTokenExpiresAt").exists());

        assertThat(jdbc.queryForObject("SELECT last_login_at FROM users WHERE email = ?", Object.class, email)).isNotNull();
    }

    @Test
    void login_with_a_wrong_password_and_with_an_unknown_email_give_the_same_answer() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());

        String wrongPassword = login(email, "clave-equivocada-9").andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        String unknownEmail = login(uniqueEmail(), PASSWORD).andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<String>read(wrongPassword, "$.detail")).isEqualTo(JsonPath.<String>read(unknownEmail, "$.detail"));
    }

    // ------------------------------------------------------------------ /me y seguridad

    @Test
    void me_returns_the_profile_of_the_token_owner() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());
        String token = tokenFor(email);

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.displayName").value("Ana"));
    }

    @Test
    void me_requires_a_token() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void me_rejects_a_token_signed_with_another_key() throws Exception {
        String forged = encode(new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(new byte[32], "HmacSHA256"))),
                UUID.randomUUID().toString(), "photography-now", Instant.now().plusSeconds(600));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + forged)).andExpect(status().isUnauthorized());
    }

    @Test
    void me_rejects_an_expired_token() throws Exception {
        String expired = encode(realEncoder, UUID.randomUUID().toString(), "photography-now", Instant.now().minusSeconds(60));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + expired)).andExpect(status().isUnauthorized());
    }

    @Test
    void me_rejects_a_token_from_another_issuer() throws Exception {
        String foreign = encode(realEncoder, UUID.randomUUID().toString(), "otro-emisor", Instant.now().plusSeconds(600));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + foreign)).andExpect(status().isUnauthorized());
    }

    @Test
    void me_answers_not_found_when_the_token_belongs_to_a_user_that_no_longer_exists() throws Exception {
        String orphan = encode(realEncoder, UUID.randomUUID().toString(), "photography-now", Instant.now().plusSeconds(600));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + orphan)).andExpect(status().isNotFound());
    }

    @Test
    void health_check_is_public() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    // ------------------------------------------------------------------ administrador de desarrollo

    @Test
    void the_development_admin_can_log_in_and_is_an_admin() throws Exception {
        String body = login("admin@photographynow.local", "Admin123!")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.accessToken");

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@photographynow.local"))
                .andExpect(jsonPath("$.roles", org.hamcrest.Matchers.containsInAnyOrder("ADMIN", "STUDENT")));
    }

    @Test
    void the_development_admin_password_is_stored_hashed() {
        String stored = jdbc.queryForObject("SELECT password_hash FROM users WHERE email = 'admin@photographynow.local'", String.class);

        assertThat(stored).startsWith("$2").doesNotContain("Admin123!");
    }

    // ------------------------------------------------------------------ renovación de sesión

    @Test
    void refresh_gives_a_working_session_and_retires_the_token_that_was_used() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());
        String oldRefresh = loginTokens(email).refresh();

        String body = refresh(oldRefresh).andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        String newAccess = JsonPath.read(body, "$.accessToken");
        String newRefresh = JsonPath.read(body, "$.refreshToken");

        assertThat(newRefresh).isNotEqualTo(oldRefresh);
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + newAccess)).andExpect(status().isOk());
        refresh(oldRefresh).andExpect(status().isUnauthorized());          // ya se usó
    }

    @Test
    void reusing_a_token_that_was_already_used_closes_every_session_of_that_person() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());
        String phone = loginTokens(email).refresh();
        String laptop = loginTokens(email).refresh();

        String renewedBody = refresh(phone).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String phoneRenewed = JsonPath.read(renewedBody, "$.refreshToken");

        refresh(phone).andExpect(status().isUnauthorized());               // reutilización: se asume robo

        // Esto comprueba que el cierre de sesiones sobrevive a la excepción (la transacción no lo deshace).
        refresh(phoneRenewed).andExpect(status().isUnauthorized());
        refresh(laptop).andExpect(status().isUnauthorized());
        assertThat(activeRefreshTokensOf(email)).isZero();
    }

    @Test
    void refresh_rejects_unknown_and_malformed_requests() throws Exception {
        refresh("token-inventado").andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refresh_rejects_an_expired_token() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());
        String token = loginTokens(email).refresh();
        jdbc.update("UPDATE refresh_tokens SET expires_at = now() - interval '1 minute' WHERE user_id = (SELECT id FROM users WHERE email = ?)", email);

        refresh(token).andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_stops_working_when_the_account_is_suspended() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());
        String token = loginTokens(email).refresh();
        jdbc.update("UPDATE users SET status = 'SUSPENDED' WHERE email = ?", email);

        refresh(token).andExpect(status().isUnauthorized());
    }

    @Test
    void only_one_of_several_simultaneous_renewals_of_the_same_token_succeeds() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());
        String token = loginTokens(email).refresh();

        int attempts = 8;
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            results.add(pool.submit(() -> {
                go.await();
                return refresh(token).andReturn().getResponse().getStatus();
            }));
        }
        go.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> result : results) {
            statuses.add(result.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(statuses).filteredOn(s -> s == 200).hasSize(1);
        assertThat(statuses).filteredOn(s -> s == 401).hasSize(attempts - 1);
    }

    @Test
    void logout_closes_that_session_and_is_idempotent() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());
        String token = loginTokens(email).refresh();

        logout(token).andExpect(status().isNoContent());
        logout(token).andExpect(status().isNoContent());                   // otra vez: sin error
        logout("token-inventado").andExpect(status().isNoContent());
        refresh(token).andExpect(status().isUnauthorized());
    }

    @Test
    void logout_on_one_device_leaves_the_other_one_open() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());
        String phone = loginTokens(email).refresh();
        String laptop = loginTokens(email).refresh();

        logout(phone).andExpect(status().isNoContent());

        refresh(laptop).andExpect(status().isOk());
    }

    @Test
    void the_refresh_token_is_stored_only_as_a_sha256_fingerprint_with_the_device() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());
        String raw = JsonPath.read(login(email, PASSWORD).andReturn().getResponse().getContentAsString(), "$.refreshToken");

        // login() manda una cabecera User-Agent fija, ver más abajo
        String hash = jdbc.queryForObject("SELECT token_hash FROM refresh_tokens WHERE user_id = (SELECT id FROM users WHERE email = ?)", String.class, email);
        String agent = jdbc.queryForObject("SELECT user_agent FROM refresh_tokens WHERE user_id = (SELECT id FROM users WHERE email = ?)", String.class, email);

        assertThat(hash).matches("[0-9a-f]{64}").isNotEqualTo(raw).doesNotContain(raw);
        assertThat(agent).isEqualTo("IdentityApiIT/1.0");
    }

    // ------------------------------------------------------------------ persistencia

    @Test
    void a_duplicate_email_that_slips_past_the_check_is_still_reported_as_a_conflict() {
        // Dos altas simultáneas pasan la comprobación "¿existe?" a la vez; el índice único de la base de datos debe frenar la segunda.
        Email email = new Email(uniqueEmail());
        saveUser.save(User.register(email, "hash-1", "Ana", null, Instant.now()));

        assertThatThrownBy(() -> saveUser.save(User.register(email, "hash-2", "Otra", null, Instant.now())))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
    }

    // ------------------------------------------------------------------ perfiles públicos

    @Test
    void public_profiles_give_names_in_one_call_without_private_data() throws Exception {
        String anaEmail = uniqueEmail();
        String luisEmail = uniqueEmail();
        String body = register(anaEmail, PASSWORD, "Ana").andReturn().getResponse().getContentAsString();
        String anaId = JsonPath.read(body, "$.id");
        String luisId = JsonPath.read(register(luisEmail, PASSWORD, "Luis").andReturn().getResponse().getContentAsString(), "$.id");
        jdbc.update("INSERT INTO user_roles(user_id, role) VALUES (?::uuid, 'CORRECTOR')", luisId);
        String token = loginTokens(anaEmail).access();

        String json = mvc.perform(get("/api/users").param("ids", anaId + "," + luisId + "," + UUID.randomUUID())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.id == '" + anaId + "')].displayName").value("Ana"))
                .andExpect(jsonPath("$[?(@.id == '" + luisId + "')].staff").value(true))
                .andReturn().getResponse().getContentAsString();

        assertThat(json).doesNotContain(anaEmail).doesNotContain(luisEmail).doesNotContain("roles").doesNotContain("passwordHash");
    }

    @Test
    void public_profiles_need_a_token_and_between_1_and_50_valid_ids() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD, "Ana").andExpect(status().isCreated());
        String token = loginTokens(email).access();

        mvc.perform(get("/api/users").param("ids", UUID.randomUUID().toString())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users").header("Authorization", "Bearer " + token)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/users").param("ids", "no-es-un-uuid").header("Authorization", "Bearer " + token)).andExpect(status().isBadRequest());
        String tooMany = java.util.stream.Stream.generate(UUID::randomUUID).limit(51).map(UUID::toString).collect(java.util.stream.Collectors.joining(","));
        mvc.perform(get("/api/users").param("ids", tooMany).header("Authorization", "Bearer " + token)).andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ utilidades

    private ResultActions register(String email, String password, String name) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(
                "{\"email\":\"" + email + "\",\"password\":\"" + password + "\",\"displayName\":\"" + name + "\"}"));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .header("User-Agent", "IdentityApiIT/1.0")
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));
    }

    private record Tokens(String access, String refresh) {
    }

    private Tokens loginTokens(String email) throws Exception {
        String body = login(email, PASSWORD).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return new Tokens(JsonPath.read(body, "$.accessToken"), JsonPath.read(body, "$.refreshToken"));
    }

    private ResultActions refresh(String refreshToken) throws Exception {
        return mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"));
    }

    private ResultActions logout(String refreshToken) throws Exception {
        return mvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"));
    }

    private int activeRefreshTokensOf(String email) {
        return jdbc.queryForObject("SELECT count(*) FROM refresh_tokens WHERE revoked_at IS NULL "
                + "AND user_id = (SELECT id FROM users WHERE email = ?)", Integer.class, email);
    }

    private String tokenFor(String email) throws Exception {
        String body = login(email, PASSWORD).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private static String encode(JwtEncoder encoder, String subject, String issuer, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer).subject(subject)
                .issuedAt(expiresAt.minusSeconds(1800)).expiresAt(expiresAt)
                .claim("roles", List.of("STUDENT"))
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private static String uniqueEmail() {
        return "u" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
    }
}
