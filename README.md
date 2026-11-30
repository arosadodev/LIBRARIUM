# LIBRARIUM

LIBRARIUM es una plataforma web de gestión literaria: catálogo de libros integrado con Open Library, reseñas, anotaciones personales de lectura y un foro comunitario. El repositorio contiene la API REST en Spring Boot y el cliente web (SPA) en HTML5, CSS3 y JavaScript Vanilla servido con Nginx.

> **Nombre del repositorio:** el remoto de GitHub debe llamarse exactamente **`LIBRARIUM`** (o `librarium` si se opta por minúsculas, pero manteniendo la misma forma en la URL, el README y las imágenes). En GitHub el nombre conserva mayúsculas y minúsculas; en sistemas de archivos que no distinguen mayúsculas, clona siempre con la URL exacta del remoto.

## Documentación

- [Memoria del proyecto](docs/memoria.md): introducción, análisis, arquitectura, implementación, pruebas y conclusiones.
- [Guía de administración](admin.md): creación del primer administrador y permisos.
- [AGENTS.md](AGENTS.md): arquitectura, convenciones, reglas de seguridad y comandos.
- [Script de comprobaciones](docs/comprobaciones.sh): verificación HTTP con `curl` y `jq`.
- Swagger UI: `/swagger-ui/index.html` con la API en ejecución.

## Estado actual

- El paquete base es `ovh.emserv.librarium`.
- La aplicación principal es `ovh.emserv.librarium.LibrariumApplication`.
- Java 25 y Spring Boot 4.1.2 son los entornos objetivos reales.
- El proyecto se compila con Maven Wrapper (`./mvnw test`).
- La base de datos objetivo es MySQL 8.4 sobre `localhost:3308`, con un esquema relacional de ocho tablas: `usuarios`, `libros`, `autores`, `libros_autores`, `resenas`, `anotaciones_guias`, `foro_hilos` y `foro_respuestas`.
- La autenticación es **stateless con JWT**: `POST /api/auth/login` devuelve el token en el cuerpo y el cliente lo envía en `Authorization: Bearer <token>`. Las contraseñas se guardan con BCrypt y la autorización se basa en `ROLE_USER` y `ROLE_ADMIN`.
- El JWT caduca a las 24 horas por defecto. La caducidad se configura con `jwt.expiration` (`JWT_EXPIRATION`).
- Como no se usan cookies de autenticación ni sesión HTTP, **CSRF está desactivado**: no hay credenciales ambientales que un tercer origen pueda reutilizar. El token se guarda en `localStorage`; esta decisión prioriza la simplicidad y la paridad con el proyecto de referencia, a cambio de que un XSS podría leerlo. La CSP de Nginx y la ausencia de scripts de terceros reducen ese riesgo (ver «Seguridad»).
- La clave de firma se carga desde la propiedad obligatoria `jwt.secret` (o variable de entorno `JWT_SECRET`). Nunca se almacena en el repositorio.
- En producción, la clave de firma debe persistir en el archivo de secretos protegido del servidor (o en el `.env` privado de Compose) y mantenerse igual entre reinicios y despliegues.
- Frontend y API se despliegan por separado: frontend en `librarium.emserv.ovh`, API en `librarium-api.emserv.ovh`. CORS solo permite el origen del frontend.
- Se integra con la API pública de Open Library para buscar libros e importar datos mínimos al catálogo local (`open_library_key`, título, ISBN, autores y año).
- La documentación interactiva OpenAPI/Swagger UI se expone en `/swagger-ui/index.html`.

## Arquitectura por capas

- **controller:** recibe HTTP, valida el DTO, delega en el servicio y devuelve `ResponseEntity` cuando el resultado lo exige.
- **service:** concentra las reglas de negocio, la propiedad de recursos, el JWT y la integración con Open Library.
- **repository:** interfaces Spring Data JPA; no hay SQL manual en los controladores.
- **entity / dto:** entidades JPA y `record` de entrada/salida; nunca se expone el hash de contraseña.
- **config:** seguridad stateless, CORS, OpenAPI y `DatosIniciales`.
- **exception:** `ApiError` y `ManejoErrores` para 400/401/403/404/409/500.
- **frontend:** `js/api.js` centraliza el transporte y `js/app.js` las vistas; Nginx sirve el `dist/` de Vite.

