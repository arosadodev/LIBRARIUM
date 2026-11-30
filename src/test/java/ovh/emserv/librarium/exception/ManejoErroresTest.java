package ovh.emserv.librarium.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ManejoErroresTest {

    private final ManejoErrores manejo = new ManejoErrores();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/usuarios/me");

    @Test
    void autenticacionDevuelve401ConFormatoEstandar() {
        ResponseEntity<ApiError> response = manejo.autenticacion(
                new BadCredentialsException("credenciales"), request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(401, response.getBody().status());
        assertEquals("Unauthorized", response.getBody().error());
        assertEquals("Autenticación requerida", response.getBody().message());
        assertEquals("/api/usuarios/me", response.getBody().path());
        assertNotNull(response.getBody().timestamp());
    }

    @Test
    void accesoDenegadoDevuelve403ConFormatoEstandar() {
        ResponseEntity<ApiError> response = manejo.accesoDenegadoSeguridad(
                new AccessDeniedException("sin permiso"), request);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(403, response.getBody().status());
        assertEquals("Forbidden", response.getBody().error());
        assertEquals("No tienes permisos para acceder a este recurso", response.getBody().message());
        assertEquals("/api/usuarios/me", response.getBody().path());
    }

    @Test
    void recursoNoEncontradoDevuelve404ConFormatoEstandar() {
        ResponseEntity<ApiError> response = manejo.noEncontrado(
                new RecursoNoEncontradoException("Libro no encontrado"), request);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(404, response.getBody().status());
        assertEquals("Libro no encontrado", response.getBody().message());
    }

    @Test
    void peticionInvalidaDevuelve400ConFormatoEstandar() {
        ResponseEntity<ApiError> response = manejo.peticionInvalida(
                new PeticionInvalidaException("Datos inválidos"), request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().status());
        assertEquals("Datos inválidos", response.getBody().message());
    }
}
