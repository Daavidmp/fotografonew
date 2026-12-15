package com.photographynow.photos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.photographynow.shared.infrastructure.storage.S3Properties;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

/** Recorrido completo de las fotos: HTTP → seguridad → casos de uso → PostgreSQL y un almacén S3 reales. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class PhotoApiIT {

    private static final String PASSWORD = "clave-segura-1";
    private static final int S3_PORT = 8333;

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    /** Servidor compatible con S3 que valida firmas, con las credenciales de docker/seaweedfs-s3.json. */
    @Container
    static final GenericContainer<?> S3 = new GenericContainer<>("chrislusf/seaweedfs")
            .withCommand("server", "-dir=/data", "-s3", "-s3.config=/etc/seaweedfs/s3.json")
            .withCopyFileToContainer(MountableFile.forHostPath("docker/seaweedfs-s3.json"), "/etc/seaweedfs/s3.json")
            .withExposedPorts(S3_PORT)
            // Sin credenciales responde 403 cuando ya está listo para atender peticiones S3.
            .waitingFor(Wait.forHttp("/").forPort(S3_PORT).forStatusCodeMatching(code -> code == 403 || code == 200));

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) {
        registry.add("app.storage.s3.endpoint", () -> "http://" + S3.getHost() + ":" + S3.getMappedPort(S3_PORT));
        registry.add("app.storage.s3.bucket", () -> "photography-now-test");
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired S3Client s3;
    @Autowired S3Properties s3Properties;

    private final HttpClient http = HttpClient.newHttpClient();

    // ------------------------------------------------------------------ subir

    @Test
    void uploading_a_png_returns_its_metadata() throws Exception {
        String token = newUserToken();

        upload(token, "foto.png", "image/png", TestImages.png(640, 480))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.contentType").value("image/png"))
                .andExpect(jsonPath("$.width").value(640))
                .andExpect(jsonPath("$.height").value(480))
                .andExpect(jsonPath("$.sizeBytes").isNumber())
                .andExpect(jsonPath("$.url").doesNotExist());
    }

    @Test
    void uploading_a_jpeg_works_too() throws Exception {
        upload(newUserToken(), "foto.jpg", "image/jpeg", TestImages.jpeg(800, 600))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value("image/jpeg"))
                .andExpect(jsonPath("$.width").value(800));
    }

    @Test
    void the_type_comes_from_the_content_not_from_what_the_client_declares() throws Exception {
        upload(newUserToken(), "foto.txt", "text/plain", TestImages.png(100, 100))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value("image/png"));
    }

    @Test
    void a_file_that_is_not_an_image_is_rejected_even_if_it_claims_to_be_one() throws Exception {
        String token = newUserToken();

        upload(token, "foto.jpg", "image/jpeg", "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.title").value("Imagen no válida"));

        assertThat(photoCountOf(token)).isZero();
    }

    @Test
    void other_image_formats_are_rejected() throws Exception {
        upload(newUserToken(), "anim.gif", "image/gif", "GIF89a............".getBytes(StandardCharsets.US_ASCII))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void a_photo_over_25_megabytes_is_rejected_with_413() throws Exception {
        byte[] huge = new byte[26 * 1024 * 1024];
        huge[0] = (byte) 0xFF;
        huge[1] = (byte) 0xD8;
        huge[2] = (byte) 0xFF;

        upload(newUserToken(), "enorme.jpg", "image/jpeg", huge)
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("25 MB")));
    }

    @Test
    void a_request_without_the_file_part_is_a_bad_request() throws Exception {
        mvc.perform(multipart("/api/photos").header("Authorization", "Bearer " + newUserToken()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploading_requires_a_token() throws Exception {
        mvc.perform(multipart("/api/photos").file(new MockMultipartFile("file", "f.png", "image/png", TestImages.png(10, 10))))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ ver

    @Test
    void the_temporary_link_downloads_exactly_what_was_uploaded() throws Exception {
        String token = newUserToken();
        byte[] original = TestImages.png(320, 200);
        String id = idOf(upload(token, "foto.png", "image/png", original).andExpect(status().isCreated()));

        String body = mvc.perform(get("/api/photos/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").isNotEmpty())
                .andExpect(jsonPath("$.urlExpiresAt").exists())
                .andExpect(jsonPath("$.width").value(320))
                .andReturn().getResponse().getContentAsString();

        HttpResponse<byte[]> download = fetch(JsonPath.read(body, "$.url"));

        assertThat(download.statusCode()).isEqualTo(200);
        assertThat(download.body()).isEqualTo(original);
        assertThat(download.headers().firstValue("Content-Type")).hasValue("image/png");
    }

    @Test
    void the_file_is_stored_under_the_owner_folder_and_is_not_publicly_readable() throws Exception {
        String token = newUserToken();
        String id = idOf(upload(token, "mi foto con ñ y espacios.jpg", "image/jpeg", TestImages.jpeg(200, 100))
                .andExpect(status().isCreated()));

        String key = jdbc.queryForObject("SELECT storage_key FROM photos WHERE id = ?::uuid", String.class, id);
        UUID owner = jdbc.queryForObject("SELECT owner_id FROM photos WHERE id = ?::uuid", UUID.class, id);

        assertThat(key).isEqualTo("photos/" + owner + "/" + id + ".jpg");          // sin el nombre original
        assertThat(exists(key)).isTrue();

        String withoutSignature = s3Properties.endpoint() + "/" + s3Properties.bucket() + "/" + key;
        assertThat(fetch(withoutSignature).statusCode()).isIn(401, 403);          // el bucket es privado
    }

    @Test
    void another_user_cannot_see_or_delete_my_photo_and_cannot_tell_it_exists() throws Exception {
        String ana = newUserToken();
        String luis = newUserToken();
        String id = idOf(upload(ana, "foto.png", "image/png", TestImages.png(50, 50)).andExpect(status().isCreated()));
        String key = jdbc.queryForObject("SELECT storage_key FROM photos WHERE id = ?::uuid", String.class, id);

        mvc.perform(get("/api/photos/" + id).header("Authorization", "Bearer " + luis)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/photos/" + id).header("Authorization", "Bearer " + luis)).andExpect(status().isNotFound());
        mvc.perform(get("/api/photos/" + UUID.randomUUID()).header("Authorization", "Bearer " + luis)).andExpect(status().isNotFound());

        assertThat(exists(key)).isTrue();                                          // sigue ahí
        mvc.perform(get("/api/photos/" + id).header("Authorization", "Bearer " + ana)).andExpect(status().isOk());
    }

    @Test
    void viewing_requires_a_token_and_a_valid_id() throws Exception {
        mvc.perform(get("/api/photos/" + UUID.randomUUID())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/photos/no-es-un-uuid").header("Authorization", "Bearer " + newUserToken()))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ borrar

    @Test
    void deleting_removes_the_photo_from_the_api_and_the_file_from_the_storage() throws Exception {
        String token = newUserToken();
        String id = idOf(upload(token, "foto.png", "image/png", TestImages.png(60, 60)).andExpect(status().isCreated()));
        String key = jdbc.queryForObject("SELECT storage_key FROM photos WHERE id = ?::uuid", String.class, id);
        assertThat(exists(key)).isTrue();

        mvc.perform(delete("/api/photos/" + id).header("Authorization", "Bearer " + token)).andExpect(status().isNoContent());

        mvc.perform(get("/api/photos/" + id).header("Authorization", "Bearer " + token)).andExpect(status().isNotFound());
        assertThat(exists(key)).isFalse();
        assertThat(jdbc.queryForObject("SELECT deleted_at IS NOT NULL FROM photos WHERE id = ?::uuid", Boolean.class, id)).isTrue();
        mvc.perform(delete("/api/photos/" + id).header("Authorization", "Bearer " + token)).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ utilidades

    private ResultActions upload(String token, String filename, String contentType, byte[] content) throws Exception {
        return mvc.perform(multipart("/api/photos")
                .file(new MockMultipartFile("file", filename, contentType, content))
                .header("Authorization", "Bearer " + token));
    }

    private static String idOf(ResultActions created) throws Exception {
        return JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private int photoCountOf(String token) throws Exception {
        String me = mvc.perform(get("/api/me").header("Authorization", "Bearer " + token)).andReturn().getResponse().getContentAsString();
        return jdbc.queryForObject("SELECT count(*) FROM photos WHERE owner_id = ?::uuid", Integer.class, (String) JsonPath.read(me, "$.id"));
    }

    private boolean exists(String key) {
        try {
            s3.headObject(HeadObjectRequest.builder().bucket(s3Properties.bucket()).key(key).build());
            return true;
        } catch (NoSuchKeyException gone) {
            return false;
        }
    }

    private HttpResponse<byte[]> fetch(String url) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(url)).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    /** Crea un usuario nuevo y devuelve su token de acceso. */
    private String newUserToken() throws Exception {
        String email = "u" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Test\"}"))
                .andExpect(status().isCreated());
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }
}