El navegador solo habla con la API por HTTPS y `Authorization: Bearer`; la API habla con MySQL por JPA y con Open Library por HTTPS. El despliegue separa frontend, API y base de datos.

## Estructura principal del código

```text
src/main/java/ovh/emserv/librarium/
├── config/         Seguridad (JWT, BCrypt, CORS) y OpenAPI
├── controller/     Controladores REST
├── dto/            Objetos de transferencia y validación de entrada/salida
├── entity/         Entidades JPA
├── exception/      Excepciones de negocio y manejador global
├── repository/     Interfaces Spring Data JPA
├── service/        Lógica de negocio y casos de uso
└── LibrariumApplication.java

frontend/
├── index.html      Shell de la SPA
├── js/config.js    URL base de la API
├── js/api.js       Cliente HTTP, token y errores
├── js/app.js       Vistas, sesión y llamadas a la API
├── css/styles.css  Hoja de estilos
├── nginx.conf      Cabeceras de seguridad y fallback SPA
└── dist/           Build de producción generado con Vite (ignorado por Git)
```

`frontend/dist/` se reconstruye con `npm run build` o con la imagen Docker; no se versiona.

## Entidades y relaciones

- `Usuario`: credenciales, datos de perfil y rol (`ROLE_USER`, `ROLE_ADMIN`). El nick es único y se usa como `sub` del JWT.
- `Libro`: datos del catálogo y clave única de Open Library cuando proceda.
- `Autor` y `libros_autores`: autores y relación muchos-a-muchos con los libros.
- `Resena`: valoración (1-5) y texto asociado a un libro y un usuario. Un usuario solo puede tener una reseña por libro.
- `Anotacion`: cita, análisis o referencia vinculada a una página o capítulo de un libro.
- `ForoHilo`: tema de debate vinculado a una obra.
- `ForoRespuesta`: intervención en un hilo.

## Puntos de entrada de la API

La API expone los siguientes recursos principales bajo `/api`:

- `/api/auth/register`: registro público (`POST`) con hash BCrypt. No requiere token.
- `/api/auth/login`: autenticación (`POST`); devuelve `{ token, username, rol }`. No requiere token.
- `/api/auth/session`: datos de la sesión actual; requiere `Authorization: Bearer`.
- `/api/auth/logout`: cierre explícito (`POST`, `204`). La API no guarda sesión que revocar; el cliente descarta el token.
- `/api/libros`: catálogo local (listado, detalle y búsqueda por título, ISBN y autor).
- `/api/libros/buscar?q=...`: búsqueda en el catálogo local.
- `/api/libros/buscar-externo?q=...`: consulta en tiempo real a Open Library.
- `/api/libros/importar`: importación de obras externas al catálogo local; requiere token.
- `/api/resenas`: consulta pública de reseñas y creación, edición o borrado por el propietario o un administrador.
- `/api/anotaciones`: gestión de citas y notas de lectura.
- `/api/foros` y `/api/foros/{hiloId}/respuestas`: hilos y respuestas de discusión.
- `/api/usuarios/me` y `/api/usuarios/{username}`: perfil propio y perfiles públicos.

La colección completa, con parámetros y códigos de respuesta, está en Swagger UI.

## Seguridad

