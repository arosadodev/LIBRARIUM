package ovh.emserv.librarium.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "LIBRARIUM API",
        version = "v1",
        description = "API REST de LIBRARIUM: catálogo, reseñas, anotaciones y foro comunitario"))
@SecurityScheme(
        name = "BearerAuth",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        scheme = "bearer"
)
public class SwaggerConfig {
    // Para proteger un endpoint en Swagger, añade:
    // @SecurityRequirement(name = "BearerAuth")
    // encima del método del controlador.
}
