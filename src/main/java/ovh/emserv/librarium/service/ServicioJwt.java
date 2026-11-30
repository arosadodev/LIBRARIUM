package ovh.emserv.librarium.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import java.util.Date;
import java.util.List;

/**
 * Emisión de los JWT de LIBRARIUM.
 *
 * <p>El token se firma siempre con HS256 para que coincida con el
 * {@code NimbusJwtDecoder} de Spring Security, independientemente de que la
 * clave tenga 256, 384 o 512 bits. El emisor y la caducidad se validan en
 * {@code ConfiguracionSeguridad}.</p>
 */
@Service
public class ServicioJwt {

    public static final String EMISOR = "librarium-api";
    private final SecretKey claveSecreta;
    private final long tiempoExpiracionMs;

    public ServicioJwt(@Value("${librarium.jwt.secret}") String secretoBase64,
                       @Value("${librarium.jwt.expiration-ms:86400000}") long tiempoExpiracionMs) {
        try {
            byte[] secreto = Base64.getDecoder().decode(secretoBase64);
            if (secreto.length < 32) {
                throw new IllegalArgumentException("La clave JWT debe tener al menos 256 bits");
            }
            this.claveSecreta = new SecretKeySpec(secreto, "HmacSHA256");
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("La propiedad librarium.jwt.secret no contiene una clave Base64 válida", exception);
        }
        if (tiempoExpiracionMs <= 0) {
            throw new IllegalArgumentException("La propiedad librarium.jwt.expiration-ms debe ser mayor que cero");
        }
        this.tiempoExpiracionMs = tiempoExpiracionMs;
    }

    public String generarToken(Authentication credencialesValidadas) {
        List<String> roles = credencialesValidadas.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        return Jwts.builder()
                .setSubject(credencialesValidadas.getName())
                .setIssuer(EMISOR)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + tiempoExpiracionMs))
                .claim("roles", roles)
                .signWith(claveSecreta, SignatureAlgorithm.HS256)
                .compact();
    }

    public SecretKey getClaveSecreta() {
        return claveSecreta;
    }

    public long getTiempoExpiracionMs() {
        return tiempoExpiracionMs;
    }
}