- **Contraseñas:** BCrypt con factor por defecto; nunca se devuelve el hash.
- **JWT:** firmado con HS256, emisor `librarium-api`, validado por `NimbusJwtDecoder` (firma, emisor y caducidad). Se firma siempre HS256 para que la validación no dependa de la longitud de la clave.
- **Autorización:** reglas de ruta en `ConfiguracionSeguridad` y comprobación de propiedad en los servicios (reseñas, anotaciones, hilos y respuestas). Un usuario solo edita o borra lo suyo; `ROLE_ADMIN` puede moderar.
- **CSRF:** desactivado porque la API no usa cookies de sesión. El token va en una cabecera explícita, no en una credencial ambiental.
- **Almacenamiento del token:** `localStorage` (`librarium_token`). Es una decisión consciente alineada con el proyecto de referencia; el riesgo de XSS se mitiga con CSP estricta, sin scripts de terceros y con caducidad de 24 h. Para un endurecimiento futuro: cookies `HttpOnly` + CSRF o tokens de acceso de corta duración con refresh rotatorio.
- **CORS:** solo los orígenes configurados en `CORS_ALLOWED_ORIGINS`; se permite la cabecera `Authorization` y no se permiten credenciales.
- **Secretos:** `JWT_SECRET` y credenciales MySQL viven en `.env` (ignorado por Git) o en el gestor de secretos del servidor.

## Requisitos de ejecución

- Java 25.
- Docker o MySQL 8.x / 9.x local disponible en el puerto `3308`.
- Clave de firma JWT en Base64 de al menos 32 bytes (`JWT_SECRET`).

## Puesta en marcha

1. Clonar el repositorio con el nombre exacto (`LIBRARIUM`).
2. Crear la base de datos `librarium_db` con `database/scriptLibrarium.sql`.
3. Configurar la clave JWT, la caducidad y las credenciales de MySQL mediante variables de entorno antes de iniciar:

   ```bash
   export JWT_SECRET="$(openssl rand -base64 48)"
   export JWT_EXPIRATION=86400000
   export DB_URL="jdbc:mysql://localhost:3308/librarium_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true"
   export DB_USERNAME="tu_usuario_mysql"
   export DB_PASSWORD="tu_contrasena_mysql"
   ```

   La plantilla completa, con las variables de los usuarios iniciales, está en `.env.example`. No copies valores reales al README ni a Git.

4. Arrancar la API con `./mvnw spring-boot:run` (puerto `8080`, salvo que se modifique `server.port`).
5. Arrancar el frontend con `cd frontend && npm install && npm run dev` y abrir la URL de Vite (normalmente `http://localhost:5173`).

No se deben versionar credenciales reales. La configuración local debe migrarse a variables de entorno o perfiles de Spring antes de publicar el proyecto.

### Variables de entorno principales

| Variable | Uso |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexión MySQL. La URL local tiene un valor por defecto no sensible. |
| `JWT_SECRET` | Clave Base64 de al menos 32 bytes; obligatoria. |
| `JWT_EXPIRATION` | Caducidad en milisegundos (24 h por defecto). |
| `CORS_ALLOWED_ORIGINS` | Orígenes permitidos, separados por comas. |
| `JPA_DDL_AUTO`, `JPA_SHOW_SQL` | Esquema (`update` en local, `validate` en producción) y SQL en logs. |
| `APP_INIT_ADMIN_USERNAME`, `APP_INIT_ADMIN_EMAIL`, `APP_INIT_ADMIN_PASSWORD` | Administrador inicial opcional. |
| `APP_INIT_USER_USERNAME`, `APP_INIT_USER_EMAIL`, `APP_INIT_USER_PASSWORD` | Usuario de demostración opcional. |
| `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD` | Servicio MySQL de Compose. |
| `VITE_API_URL` | URL pública de la API en el build del frontend. |

La plantilla completa y los valores ficticios están en `.env.example`.

## Usuarios iniciales

`DatosIniciales` crea las cuentas al arrancar solo si están definidas las variables `APP_INIT_*`:

- Si falta cualquier valor de una cuenta, esa cuenta no se crea y se registra un aviso.
- Si el nick o el email ya existen, no se modifica el rol, la contraseña ni el perfil.
- La contraseña se cifra con BCrypt, debe tener al menos 7 caracteres y nunca se imprime.
- No hay contraseñas por defecto en el código. Para el flujo manual, consulta [admin.md](admin.md).

No copies credenciales reales a este README, a `.env.example` ni a los commits.

