package com.photographynow.bookings;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.photographynow.identity.application.port.in.GrantRoleUseCase;
import com.photographynow.identity.domain.Role;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Pequeño cliente de la API para los tests de integración de reservas y pagos: registra personas (los roles se
 * conceden antes de iniciar sesión, porque viajan dentro del token) y prepara perfiles, huecos y reservas.
 */
public final class TestApi {

    public static final String PASSWORD = "clave-segura-1";

    private final MockMvc mvc;
    private final GrantRoleUseCase grantRole;

    public TestApi(MockMvc mvc, GrantRoleUseCase grantRole) {
        this.mvc = mvc;
        this.grantRole = grantRole;
    }

    public record User(String id, String email, String token) {

        public UUID uuid() {
            return UUID.fromString(id);
        }
    }

    public User student() throws Exception {
        return register("Alumna Test", null);
    }

    /** Una persona del equipo (instructora). */
    public User teacher() throws Exception {
        return register("Profe Test", Role.INSTRUCTOR);
    }

    private User register(String displayName, Role role) throws Exception {
        String email = "b" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        mvc.perform(MockMvcRequestBuilders.post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"" + displayName + "\"}"))
                .andExpect(status().isCreated());
        if (role != null) {
            grantRole.grant(new GrantRoleUseCase.Command(email, role));
        }
        return login(email, PASSWORD);
    }

    public User login(String email, String password) throws Exception {
        String token = JsonPath.read(mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.accessToken");
        String id = JsonPath.read(mvc.perform(MockMvcRequestBuilders.get("/api/me").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString(), "$.id");
        return new User(id, email, token);
    }

    public User admin() throws Exception {
        return login("admin@photographynow.local", "Admin123!");
    }

    public ResultActions call(HttpMethod method, String url, User user, String json) throws Exception {
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.request(method, url);
        if (user != null) {
            request.header("Authorization", "Bearer " + user.token());
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }

    public static String bodyOf(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    public static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(bodyOf(result), "$.id");
    }

    // ------------------------------------------------------------------ escenarios

    public static String profileJson(Integer priceCents, boolean acceptsBookings, String topicsJson) {
        return "{\"headline\":\"Profe de luz\",\"bio\":\"Hola\",\"acceptsCorrections\":false,\"acceptsBookings\":" + acceptsBookings
                + ",\"sessionPriceCents\":" + priceCents + ",\"sessionMinutes\":30,\"topics\":" + topicsJson + "}";
    }

    /** Crea el perfil del profesor, que acepta reservas y enseña luz. */
    public void profile(User teacher, Integer priceCents) throws Exception {
        call(HttpMethod.PUT, "/api/staff/me", teacher, profileJson(priceCents, true, "[\"LIGHT\"]")).andExpect(status().isOk());
    }

    public static String slotJson(Instant start, int minutes) {
        return "{\"startsAt\":\"" + start + "\",\"endsAt\":\"" + start.plusSeconds(minutes * 60L) + "\"}";
    }

    /** Publica un hueco y devuelve su id. */
    public String slot(User teacher, Instant start, int minutes) throws Exception {
        String body = bodyOf(call(HttpMethod.POST, "/api/staff/me/slots", teacher, slotJson(start, minutes))
                .andExpect(status().isCreated()));
        return JsonPath.read(body, "$[0].id");
    }

    public ResultActions book(User student, String slotId) throws Exception {
        return call(HttpMethod.POST, "/api/bookings", student, "{\"slotId\":\"" + slotId + "\",\"note\":\"Quiero hablar de luz\"}");
    }
}
