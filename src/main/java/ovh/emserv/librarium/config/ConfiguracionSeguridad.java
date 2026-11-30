package ovh.emserv.librarium.config;

import ovh.emserv.librarium.service.ServicioJwt;
import ovh.emserv.librarium.service.UsuarioDetallesService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;

/**
 * Configuración de seguridad de la API.
 *
 * <p>El cliente envía el JWT en {@code Authorization: Bearer <token>}. Al no
 * existir cookies de autenticación ni sesión HTTP, la API es stateless y no
 * necesita protección CSRF: no hay credenciales ambientales que un tercer
 * origen pueda reutilizar. La autorización por rol se aplica aquí y en los
 * servicios que comprueban la propiedad de cada recurso.</p>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class ConfiguracionSeguridad {
    private final ServicioJwt servicioJwt;
    private final UsuarioDetallesService usuarioDetallesService;

    public ConfiguracionSeguridad(ServicioJwt servicioJwt, UsuarioDetallesService usuarioDetallesService) {
        this.servicioJwt = servicioJwt;
        this.usuarioDetallesService = usuarioDetallesService;
    }

    @Bean
    public SecurityFilterChain filtroDeSeguridad(HttpSecurity http) throws Exception {
        http
                // Sin cookies de sesión ni CSRF: cada petición se autentica con su Bearer.
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())

                // RUTAS PERMITIDAS Y RESTRINGIDAS
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/register", "/api/auth/login", "/api/auth/logout").permitAll()
                        .requestMatchers("/api/auth/session").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/libros/**").permitAll() // Catálogo público
                        .requestMatchers(HttpMethod.GET, "/api/resenas").permitAll() // Reseñas públicas por libro
                        .requestMatchers(HttpMethod.GET, "/api/usuarios/me").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/usuarios/**").permitAll()
                        .requestMatchers(
                                "/v3/api-docs",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/actuator/health",
                                "/actuator/health/**",
                                "/error"
                        ).permitAll()
                        .anyRequest().authenticated()
                )

                // MODO STATELESS (sin sesión HTTP)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // VALIDACIÓN AUTOMÁTICA DE TOKENS JWT
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .decoder(decodificadorJwt())
                                .jwtAuthenticationConverter(conversorDeRolesJwt())
                        )
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) ->
                                escribirError(response, HttpServletResponse.SC_UNAUTHORIZED,
                                        "Autenticación requerida", request.getRequestURI()))
                        .accessDeniedHandler((request, response, exception) ->
                                escribirError(response, HttpServletResponse.SC_FORBIDDEN,
                                        "No tienes permisos para acceder a este recurso", request.getRequestURI())));
        return http.build();
    }

    @Bean
    public JwtDecoder decodificadorJwt() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(servicioJwt.getClaveSecreta()).build();
        // Firma HS256 (Nimbus), emisor y fechas: un token de otro emisor no sirve.
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ServicioJwt.EMISOR));
        return decoder;
    }

    @Bean
    public JwtAuthenticationConverter conversorDeRolesJwt() {
        JwtGrantedAuthoritiesConverter conversor = new JwtGrantedAuthoritiesConverter();
        conversor.setAuthoritiesClaimName("roles");
        conversor.setAuthorityPrefix(""); // El claim ya contiene ROLE_USER / ROLE_ADMIN

        JwtAuthenticationConverter conversorJwt = new JwtAuthenticationConverter();
        conversorJwt.setJwtGrantedAuthoritiesConverter(conversor);
        return conversorJwt;
    }

    @Bean
    public PasswordEncoder codificadorContrasena() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider proveedorAutenticacion() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(usuarioDetallesService);
        authProvider.setPasswordEncoder(codificadorContrasena());
        return authProvider;
    }

    @Bean
    public AuthenticationManager gestorAutenticacion(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    private void escribirError(HttpServletResponse response, int status, String mensaje, String ruta)
            throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("""
                {"timestamp":"%s","status":%d,"error":"%s","message":"%s","path":"%s"}
                """.formatted(Instant.now(), status, status == 401 ? "Unauthorized" : "Forbidden", mensaje, ruta));
    }
}