Para Docker de producción, copia `.env.example` a `.env`, cambia todos los marcadores por valores aleatorios y conserva ese `.env` solo en el servidor con permisos restringidos (`chmod 600 .env`). Puedes generar contraseñas MySQL con `openssl rand -hex 32` y la clave JWT con `openssl rand -base64 48`. El `.env` está excluido de Git y de las imágenes; no lo regeneres en cada despliegue. En un volumen MySQL ya inicializado, cambiar `MYSQL_PASSWORD` en `.env` no cambia la contraseña guardada dentro de MySQL; hay que actualizar el usuario también en el servidor y reiniciar la API con el mismo valor.

### Imagen Docker del backend

Construir la imagen del backend desde la raíz del proyecto:

```bash
docker build -t librarium-api .
```

El comando anterior solo construye la API; necesita una base de datos MySQL accesible y las variables de configuración indicadas arriba para arrancar. Para el despliegue completo, configura `.env` en el servidor y arranca los tres servicios:

```bash
docker compose --env-file .env -f docker-compose.prod.yml up -d --build
```

El proxy HTTPS del servidor debe enrutar `librarium.emserv.ovh` a `127.0.0.1:8082` y `librarium-api.emserv.ovh` a `127.0.0.1:8081`. El vhost de la API debe reenviar las peticiones `/api/**` a Spring Boot sin restringir métodos: login y registro usan `POST`, las operaciones protegidas usan `POST`/`PUT`/`PATCH`/`DELETE`, y las llamadas cross-origin requieren `OPTIONS` para el preflight CORS. No dirijas esos paths al contenedor estático del frontend: nginx allí sirve la SPA, no implementa la API. Mantén la base de datos sin puertos publicados. Si cambias `VITE_API_URL`, ajusta también `connect-src` en `frontend/nginx.conf` y el origen permitido en CORS.

Si el navegador recibe `405 Method Not Allowed` en `/api/auth/login` o `/api/auth/register`, verifica primero el destino del vhost `librarium-api.emserv.ovh`, el método reenviado por el proxy y que frontend y API se hayan reconstruido desde la misma versión del repositorio. El backend actual implementa ambos endpoints como `POST`.

Si una petición protegida devuelve `401`, el token no se ha enviado, ha caducado o la firma no coincide. Comprueba que el cliente envía `Authorization: Bearer <token>`, que `JWT_SECRET` no ha cambiado entre reinicios y que el reloj del servidor está sincronizado. El frontend borra el token, abre el login y muestra un aviso cuando recibe un `401`; un `403` significa que el token es válido pero la cuenta no tiene permiso, y no debe provocar el cierre de sesión.

`mysql` debe ser el nombre o alias de red del contenedor MySQL. No se debe copiar `.env` dentro de la imagen ni publicar secretos en el repositorio.

Para el despliegue de producción existe una guía operativa separada y privada, fuera del contenido público del repositorio. La carpeta `deploy/` está ignorada por Git para evitar publicar infraestructura, dominios internos o variables de operación.

## Comprobaciones de la API

El script `docs/comprobaciones.sh` valida salud, login, sesión, 401, 400, 404 y 403 de propiedad. Requiere `curl` y `jq`, el backend arrancado y usuarios iniciales configurados:

```bash
API_URL=http://localhost:8080 \
ADMIN_USERNAME=... ADMIN_PASSWORD=... \
USER_USERNAME=... USER_PASSWORD=... \
./docs/comprobaciones.sh
```

Si no defines `USER_*`, el caso 403 se omite. Si el catálogo está vacío, también se omite porque no hay un libro sobre el que crear y limpiar la reseña de prueba. El script no contiene credenciales reales.

## Próximos bloques técnicos

1. Añadir más pruebas de integración MockMvc y de repositorios.
2. Versionar las migraciones de base de datos (Flyway) y mantener el script de instalación alineado con las entidades.
3. Valorar refresh tokens con rotación o una lista de revocación para acortar la vida del token de acceso.
4. Completar ejemplos de permisos y errores en OpenAPI.

El seguimiento de cada bloque se realiza mediante los hitos y tareas del proyecto.
