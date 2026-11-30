package ovh.emserv.librarium.dto;

/**
 * Datos públicos de la sesión actual, sin volver a exponer el JWT.
 */
public record SesionRespuesta(String username, String rol) {
}
