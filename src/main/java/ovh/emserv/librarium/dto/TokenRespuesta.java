package ovh.emserv.librarium.dto;

/**
 * Respuesta del inicio de sesión.
 *
 * <p>El JWT se entrega en el cuerpo para que el cliente lo envíe en la cabecera
 * {@code Authorization: Bearer}. La API es stateless: no crea sesión HTTP ni
 * emite cookies de autenticación.</p>
 */
public record TokenRespuesta(String token, String username, String rol) {
}
