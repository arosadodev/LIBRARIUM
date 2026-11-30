# Administración de LIBRARIUM

## Crear el primer administrador

El frontend **no ofrece ninguna opción para crear administradores**. El registro público (`POST /api/auth/register`) asigna siempre `ROLE_USER`, y el DTO de registro no acepta un rol.

### Opción A: inicialización automática con variables de entorno (recomendada)

`DatosIniciales` se ejecuta al arrancar la aplicación y crea las cuentas solo si faltan. Las credenciales se leen de `.env` (nunca del código):

```dotenv
APP_INIT_ADMIN_USERNAME=admin
APP_INIT_ADMIN_EMAIL=admin@example.invalid
APP_INIT_ADMIN_PASSWORD=CAMBIAR_POR_CONTRASENA_LARGA_Y_UNICA
APP_INIT_USER_USERNAME=lector
APP_INIT_USER_EMAIL=lector@example.invalid
APP_INIT_USER_PASSWORD=CAMBIAR_POR_CONTRASENA_LARGA_Y_UNICA
```

Reglas del seed:

- Si falta cualquier valor de una cuenta, esa cuenta **no se crea** y se registra un aviso.
- Si el nick o el email ya existen, **no se modifica** el rol, la contraseña ni el perfil.
- La contraseña se guarda siempre con BCrypt y debe tener al menos **7 caracteres**.
- Nunca se imprimen contraseñas en consola ni se escribe una contraseña real en este documento.
- La plantilla completa está en `.env.example`; el `.env` real está ignorado por Git.

### Opción B: registro manual y promoción por SQL

1. Arranca MySQL y la API.
2. Registra el usuario desde LIBRARIUM o con la API. El registro es público y no requiere token ni CSRF:

   ```bash
   curl -s -X POST "$API_URL/api/auth/register" \
     -H 'Content-Type: application/json' \
     -d "{\"username\":\"$APP_INIT_ADMIN_USERNAME\",\"email\":\"$APP_INIT_ADMIN_EMAIL\",\"password\":\"$APP_INIT_ADMIN_PASSWORD\"}"
   ```

3. Conéctate a la base de datos con una cuenta administrativa y cambia únicamente el rol:

   ```sql
   UPDATE usuarios
   SET rol = 'ROLE_ADMIN'
   WHERE email = 'admin@example.invalid';
   ```

4. Inicia sesión para recibir un JWT con `ROLE_ADMIN`:

   ```bash
   curl -s -X POST "$API_URL/api/auth/login" \
     -H 'Content-Type: application/json' \
     -d "{\"username\":\"$APP_INIT_ADMIN_USERNAME\",\"password\":\"$APP_INIT_ADMIN_PASSWORD\"}"
   ```

   La respuesta incluye `token`, `username` y `rol`. Para las llamadas protegidas, envía ese token:

   ```bash
   curl -s "$API_URL/api/auth/session" \
     -H "Authorization: Bearer $TOKEN"
   ```

5. El JWT caduca a las 24 horas por defecto (`JWT_EXPIRATION`). Al caducar, el frontend borra el token y pide iniciar sesión de nuevo.

La contraseña se guarda mediante BCrypt durante el registro. No insertes una contraseña plana directamente en SQL ni publiques credenciales. Protege el acceso a MySQL y utiliza una contraseña larga y única.

## Permisos

Los administradores pueden gestionar contenido protegido cuando el servicio comprueba el rol: reseñas, anotaciones, hilos y respuestas. El frontend no permite seleccionar ni editar roles; la autorización real siempre se aplica en el backend.

La API es stateless: no hay cookies de sesión ni CSRF. El token se envía en `Authorization: Bearer`. Un `401` indica token ausente, inválido o caducado; un `403` indica que la cuenta autenticada no tiene permiso para esa operación.
