package ovh.emserv.librarium.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import ovh.emserv.librarium.entity.Usuario;
import ovh.emserv.librarium.repository.UsuarioRepository;

import java.util.Locale;

/**
 * Crea de forma idempotente las cuentas iniciales de LIBRARIUM.
 *
 * <p>Las credenciales se leen exclusivamente de variables de entorno. Si falta
 * algún valor, la cuenta correspondiente se omite y se registra un aviso; no
 * se generan contraseñas ni se imprimen secretos. Si la cuenta ya existe por
 * nick o por email, no se modifica su rol, contraseña ni perfil.</p>
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);
    private static final int LONGITUD_MINIMA_PASSWORD = 7;

    private final UsuarioRepository usuarios;
    private final PasswordEncoder codificadorContrasena;
    private final String adminUsername;
    private final String adminEmail;
    private final String adminPassword;
    private final String userUsername;
    private final String userEmail;
    private final String userPassword;

    public DatosIniciales(UsuarioRepository usuarios,
                          PasswordEncoder codificadorContrasena,
                          @Value("${app.init.admin.username:}") String adminUsername,
                          @Value("${app.init.admin.email:}") String adminEmail,
                          @Value("${app.init.admin.password:}") String adminPassword,
                          @Value("${app.init.user.username:}") String userUsername,
                          @Value("${app.init.user.email:}") String userEmail,
                          @Value("${app.init.user.password:}") String userPassword) {
        this.usuarios = usuarios;
        this.codificadorContrasena = codificadorContrasena;
        this.adminUsername = adminUsername;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.userUsername = userUsername;
        this.userEmail = userEmail;
        this.userPassword = userPassword;
    }

    @Override
    public void run(String... args) {
        crearSiProcede("administrador", adminUsername, adminEmail, adminPassword, Usuario.Rol.ROLE_ADMIN);
        crearSiProcede("usuario de demostración", userUsername, userEmail, userPassword, Usuario.Rol.ROLE_USER);
    }

    private void crearSiProcede(String etiqueta, String username, String email,
                                String password, Usuario.Rol rol) {
        String nick = limpiar(username);
        String correo = limpiar(email).toLowerCase(Locale.ROOT);
        String clave = password == null ? "" : password;

        if (nick.isEmpty() || correo.isEmpty() || clave.isBlank()) {
            log.warn("DatosIniciales: faltan variables para {}; no se crea la cuenta.", etiqueta);
            return;
        }
        if (!emailValido(correo)) {
            log.warn("DatosIniciales: el email de {} no tiene un formato válido; no se crea la cuenta.", etiqueta);
            return;
        }
        if (clave.length() < LONGITUD_MINIMA_PASSWORD) {
            log.warn("DatosIniciales: la contraseña de {} es demasiado corta (mínimo {}); no se crea la cuenta.",
                    etiqueta, LONGITUD_MINIMA_PASSWORD);
            return;
        }
        if (usuarios.findByUsername(nick).isPresent() || usuarios.findByEmail(correo).isPresent()) {
            log.info("DatosIniciales: la cuenta {} ya existe; no se modifica.", etiqueta);
            return;
        }

        Usuario usuario = new Usuario();
        usuario.setUsername(nick);
        usuario.setEmail(correo);
        usuario.setPasswordHash(codificadorContrasena.encode(clave));
        usuario.setRol(rol);
        usuarios.save(usuario);
        log.info("DatosIniciales: cuenta {} creada con rol {}.", etiqueta, rol);
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private boolean emailValido(String email) {
        int arroba = email.indexOf('@');
        return arroba > 0 && arroba == email.lastIndexOf('@') && arroba < email.length() - 1
                && !email.contains(" ");
    }
}
