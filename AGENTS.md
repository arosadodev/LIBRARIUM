# AGENTS.md

Guía de arquitectura, convenciones y límites del repositorio **LIBRARIUM** para agentes de IA y para cualquier persona que mantenga el proyecto.

## 1. Proyecto

- Plataforma web de gestión literaria: catálogo, reseñas, anotaciones y foro, con API REST y SPA.
- Paquete base: `ovh.emserv.librarium`.
- Backend: **Java 25**, Spring Boot 4.1.2, Spring MVC, Spring Data JPA/Hibernate, Spring Security, OAuth2 Resource Server, JJWT 0.11.5, BCrypt, Jakarta Bean Validation, Lombok y springdoc-openapi 2.8.9.
- Base de datos: **MySQL 8.4**, base `librarium_db`, puerto local `3308` (en Compose, `mysql:3306`).
- Frontend: HTML5, CSS3 y JavaScript Vanilla con **Vite 6**, servido por Nginx. Sin React, Vue ni gestor de estado.
- Autenticación: **JWT Bearer stateless**, HS256, emisor `librarium-api`, caducidad configurable (24 h por defecto), CSRF desactivado.
- Build: Maven Wrapper (`./mvnw`), Node/npm para el frontend, Docker/Compose para el despliegue.

### Herramienta de IA utilizada

El proyecto se ha desarrollado con **DeepSeek Harness**, un agente integrado en IntelliJ IDEA mediante `dsh-idea`. Puede leer y escribir archivos, compilar, ejecutar tests y lanzar peticiones HTTP. Sus cambios deben revisarse y validarse igual que los de cualquier colaborador.

## 2. Restricciones

- No añadas frameworks, lenguajes, gestores de estado ni ORMs distintos de Spring Data JPA sin justificarlo en el README.
- No añadas clases que no resuelvan un caso real: evita constantes, DTO o excepciones duplicadas.
- Mantén el código, los comentarios, los mensajes de la API y la documentación **en español**.
- No inventes comandos, resultados de tests, credenciales ni enlaces.
- No introduzcas secretos reales, correos personales, IPs privadas ni tokens en código, tests, documentación o ejemplos.
- Si añades una dependencia, actualiza `pom.xml`, el README y este documento si cambia la arquitectura.

## 3. Estructura

```text
src/main/java/ovh/emserv/librarium/
├── config/       ConfiguracionSeguridad, CorsConfig, SwaggerConfig, DatosIniciales
├── controller/   Controladores REST (auth, libros, reseñas, anotaciones, foros, usuarios)
├── dto/          Records de entrada/salida y validación
├── entity/       Entidades JPA (Usuario, Libro, Autor, Resena, Anotacion, ForoHilo, ForoRespuesta)
├── exception/    Excepciones de negocio, ApiError y ManejoErrores
├── repository/   Interfaces Spring Data JPA
├── service/      Lógica de negocio, JWT y Open Library
└── LibrariumApplication.java

frontend/
├── index.html
├── js/config.js  URL base y clave del token
├── js/api.js     Cliente HTTP, Bearer, token y errores
├── js/app.js     Vistas, eventos y estado de la SPA
├── css/styles.css
├── nginx.conf
└── Dockerfile

docs/
├── memoria.md
└── comprobaciones.sh

database/         scriptLibrarium.sql y diagrama
```

## 4. Convenciones de implementación

- Inyección de dependencias **por constructor**; sin `@Autowired` en atributos.
- DTO como `record`; entidades con Lombok y anotaciones JPA explícitas.
- Controladores delgados: validan el DTO, llaman al servicio y devuelven `ResponseEntity` cuando el código depende del resultado.
- Lógica de negocio en `service/`; los controladores no acceden a repositorios salvo comprobaciones puntuales de registro.
- Rutas en plural bajo `/api`; nombres de métodos en español (`crear`, `listar`, `actualizar`, `borrar`).
- Errores estandarizados con `ApiError`: `timestamp`, `status`, `error`, `message`, `path`. No añadas un `@ExceptionHandler(Exception.class)` genérico que convierta 403 en 500.
- `@Transactional` en servicios que leen relaciones `LAZY` y las convierten a DTO.
- El frontend no mezcla transporte y vistas: `js/api.js` centraliza fetch, token y errores; `js/app.js` solo renderiza y gestiona eventos.

