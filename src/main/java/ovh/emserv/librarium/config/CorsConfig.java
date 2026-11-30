package ovh.emserv.librarium.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

/**
 * CORS para la SPA y para posibles clientes REST.
 *
 * <p>El JWT viaja en la cabecera Authorization, así que no se permiten
 * credenciales ambientales (cookies). Solo los orígenes configurados pueden
 * leer la respuesta.</p>
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Value("${librarium.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173,https://librarium.emserv.ovh}")
    private String allowedOrigins;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(Arrays.stream(allowedOrigins.split(","))
                        .map(String::trim)
                        .filter(origin -> !origin.isBlank())
                        .toArray(String[]::new))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", "Authorization", "Accept")
                .allowCredentials(false)
                .maxAge(3600);
    }
}
