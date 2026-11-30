package ovh.emserv.librarium;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifica el flujo completo elegido para LIBRARIUM: registro público, login
 * que devuelve el JWT en JSON y acceso a un recurso protegido mediante
 * {@code Authorization: Bearer}. Sin cookies ni CSRF.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AutenticacionIntegracionTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void registroLoginYAccesoConBearer() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"lectorprueba","email":"lectorprueba@librarium.local","password":"contrasenaSegura123"}
                                """))
                .andExpect(status().isCreated());

        MvcResult login = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"lectorprueba","password":"contrasenaSegura123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value("lectorprueba"))
                .andExpect(jsonPath("$.rol").value("ROLE_USER"))
                .andReturn();

        Matcher matcher = Pattern.compile("\"token\":\"([^\"]+)\"")
                .matcher(login.getResponse().getContentAsString());
        assertTrue(matcher.find(), "La respuesta de login debe contener el JWT");
        String token = matcher.group(1);

        mvc.perform(get("/api/usuarios/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.username").value("lectorprueba"));

        mvc.perform(get("/api/usuarios/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Autenticación requerida"))
                .andExpect(jsonPath("$.path").value("/api/usuarios/me"))
                .andExpect(jsonPath("$.timestamp").exists());

        // Las reseñas son contenido público de la ficha del libro: no exigen token.
        mvc.perform(get("/api/resenas"))
                .andExpect(status().isOk());
    }

    @Test
    void preflightCorsPermiteLaCabeceraAuthorization() throws Exception {
        mvc.perform(options("/api/libros")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"))
                .andExpect(header().exists(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS));
    }
}
