# Administración de LIBRARIUM

## Crear el primer administrador

El frontend **no ofrece ninguna opción para crear administradores**. El registro público (`POST /api/auth/register`) asigna siempre `ROLE_USER`, y el DTO de registro no acepta un rol.

1. Arranca MySQL y la API.
2. Registra el usuario normalmente desde LIBRARIUM o con la API. El registro es público y no requiere token ni CSRF:

   ```bash
   curl -s -X POST https://librarium-api.emserv.ovh/api/auth/register \
     -H 'Content-Type: application/json' \
     -d '{"username":"admin","email":"admin@example.invalid","password":"<APP_INIT_ADMIN_PASSWORD>"}'
   ```

3. Conéctate a la base de datos con una cuenta administrativa y cambia únicamente el rol:

   ```sql
   UPDATE usuarios
   SET rol = 'ROLE_ADMIN'
   WHERE email = 'admin@example.invalid';
   ```

4. Inicia sesión otra vez para recibir un JWT con `ROLE_ADMIN`:

   ```bash
   curl -s -X POST https://librarium-api.emserv.ovh/api/auth/login \
     -H 'Content-Type: application/json' \
     -d '{"username":"admin","password":"<APP_INIT_ADMIN_PASSWORD>"}'
   ```

   La respuesta incluye `token`, `username` y `rol`. Para las llamadas protegidas, envía ese token:

   ```bash
   curl -s https://librarium-api.emserv.ovh/api/auth/session \
     -H "Authorization: Bearer <token>"
   ```

5. El JWT caduca a las 24 horas por defecto (`JWT_EXPIRATION`). Al caducar, el frontend borra el token y pide iniciar sesión de nuevo.

La contraseña se guarda mediante BCrypt durante el registro. No se debe insertar una contraseña plana directamente en SQL ni publicar credenciales. Protege el acceso a MySQL y utiliza una contraseña larga y única.

## Permisos

Los administradores pueden gestionar contenido protegido cuando el servicio comprueba el rol: reseñas, anotaciones, hilos y respuestas. El frontend no permite seleccionar ni editar roles; la autorización real siempre se aplica en el backend.

La API es stateless: no hay cookies de sesión ni CSRF. El token se envía en `Authorization: Bearer`. Un `401` indica token ausente, inválido o caducado; un `403` indica que la cuenta autenticada no tiene permiso para esa operación.
