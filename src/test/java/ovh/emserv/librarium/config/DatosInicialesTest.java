package ovh.emserv.librarium.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import ovh.emserv.librarium.entity.Usuario;
import ovh.emserv.librarium.repository.UsuarioRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatosInicialesTest {

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private PasswordEncoder codificador;

    @Test
    void creaAdministradorYUsuarioCuandoNoExisten() {
        when(usuarios.findByUsername(anyString())).thenReturn(Optional.empty());
        when(usuarios.findByEmail(anyString())).thenReturn(Optional.empty());
        when(codificador.encode(anyString())).thenReturn("hash-bcrypt");

        DatosIniciales datos = new DatosIniciales(usuarios, codificador,
                "admin", "admin@example.invalid", "secreto-admin",
                "lector", "lector@example.invalid", "secreto-lector");

        datos.run();

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios, org.mockito.Mockito.times(2)).save(captor.capture());
        List<Usuario> guardados = captor.getAllValues();
        assertEquals("admin", guardados.get(0).getUsername());
        assertEquals(Usuario.Rol.ROLE_ADMIN, guardados.get(0).getRol());
        assertEquals("lector", guardados.get(1).getUsername());
        assertEquals(Usuario.Rol.ROLE_USER, guardados.get(1).getRol());
        assertTrue(guardados.stream().allMatch(usuario -> "hash-bcrypt".equals(usuario.getPasswordHash())));
    }

    @Test
    void noSobrescribeUnaCuentaExistente() {
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(new Usuario()));

        DatosIniciales datos = new DatosIniciales(usuarios, codificador,
                "admin", "admin@example.invalid", "secreto-admin",
                "", "", "");

        datos.run();

        verify(usuarios, never()).save(any(Usuario.class));
        verifyNoInteractions(codificador);
    }

    @Test
    void omiteLaCuentaSiFaltanVariables() {
        DatosIniciales datos = new DatosIniciales(usuarios, codificador,
                "", "", "",
                "", "", "");

        datos.run();

        verifyNoInteractions(usuarios, codificador);
    }

    @Test
    void omiteLaCuentaSiLaContrasenaEsDemasiadoCorta() {
        DatosIniciales datos = new DatosIniciales(usuarios, codificador,
                "admin", "admin@example.invalid", "123456",
                "", "", "");

        datos.run();

        verifyNoInteractions(usuarios, codificador);
    }
}
