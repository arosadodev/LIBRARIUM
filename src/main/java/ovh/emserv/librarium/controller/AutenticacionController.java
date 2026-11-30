package ovh.emserv.librarium.controller;

import ovh.emserv.librarium.dto.LoginPeticion;
import ovh.emserv.librarium.dto.RegistroPeticion;
import ovh.emserv.librarium.dto.SesionRespuesta;
import ovh.emserv.librarium.dto.TokenRespuesta;
import ovh.emserv.librarium.entity.Usuario;
import ovh.emserv.librarium.exception.ConflictoException;
import ovh.emserv.librarium.exception.CredencialesInvalidasException;
import ovh.emserv.librarium.repository.UsuarioRepository;
import ovh.emserv.librarium.service.ServicioJwt;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

/**
 * Registro, inicio de sesión y datos de la sesión.
 *
 * <p>La autenticación es stateless: el login devuelve un JWT firmado y el
 * cliente lo reenvía en {@code Authorization: Bearer}. No hay cookie de sesión
 * ni token CSRF, porque no se usan credenciales ambientales del navegador.</p>
 */
@RestController
@RequestMapping("/api/auth")
public class AutenticacionController {
    private static final String MENSAJE_REGISTRO = "Usuario registrado con éxito";

    private final AuthenticationManager gestorAutenticacion;
    private final ServicioJwt servicioJwt;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder codificadorContrasena;

    public AutenticacionController(AuthenticationManager gestorAutenticacion, ServicioJwt servicioJwt,
                                   UsuarioRepository usuarioRepository, PasswordEncoder codificadorContrasena) {
        this.gestorAutenticacion = gestorAutenticacion;
        this.servicioJwt = servicioJwt;
        this.usuarioRepository = usuarioRepository;
        this.codificadorContrasena = codificadorContrasena;
    }

    @PostMapping("/register")
    public ResponseEntity<?> registrarUsuario(@Valid @RequestBody RegistroPeticion peticion) {
        String username = peticion.username().trim();
        String email = peticion.email().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.findByEmail(email).isPresent()) {
            throw new ConflictoException("El email ya está en uso");
        }
        if (usuarioRepository.existsByUsername(username)) {
            throw new ConflictoException("El nombre de usuario ya está en uso");
        }

        Usuario nuevoUsuario = new Usuario();
        nuevoUsuario.setUsername(username);
        nuevoUsuario.setEmail(email);
        nuevoUsuario.setPasswordHash(codificadorContrasena.encode(peticion.password()));
        nuevoUsuario.setRol(Usuario.Rol.ROLE_USER);

        usuarioRepository.save(nuevoUsuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(MENSAJE_REGISTRO);
    }

    @PostMapping("/login")
    public ResponseEntity<TokenRespuesta> iniciarSesion(@Valid @RequestBody LoginPeticion peticion) {
        try {
            String username = peticion.username().trim();
            Authentication credencialesValidadas = gestorAutenticacion.authenticate(
                    new UsernamePasswordAuthenticationToken(username, peticion.password()));

            String token = servicioJwt.generarToken(credencialesValidadas);
            Usuario usuario = usuarioRepository.findByUsername(username)
                    .orElseThrow(CredencialesInvalidasException::new);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CACHE_CONTROL, "no-store")
                    .body(new TokenRespuesta(token, usuario.getPublicUsername(), usuario.getRol().name()));
        } catch (AuthenticationException exception) {
            throw new CredencialesInvalidasException();
        }
    }

    @GetMapping("/session")
    public SesionRespuesta session(Authentication autenticacion) {
        String rol = autenticacion.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .filter(authority -> authority.equals("ROLE_USER") || authority.equals("ROLE_ADMIN"))
                .findFirst()
                .orElse("ROLE_USER");
        return new SesionRespuesta(autenticacion.getName(), rol);
    }

    /**
     * La sesión vive únicamente en el JWT del cliente. Este endpoint existe
     * para clientes que quieran un cierre explícito; la API no conserva estado
     * que revocar y el frontend descarta el token localmente.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> cerrarSesion() {
        return ResponseEntity.noContent().build();
    }
}