## 5. Reglas de seguridad que no se pueden romper

1. **El autor sale de la autenticación**: `Authentication.getName()` es el `sub` del JWT (nick). Nunca se acepta el autor desde el cuerpo.
2. **JWT stateless**: `Authorization: Bearer <token>`; no hay cookies de sesión ni CSRF. No vuelvas a introducir un flujo CSRF sin retirar el Bearer y documentarlo.
3. **HS256 explícito**: la firma y `NimbusJwtDecoder` deben coincidir; el decodificador valida emisor, firma y caducidad.
4. **Roles**: `ROLE_USER` y `ROLE_ADMIN`. El registro siempre asigna `ROLE_USER`; el rol nunca se acepta del cliente.
5. **Propiedad de recursos**: reseñas, anotaciones, hilos y respuestas solo los edita o borra su propietario o un administrador.
6. **401 frente a 403**: 401 = token ausente, inválido o caducado; 403 = autenticado sin permiso. El frontend no debe cerrar la sesión ante un 403.
7. **Contraseñas**: BCrypt; mínimo 7 caracteres en registro y seed; nunca se devuelve el hash ni se imprime la contraseña.
8. **Secretos**: `JWT_SECRET`, `DB_PASSWORD` y `APP_INIT_*_PASSWORD` viven en `.env` o en el gestor de secretos. `.env` está ignorado por Git.
9. **Email**: solo se expone al propietario o a un administrador.
10. **Token en localStorage**: decisión consciente; un XSS podría leerlo. Mantén la CSP estricta, evita scripts de terceros y no añadas `eval`.

## 6. Configuración y secretos

- Variables principales: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION`, `CORS_ALLOWED_ORIGINS`, `JPA_DDL_AUTO`, `JPA_SHOW_SQL`, `APP_INIT_*` y `VITE_API_URL`.
- Se aceptan los nombres antiguos `LIBRARIUM_*` y `SPRING_DATASOURCE_*` como compatibilidad temporal; el código nuevo usa los nombres genéricos.
- `.env.example` es la única plantilla versionada y solo contiene marcadores ficticios. No copies un `.env` real.
- `DatosIniciales` es idempotente: si falta una variable, omite la cuenta; si el nick o el email existen, no sobrescribe. Nunca imprime contraseñas.
- No cambies `JWT_SECRET` en caliente sin asumir que todas las sesiones se invalidan.
- En producción, `JPA_DDL_AUTO=validate` y el esquema debe coincidir con las entidades; `JPA_SHOW_SQL=false`.

## 7. Validación

```bash
# Backend (JDK 25). H2 en modo MySQL; no requiere MySQL local.
./mvnw test

# Empaquetado
./mvnw -DskipTests package

# Frontend
cd frontend
npm ci
npm run build

# Sintaxis del script de comprobaciones
bash -n docs/comprobaciones.sh

# Comprobaciones HTTP (backend arrancado y usuarios iniciales configurados)
API_URL=http://localhost:8080 \
ADMIN_USERNAME=... ADMIN_PASSWORD=... \
USER_USERNAME=... USER_PASSWORD=... \
./docs/comprobaciones.sh
```

- La suite actual tiene 31 pruebas; si añades o cambias tests, actualiza el recuento en `docs/memoria.md`.
- No ejecutes tests contra una base de datos de producción.
- Si no puedes ejecutar una comprobación (sin JDK, sin MySQL, sin red), dilo y no afirmes que ha pasado.

## 8. Git y documentación

- Commits pequeños, atómicos y en español; explica el qué y el porqué.
- No incluyas `.env`, `target/`, `frontend/dist/`, `deploy/`, logs ni credenciales.
- Antes de commitear, revisa `git status` y que `.env` no esté en el staging.
- Mantén actualizados `README.md`, `AGENTS.md` y `docs/memoria.md` cuando cambien la arquitectura, la seguridad o los comandos.
- No reescribas el historial ni hagas `push` sin autorización explícita.
