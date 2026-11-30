# LIBRARIUM

![Logotipo](img/logo.png)

**Proyecto intermodular · 2º Desarrollo de Aplicaciones Multiplataforma**  
**IES Juan Bosco · Curso 2026-2027**

**Autor/a:** Andrés Rosado  
**Repositorio:** <https://github.com/arosadodev/LIBRARIUM>

---

## Índice

1. [Introducción](#1-introducción)
2. [Análisis de requerimientos](#2-análisis-de-requerimientos)
3. [Diseño y planificación](#3-diseño-y-planificación)
4. [Implementación y pruebas](#4-implementación-y-pruebas)
5. [Documentación](#5-documentación)
6. [Mantenimiento y evolución](#6-mantenimiento-y-evolución)
7. [Conclusiones](#7-conclusiones)
8. [Declaración de uso de IA generativa](#8-declaración-de-uso-de-ia-generativa)
9. [Bibliografía y referencias](#9-bibliografía-y-referencias)

---

## 1. Introducción

### 1.1. Presentación del proyecto

**LIBRARIUM** es una plataforma web de gestión literaria pensada para lectores que quieren reunir en un mismo espacio su catálogo, sus opiniones, sus notas de lectura y la conversación con otros lectores. La aplicación permite buscar obras en un catálogo local, ampliarlo consultando la API pública de Open Library, guardar lecturas favoritas, publicar reseñas, anotar citas o reflexiones por capítulo o página y participar en un foro comunitario organizado por hilos y respuestas. Incluye además un panel de administración para supervisar usuarios y moderar contenidos.

El proyecto se ha construido con una **arquitectura desacoplada cliente-servidor**:

- **Cliente web (SPA):** HTML5, CSS3 y JavaScript Vanilla, empaquetado con Vite y servido como sitio estático por Nginx. No usa framework de interfaz ni gestor de estado externo.
- **Cliente Movil (Android+Kotlin):** Android Studio y Kotlin para comunicarse con la API REST.
- **API REST:** Spring Boot 4.1.2 sobre Java 25, con Spring MVC, Spring Data JPA/Hibernate, Jakarta Bean Validation, Spring Security y documentación OpenAPI/Swagger.
- **Base de datos:** MySQL 8.4, con un modelo relacional de ocho tablas: `usuarios`, `libros`, `autores`, `libros_autores`, `resenas`, `anotaciones_guias`, `foro_hilos` y `foro_respuestas`.
- **Seguridad:** autenticación stateless con JWT firmado en HS256, contraseñas con BCrypt, autorización por roles (`ROLE_USER` y `ROLE_ADMIN`) y comprobación de propiedad en los servicios.
- **Integración externa:** API de Open Library para búsqueda e importación de metadatos bibliográficos.
- **Despliegue:** Docker y Docker Compose para API, frontend y MySQL; Nginx como servidor estático y proxy HTTPS del servidor; GitHub Actions para integración continua.

La versión documentada en esta memoria es la que corresponde al repositorio y a la entrega del hito. El catálogo local puede estar vacío en una instalación nueva: las obras se incorporan mediante la importación desde Open Library o mediante los datos que se añadan en la base de datos.

### 1.2. Objetivos del proyecto

**Objetivo general:**

Diseñar, implementar, desplegar y documentar una plataforma web completa de gestión literaria que unifique catálogo, reseñas, anotaciones personales y comunidad, con una API REST segura y desacoplada y un cliente web accesible desde cualquier navegador.

**Objetivos específicos técnicos:**

- Modelar una base de datos relacional normalizada de ocho tablas, con claves primarias, claves foráneas, restricciones de unicidad y borrados en cascada coherentes.
- Implementar una API REST con Spring Boot, separando controladores, servicios, repositorios, entidades y DTO.
- Aplicar validación de entrada, manejo global de errores y códigos HTTP semánticos.
- Proteger la API con JWT HS256, BCrypt y autorización por rol y por propiedad del recurso.
- Documentar la API con OpenAPI 3 y Swagger UI.
- Construir una SPA responsive sin frameworks, con navegación por hash, formularios accesibles y mensajes de error claros.
- Integrar Open Library para buscar e importar libros y gestionar portadas ausentes.
- Preparar el despliegue con Docker, Nginx y variables de entorno, sin secretos en el repositorio.
- Incorporar pruebas automatizadas de servicios, controladores y del flujo completo de autenticación.

**Objetivos específicos funcionales:**

- Permitir el registro, el inicio de sesión, la restauración de sesión y el cierre de sesión.
- Ofrecer un catálogo con búsqueda local, búsqueda externa e importación de obras.
- Permitir guardar lecturas favoritas en el navegador.
- Permitir publicar, editar y eliminar reseñas con puntuación de 1 a 5.
- Permitir crear, editar y eliminar anotaciones de tipo cita, análisis o referencia.
- Permitir abrir hilos de foro, responder y moderar conversaciones.
- Ofrecer perfiles públicos con la actividad lectora y un perfil propio editable.
- Proporcionar un panel de administración con métricas, directorio de lectores, catálogo y moderación.

### 1.3. Justificación del proyecto

La lectura digital y los clubes de lectura han crecido, pero la información del lector suele estar dispersa: un catálogo en una aplicación de reseñas, las citas en una libreta o en una aplicación de notas, el seguimiento de lecturas en una hoja de cálculo y las conversaciones en grupos de mensajería. Esa fragmentación obliga a saltar entre herramientas, duplica datos y dificulta encontrar una nota o una opinión meses después.

LIBRARIUM responde a esa necesidad con una propuesta integrada:

- **Un único lugar para el ciclo de lectura:** descubrir, guardar, leer, anotar, reseñar y conversar.
- **Catálogo ampliable:** la integración con Open Library permite incorporar obras que no están en el catálogo local sin renunciar a una base de datos propia.
- **Comunidad sin ruido:** el foro está vinculado a libros concretos, lo que mantiene las conversaciones contextualizadas.
- **Arquitectura desacoplada:** la API REST documentada permite incorporar en el futuro un cliente móvil, un cliente de administración o una integración con otro sistema sin reescribir el backend.
- **Valor académico:** el proyecto aplica de forma conjunta bases de datos, programación orientada a objetos, desarrollo web, seguridad, pruebas, contenedores y documentación, que son competencias centrales del ciclo DAM.
- **Control y privacidad:** los datos se alojan en una base de datos propia; no se depende de la cuenta de un tercero para conservar las lecturas y las notas.

La decisión de usar una SPA ligera y una API stateless no es casual: reduce el acoplamiento, facilita el despliegue independiente de frontend y backend y permite razonar la seguridad en torno a un token explícito. El apartado 4.2 explica las ventajas y los compromisos de esta elección.

---

## 2. Análisis de requerimientos

### 2.1. Identificación de necesidades y requerimientos

**Requisitos funcionales**

| Código | Descripción | Prioridad |
|---|---|---|
| RF01 | El visitante puede registrarse con un nick único, un email único y una contraseña de al menos 7 caracteres. | Alta |
| RF02 | El usuario puede iniciar sesión con su nick y contraseña; la API devuelve un JWT con su rol. | Alta |
| RF03 | El cliente restaura la sesión al recargar si el token sigue siendo válido y la cierra al caducar o al pulsar «Salir». | Alta |
| RF04 | El usuario puede consultar y editar su perfil (nick y biografía). | Alta |
| RF05 | Cualquier visitante puede consultar el catálogo, el detalle de un libro y buscar por título, autor o ISBN. | Alta |
| RF06 | El usuario autenticado puede buscar obras en Open Library e importarlas al catálogo local. | Alta |
| RF07 | El usuario puede guardar y quitar lecturas favoritas en su biblioteca personal del navegador. | Media |
| RF08 | El usuario autenticado puede publicar una reseña por libro, con puntuación de 1 a 5 y comentario, y editarla o borrarla. | Alta |
| RF09 | El usuario autenticado puede crear anotaciones de tipo cita, análisis o referencia, indicando capítulo y página opcionales. | Alta |
| RF10 | El usuario autenticado puede abrir hilos de foro vinculados a un libro, responder y editar o borrar sus aportaciones. | Alta |
| RF11 | El administrador puede moderar reseñas, anotaciones, hilos y respuestas, y consultar métricas y el directorio de lectores. | Alta |
| RF12 | Cualquier visitante puede consultar perfiles públicos con la actividad lectora que el sistema expone. | Media |
| RF13 | La interfaz muestra mensajes claros ante errores de validación, permisos, sesión caducada o fallo de red. | Alta |
| RF14 | La interfaz se adapta a escritorio, tableta y móvil, con menú de navegación colapsable. | Media |

**Requisitos no funcionales**

| Código | Descripción |
|---|---|
| RNF01 | Las contraseñas se almacenan con BCrypt y nunca se devuelven en las respuestas. |
| RNF02 | La API es stateless y valida el JWT en cada petición; no crea sesiones HTTP. |
| RNF03 | La autorización se aplica en el backend: un usuario no puede modificar recursos ajenos aunque conozca su identificador. |
| RNF04 | La API devuelve JSON y códigos HTTP coherentes; los errores de validación se agrupan por campo. |
| RNF05 | La documentación OpenAPI está disponible y se mantiene actualizada con los endpoints. |
| RNF06 | El sistema es portable: se levanta con Docker Compose y variables de entorno, sin secretos versionados. |
| RNF07 | El frontend es estático y cacheable; el backend expone un endpoint de salud para el orquestador. |
| RNF08 | El código, los comentarios y los mensajes de la aplicación están en español y siguen una estructura por capas. |
| RNF09 | El sistema minimiza datos personales y aplica medidas de seguridad proporcionadas al riesgo (ver 2.4). |

### 2.2. Identificación del público

El público principal son **lectores adultos y jóvenes a partir de 16 años** con hábitos digitales básicos: estudiantes de secundaria y formación profesional, miembros de clubes de lectura, docentes y personas que llevan un registro personal de sus lecturas. Se espera que usen la aplicación principalmente desde el móvil para consultar el catálogo y el foro, y desde el escritorio para escribir reseñas y anotaciones largas.

También existe un perfil **administrador**: una persona responsable de la comunidad que modera contenidos, revisa métricas y mantiene el catálogo. No necesita conocimientos de programación, pero sí criterio para aplicar las normas de convivencia.

Las necesidades especiales que se han tenido en cuenta son:

- Interfaz en español, con textos claros y formularios con etiquetas y mensajes de error.
- Navegación mediante teclado y estructura semántica (encabezados, botones, enlaces, `aria-label` en los controles compactos).
- Diseño responsive con puntos de ruptura en 980 px y 620 px.
- Contraste alto entre texto y fondo en el tema oscuro, y tamaños de fuente legibles.
- Carga rápida en conexiones modestas: el cliente es estático y las operaciones pesadas se delegan en la API.

### 2.3. Estudio de mercado y competencia

| Aplicación | Puntos fuertes | Puntos débiles | Diferencia con LIBRARIUM |
|---|---|---|---|
| Goodreads | Gran base de datos, reseñas y estanterías; integración con Amazon. | Interfaz sobrecargada, recomendaciones opacas y funciones sociales muy condicionadas por el ecosistema Amazon. | LIBRARIUM es un proyecto acotado, sin publicidad ni recomendaciones opacas, con foro por libro y anotaciones propias. |
| StoryGraph | Enfoque en hábitos de lectura, estadísticas y recomendaciones por estado de ánimo. | Menos orientado a la conversación comunitaria y a las notas extensas por capítulo. | LIBRARIUM combina seguimiento, reseñas, anotaciones y foro en una sola arquitectura docente y auditable. |
| LibraryThing | Catalogación muy detallada y potente para bibliotecas personales. | Curva de aprendizaje alta y experiencia móvil mejorable. | LIBRARIUM simplifica la catalogación y prioriza la experiencia de lectura y comunidad. |
| Fable | Comunidad, clubes de lectura y descubrimiento social. | Ecosistema cerrado y dependiente de su aplicación móvil. | LIBRARIUM es una aplicación web abierta, desplegable y con API documentada. |
| Notion / Notion + plantillas de lectura | Flexibilidad total para notas y bases de datos. | No hay catálogo bibliográfico, ni reseñas públicas, ni foro, ni permisos por rol. | LIBRARIUM ofrece un modelo de datos específico y una API REST con reglas de negocio. |
| Discord / Reddit | Conversación inmediata y comunidades grandes. | El contenido se dispersa, no está vinculado a libros concretos y no hay catálogo ni reseñas estructuradas. | El foro de LIBRARIUM está vinculado a cada obra y convive con la ficha del libro. |

El análisis no pretende competir con plataformas consolidadas, sino demostrar una solución completa y mantenible para el contexto académico, con decisiones técnicas justificadas y una experiencia coherente.

### 2.4. Protección de datos

**Datos personales tratados:**

- Identificadores de cuenta: nick y email.
- Credenciales: contraseña en forma de hash BCrypt (nunca en claro).
- Perfil: descripción o biografía opcional y fecha de registro.
- Actividad: reseñas, anotaciones, hilos, respuestas y fechas de creación.
- Datos técnicos: dirección IP y logs del servidor/proxy, necesarios para seguridad y diagnóstico.

**Finalidades y base jurídica:**

- Prestación del servicio solicitado por el usuario (registro, catálogo, reseñas, anotaciones y foro): ejecución de un contrato o relación de servicio.
- Seguridad, prevención de abuso y diagnóstico: interés legítimo del responsable.
- Comunicaciones solicitadas por el usuario: consentimiento.
- No se realiza publicidad ni elaboración de perfiles comerciales.

**Minimización y conservación:**

- Solo se solicitan los datos imprescindibles para crear la cuenta y usar las funciones.
- Los datos se conservan mientras la cuenta esté activa; las publicaciones pueden eliminarse desde la propia aplicación o por el administrador.
- No se recogen datos sensibles (salud, ideología, religión, etc.) ni se pide documentación de identidad.
- Los datos de Open Library se consultan con el término de búsqueda; no se envían credenciales ni datos personales del lector.

**Derechos de las personas:**

- Acceso, rectificación, supresión, oposición, limitación y portabilidad.
- El usuario puede rectificar su nick y biografía desde «Mi perfil» y eliminar sus reseñas, anotaciones, hilos y respuestas.
- La supresión completa de la cuenta no está automatizada en esta versión; se atiende mediante solicitud al responsable. Se documenta como mejora pendiente en el apartado 6.1.

**Medidas de seguridad:**

- HTTPS en producción, contraseñas con BCrypt, JWT firmado y caducidad de 24 horas.
- CORS restringido al origen del frontend y CSP estricta en Nginx.
- Secretos en `.env` fuera de Git, permisos restringidos y rotación manual de la clave JWT.
- Separación de roles y comprobación de propiedad en el backend.
- Copias de seguridad de la base de datos y registro de auditoría del proxy (según la infraestructura del servidor).

**Cookies y almacenamiento local:**

- La aplicación no usa cookies de autenticación ni de analítica.
- El JWT se guarda en `localStorage` (`librarium_token`) y las lecturas favoritas en `librarium_favorites`. Es un almacenamiento técnico necesario para el funcionamiento solicitado; no se comparte con terceros.
- No se muestran banners de consentimiento porque no hay cookies publicitarias ni analíticas; si en el futuro se añaden, será necesario implantar un mecanismo de consentimiento previo.

---

## 3. Diseño y planificación

### 3.1. Arquitectura del proyecto

La arquitectura sigue el estilo **cliente ligero + API REST + base de datos relacional**, con integración de un servicio externo y documentación generada a partir del propio backend.

```mermaid
flowchart LR
    U[Usuario con navegador] -->|HTTPS| N[Nginx<br/>SPA estática]
    N -->|HTML, CSS y JS| U
    U -->|REST/JSON<br/>Authorization: Bearer| A[API REST<br/>Spring Boot 4.1.2]
    A -->|JPA / Hibernate| D[(MySQL 8.4<br/>librarium_db)]
    A -->|HTTPS / JSON| O[Open Library API]
    A -->|OpenAPI 3| S[Swagger UI]
    A -->|Actuator| H[Health checks]
```

En producción, el frontend y la API se publican en orígenes distintos (`librarium.emserv.ovh` y `librarium-api.emserv.ovh`). El navegador carga la SPA desde Nginx y esta llama a la API por HTTPS con el token en la cabecera `Authorization`. La API no guarda sesión: cada petición se autentica y autoriza de forma independiente. MySQL no se expone a Internet; solo la API lo alcanza en la red interna de Docker.

**Tecnologías utilizadas**

| Componente | Tecnología | Versión / configuración |
|---|---|---|
| Lenguaje backend | Java | 25 |
| Framework backend | Spring Boot | 4.1.2 |
| Web | Spring MVC / `spring-boot-starter-webmvc` | Incluido en Boot |
| Persistencia | Spring Data JPA + Hibernate | Incluido en Boot |
| Seguridad | Spring Security + OAuth2 Resource Server | Incluido en Boot |
| Tokens | JJWT (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`) | 0.11.5 |
| Hash de contraseñas | BCrypt (`BCryptPasswordEncoder`) | Factor por defecto |
| Validación | Jakarta Bean Validation | Incluida en Boot |
| Documentación | springdoc-openapi + Swagger UI | 2.8.9 |
| Observabilidad | Spring Boot Actuator | Health/readiness |
| Build backend | Maven Wrapper | Maven 3.10.0 |
| Base de datos | MySQL | 8.4, `utf8mb4` |
| Frontend | HTML5, CSS3, JavaScript ES2022 | Sin framework |
| Build frontend | Vite | 6.x |
| Servidor estático | Nginx (unprivileged) | 1.27-alpine |
| Contenedores | Docker + Docker Compose | Imágenes `eclipse-temurin:25-jre`, `node:22-alpine`, `nginxinc/nginx-unprivileged:1.27-alpine` |
| Pruebas | JUnit 5, Mockito, MockMvc, H2 | H2 en modo MySQL |
| CI | GitHub Actions | JDK 25 + `./mvnw test` |

### 3.2. Modelo de datos

El modelo consta de **ocho tablas**. Las relaciones muchos-a-muchos entre libros y autores se resuelven con la tabla puente `libros_autores`; el resto de relaciones son uno-a-muchos desde `usuarios` y `libros`.

```mermaid
erDiagram
    usuarios ||--o{ resenas : escribe
    usuarios ||--o{ anotaciones_guias : crea
    usuarios ||--o{ foro_hilos : abre
    usuarios ||--o{ foro_respuestas : publica

    libros ||--o{ resenas : recibe
    libros ||--o{ anotaciones_guias : tiene
    libros ||--o{ foro_hilos : origina
    libros ||--o{ libros_autores : compone
    autores ||--o{ libros_autores : participa
    foro_hilos ||--o{ foro_respuestas : contiene

    usuarios {
        bigint id PK
        string username UK "VARCHAR(50), NOT NULL"
        string email UK "VARCHAR(100), NOT NULL"
        string password_hash "VARCHAR(250), NOT NULL"
        string rol "ENUM ROLE_USER | ROLE_ADMIN"
        string descripcion "TEXT, opcional"
        datetime fecha_registro
    }

    libros {
        bigint id PK
        string open_library_key UK "VARCHAR(100), opcional"
        string isbn "VARCHAR(20), opcional"
        string titulo "VARCHAR(255), NOT NULL"
        string sinopsis "TEXT, opcional"
        int ano_publicacion
        string portada_url "VARCHAR(500), opcional"
        datetime fecha_registro
    }

    autores {
        bigint id PK
        string nombre UK "VARCHAR(255), NOT NULL"
    }

    libros_autores {
        bigint libro_id PK "FK a libros"
        bigint autor_id PK "FK a autores"
    }

    resenas {
        bigint id PK
        bigint libro_id FK
        bigint usuario_id FK
        int puntuacion "CHECK 1..5"
        string comentario "TEXT, opcional"
        datetime fecha_registro
    }

    anotaciones_guias {
        bigint id PK
        bigint libro_id FK
        bigint usuario_id FK
        int capitulo_numero
        int pagina
        string tipo "ENUM CITA | ANALISIS | REFERENCIA"
        string contenido "TEXT, NOT NULL"
        datetime fecha_registro
    }

    foro_hilos {
        bigint id PK
        bigint libro_id FK
        bigint usuario_id FK
        string titulo_hilo "VARCHAR(200), NOT NULL"
        string contenido_inicial "TEXT, NOT NULL"
        datetime fecha_registro
    }

    foro_respuestas {
        bigint id PK
        bigint hilo_id FK
        bigint usuario_id FK
        string contenido "TEXT, NOT NULL"
        datetime fecha_registro
    }
```

**Descripción de las tablas**

| Tabla | Clave primaria | Claves y restricciones | Propósito |
|---|---|---|---|
| `usuarios` | `id` | `username` único (comparación binaria), `email` único, `rol` `ENUM('ROLE_USER','ROLE_ADMIN')` | Cuentas, credenciales y perfil. |
| `libros` | `id` | `open_library_key` único y opcional; `fecha_registro` | Catálogo local de obras. |
| `autores` | `id` | `nombre` único | Autores normalizados. |
| `libros_autores` | `(libro_id, autor_id)` | FKs a `libros` y `autores`, `ON DELETE CASCADE` | Relación muchos-a-muchos. |
| `resenas` | `id` | `UNIQUE(libro_id, usuario_id)`; `CHECK puntuacion BETWEEN 1 AND 5`; FKs en cascada | Una reseña por usuario y libro. |
| `anotaciones_guias` | `id` | FKs a `libros` y `usuarios`; `tipo` `ENUM`; `contenido` obligatorio | Citas, análisis y referencias de lectura. |
| `foro_hilos` | `id` | FKs a `libros` y `usuarios`; título y contenido obligatorios | Hilos de conversación por obra. |
| `foro_respuestas` | `id` | FKs a `foro_hilos` y `usuarios`; contenido obligatorio | Respuestas dentro de un hilo. |

**Decisiones de modelado:**

- Se usan **claves subrogadas** (`BIGINT AUTO_INCREMENT`) y restricciones de unicidad para los identificadores naturales (nick, email, clave de Open Library y nombre de autor).
- Las fechas se gestionan con `DATETIME` y se rellenan con `@PrePersist` en las entidades; el script SQL define `CURRENT_TIMESTAMP` como respaldo.
- Los borrados en cascada evitan huérfanos cuando se elimina un libro, un usuario, un hilo o una respuesta.
- La restricción `UNIQUE(libro_id, usuario_id)` en `resenas` impide duplicar la reseña de un mismo libro por el mismo usuario.
- El nick se compara con `utf8mb4_bin` para que mayúsculas y minúsculas sean distintas; el email se normaliza a minúsculas en el registro.
- El script `database/scriptLibrarium.sql` y las entidades JPA se han alineado en nombres de columnas (`fecha_registro`), valores del `ENUM` de anotaciones (`CITA`, `ANALISIS`, `REFERENCIA`) y longitud de `titulo_hilo` (200). Esto es importante porque el despliegue de producción usa `spring.jpa.hibernate.ddl-auto=validate`.

### 3.3. Diseño de la API

La API sigue el prefijo `/api` y devuelve JSON. La documentación interactiva está en `/swagger-ui/index.html` y el documento OpenAPI en `/v3/api-docs`.

| Método | Endpoint | Descripción | Requiere rol / token |
|---|---|---|---|
| POST | `/api/auth/register` | Registro público; crea `ROLE_USER` y aplica BCrypt. | Público |
| POST | `/api/auth/login` | Autenticación; devuelve `{ token, username, rol }`. | Público |
| GET | `/api/auth/session` | Datos de la sesión actual a partir del JWT. | Autenticado |
| POST | `/api/auth/logout` | Cierre explícito; responde `204` sin estado que revocar. | Público |
| GET | `/api/libros` | Listado del catálogo local. | Público |
| GET | `/api/libros/{id}` | Detalle de un libro. | Público |
| GET | `/api/libros/buscar?q=...` | Búsqueda local por título, autor o ISBN. | Público |
| GET | `/api/libros/buscar-externo?q=...` | Búsqueda en Open Library. | Público |
| POST | `/api/libros/importar` | Importa una obra externa al catálogo local. | Autenticado |
| GET | `/api/resenas` | Reseñas, filtrables por `libroId` o `usuarioId`. | Público |
| POST | `/api/resenas` | Crea una reseña del usuario autenticado. | Autenticado |
| PUT | `/api/resenas/{id}` | Edita una reseña propia (o cualquiera si es admin). | Propietario / admin |
| DELETE | `/api/resenas/{id}` | Borra una reseña propia (o cualquiera si es admin). | Propietario / admin |
| GET | `/api/anotaciones` | Anotaciones, filtrables por libro o usuario. | Autenticado |
| POST | `/api/anotaciones` | Crea una anotación del usuario autenticado. | Autenticado |
| PUT | `/api/anotaciones/{id}` | Edita una anotación propia (o cualquiera si es admin). | Propietario / admin |
| DELETE | `/api/anotaciones/{id}` | Borra una anotación propia (o cualquiera si es admin). | Propietario / admin |
| GET | `/api/foros` | Hilos, filtrables por `libroId`. | Autenticado |
| POST | `/api/foros` | Crea un hilo vinculado a un libro. | Autenticado |
| PUT | `/api/foros/{id}` | Edita un hilo propio (o cualquiera si es admin). | Propietario / admin |
| DELETE | `/api/foros/{id}` | Borra un hilo propio (o cualquiera si es admin). | Propietario / admin |
| GET | `/api/foros/{hiloId}/respuestas` | Respuestas paginadas de un hilo. | Autenticado |
| POST | `/api/foros/{hiloId}/respuestas` | Responde en un hilo. | Autenticado |
| PUT | `/api/foros/respuestas/{id}` | Edita una respuesta propia (o cualquiera si es admin). | Propietario / admin |
| DELETE | `/api/foros/respuestas/{id}` | Borra una respuesta propia (o cualquiera si es admin). | Propietario / admin |
| GET | `/api/usuarios` | Directorio público de lectores; el email solo se incluye para el propio usuario o un admin. | Público |
| GET | `/api/usuarios/buscar?q=...` | Búsqueda de lectores por nick (mínimo 2 caracteres). | Público |
| GET | `/api/usuarios/me` | Perfil completo del usuario autenticado. | Autenticado |
| PUT / PATCH | `/api/usuarios/me` | Actualiza nick y biografía del usuario autenticado. | Autenticado |
| GET | `/api/usuarios/{username}` | Perfil público con reseñas, hilos y anotaciones públicas. | Público |

**Convenciones y errores:**

- Respuestas correctas: `200 OK` en consultas y actualizaciones, `201 Created` en el registro, `204 No Content` en borrados y logout.
- Errores de validación: `400 Bad Request` con un mapa de campo a mensaje.
- Recurso inexistente: `404 Not Found`.
- Conflicto de unicidad: `409 Conflict` (email, nick, reseña duplicada).
- Sin autenticación o token inválido/caducado: `401 Unauthorized` con JSON.
- Autenticado sin permiso: `403 Forbidden` con JSON.
- Error interno: `500 Internal Server Error`, sin filtrar trazas al cliente.
- El manejador global (`ManejoErrores`) centraliza el formato y evita que las excepciones de seguridad se conviertan en 500.

**Seguridad del contrato:**

- El DTO de registro no acepta `rol`; el rol se asigna en el servidor.
- El autor de una reseña, anotación, hilo o respuesta se obtiene del `Authentication` (el `sub` del JWT), nunca de un campo del cuerpo.
- Los listados públicos de usuarios no exponen el email salvo para el propio usuario o un administrador.
- La importación desde Open Library requiere token, pero no permisos de administrador; el catálogo local es compartido.

### 3.4. Diseño de la interfaz de usuario

La SPA se organiza en vistas renderizadas sobre un contenedor único (`#app`) y una navegación por hash (`#inicio`, `#catalogo`, `#descubrir`, `#favoritos`, `#comunidad`, `#anotaciones`, `#mi-perfil`, `#detalle`, `#admin`). El estado de sesión se guarda en memoria y el token en `localStorage`; las vistas se vuelven a dibujar cuando cambia la ruta.

**Vistas principales:**

- **Inicio:** hero con búsqueda, estantería de recomendaciones y llamada a la comunidad.
- **Catálogo:** búsqueda local, búsqueda externa en Open Library, resultados e importación.
- **Descubrir:** directorio de lectores y recomendaciones aleatorias del catálogo.
- **Mi biblioteca:** lecturas favoritas guardadas en el navegador.
- **Detalle:** portada, sinopsis, autor, año, reseñas y formulario de reseña.
- **Comunidad:** listado de hilos, creación de hilo y respuestas paginadas.
- **Notas:** anotaciones propias con tipo, capítulo, página y edición.
- **Mi perfil:** datos, biografía, edición y actividad.
- **Perfil público:** actividad pública de otro lector.
- **Administración:** métricas, moderación de contenidos, directorio, catálogo y estado del sistema.

**Sistema de diseño:**

| Elemento | Decisión |
|---|---|
| Tema | Oscuro, cálido, inspirado en papel y tinta. |
| Colores principales | Fondo `#211914`, texto `#f2e8dd`, acento rojo `#bd6b4d`, marrón `#8d6048`, línea `#48372f`. |
| Tipografías | «Playfair Display» para títulos y «DM Sans» para texto e interfaz. |
| Componentes | Tarjetas de libro, botones primario/contorno, formularios en panel, pestañas de administración, tarjetas de reseña/anotación, modal de autenticación y avisos tipo toast. |
| Responsive | Rejilla de 4 columnas en escritorio, 2 en tableta y 1 en móvil; menú colapsable por debajo de 980 px. |
| Accesibilidad | HTML semántico, `aria-label` en botones compactos, `aria-expanded` en el menú, foco visible en controles y textos alternativos en portadas. |

Las capturas de pantalla se incorporarán a la versión PDF de la memoria desde la aplicación desplegada. El repositorio incluye el logotipo en `docs/img/logo.png` y el diseño se puede revisar en la propia SPA (`frontend/`).

### 3.5. Planificación de tareas y recursos

La planificación se reconstruye a partir de los hitos y commits del repositorio. El trabajo se organizó en bloques incrementales: primero el modelo y la API, después la seguridad, el cliente web, las pruebas y el despliegue, y finalmente la documentación.

```mermaid
gantt
    title Planificación de LIBRARIUM
    dateFormat YYYY-MM-DD
    section Análisis y diseño
    Anteproyecto y requisitos      :a1, 2026-11-09, 3d
    Modelo de datos y API          :a2, after a1, 4d
    section Desarrollo
    Backend y seguridad            :a3, after a2, 5d
    Cliente SPA                    :a4, 2026-11-18, 6d
    Integración Open Library       :a5, 2026-11-20, 3d
    section Calidad y entrega
    Pruebas y correcciones         :a6, 2026-11-23, 4d
    Despliegue y documentación     :a7, 2026-11-26, 5d
```

**Recursos:**

- **Hardware:** equipo de desarrollo con 16 GB de RAM, conexión a Internet y navegador actualizado.
- **Software:** IntelliJ IDEA, JDK 25, Maven Wrapper, Node.js 24, npm, Docker/Podman, MySQL 8.4, Git y GitHub.
- **Herramientas de apoyo:** Swagger UI, Postman/curl para pruebas manuales, GitHub Actions para CI y DeepSeek Harness como asistente de codificación (ver apartado 8).
- **Seguimiento:** commits temáticos, hitos del repositorio y este documento como cierre del hito. No se publica un tablero externo; la trazabilidad se apoya en el historial de Git.

### 3.6. Arquitectura de clientes

**Cliente web actual (SPA):**

- Está implementado en `frontend/` con HTML5, CSS3 y JavaScript Vanilla; Vite se usa para desarrollo y empaquetado, y Nginx sirve el resultado estático con fallback a `index.html`.
- La navegación es por hash (`#inicio`, `#catalogo`, `#comunidad`, etc.) y las vistas se renderizan sobre un contenedor único. El estado de sesión vive en memoria y el JWT en `localStorage`.
- Consume la API REST por HTTPS con `Authorization: Bearer`; la URL base se configura en `frontend/js/config.js` mediante `VITE_API_URL`, con valores distintos para desarrollo y producción.
- Es responsive (escritorio, tableta y móvil), usa un sistema visual propio y no depende de un framework de interfaz ni de un gestor de estado externo.
- Se despliega como imagen Docker independiente de la API, lo que permite actualizar el cliente sin reconstruir el backend.

**Preparación para futuros clientes:**

La decisión de separar la API del cliente permite incorporar nuevos consumidores sin duplicar la lógica de negocio:

- **Contrato estable:** OpenAPI/Swagger documenta endpoints, DTO, códigos de error y esquema de seguridad. Cualquier cliente puede generar su capa de acceso a partir del contrato.
- **Autenticación homogénea:** todos los clientes usan el mismo login y el mismo JWT Bearer. En móvil se recomienda guardar el token en el almacén seguro del sistema (Keychain en iOS, Keystore en Android); en un cliente de administración, en memoria o en almacenamiento de sesión.
- **CORS y despliegue:** la SPA está limitada por CORS a los orígenes configurados. Una app móvil nativa no está sujeta a CORS, pero debe proteger el token y usar HTTPS; si se añade otro cliente web, se incorpora su origen a `CORS_ALLOWED_ORIGINS`.
- **Paginación y filtros:** el foro ya pagina respuestas; para móvil conviene paginar catálogo, reseñas y perfiles. El contrato actual permite añadir parámetros sin romper a los clientes existentes.
- **Versionado:** los endpoints viven bajo `/api`; si en el futuro hay cambios incompatibles, se puede introducir `/api/v1` y mantener una transición controlada.

**Clientes previstos en la hoja de ruta:**

| Cliente | Tecnología propuesta | Funciones principales | Consideraciones |
|---|---|---|---|
| Móvil nativo | Kotlin + Jetpack Compose (Android) | Catálogo, favoritos, reseñas, notas, foro y perfil | Token en Keystore; caché local; notificaciones. |
| Móvil híbrido | Flutter o React Native | Las mismas funciones con una base de código | Reutiliza el contrato OpenAPI; menor coste de mantenimiento. |
| Administración | SPA o escritorio (por ejemplo, React/Electron) | Moderación, métricas, usuarios y catálogo | Requiere `ROLE_ADMIN`; no se incluye en la SPA pública. |
| PWA | La SPA actual con service worker | Instalación, caché de catálogo y lectura sin conexión | El JWT y los datos offline exigen una política de expiración clara. |

La arquitectura de clientes se apoya en tres principios: **una sola fuente de verdad** (la API y su base de datos), **contratos explícitos** (OpenAPI) y **seguridad por token** (JWT Bearer). Esto permite que el cliente web actual conviva con un futuro cliente móvil o una consola de administración sin reescribir el backend.

---

## 4. Implementación y pruebas

### 4.1. Desarrollo de las funcionalidades

**Autenticación y sesión.** El registro valida nick, email y contraseña; normaliza el email a minúsculas, comprueba duplicados y guarda el hash BCrypt. El login usa `AuthenticationManager` con `DaoAuthenticationProvider` y `UsuarioDetallesService`; si las credenciales son correctas, `ServicioJwt` genera el token con `sub` (nick), `roles`, emisor y caducidad. La respuesta incluye `token`, `username` y `rol`. El cliente guarda el token en `localStorage` y lo envía en `Authorization: Bearer`. Al recargar, `/api/auth/session` restaura la sesión; si el token ha caducado, el cliente lo borra y abre el login. El cierre de sesión es local porque la API no conserva estado que revocar. La inicialización de roles (`DatosIniciales`) es idempotente: lee las variables `APP_INIT_*`, omite cuentas incompletas, no sobrescribe cuentas existentes y cifra la contraseña con BCrypt.

**Catálogo y Open Library.** `LibroService` implementa listado, detalle y búsqueda local por título, autor o ISBN. `OpenLibraryService` consulta la API pública, normaliza los resultados y permite importar una obra al catálogo local con `open_library_key`, título, ISBN, autores y año. El frontend sustituye las portadas rotas por el logotipo local para que los resultados sigan siendo utilizables.

**Reseñas.** `ResenaService` comprueba que el libro y el usuario existen, impide duplicados por `(libro_id, usuario_id)`, guarda la puntuación (1-5) y el comentario, y permite editar o borrar al propietario o a un administrador. Las reseñas son públicas para que la ficha del libro sea visible sin iniciar sesión.

**Anotaciones.** `AnotacionService` crea citas, análisis y referencias con capítulo y página opcionales. La edición y el borrado están limitados al propietario o al administrador. El perfil público muestra las anotaciones públicas del lector.

**Foro.** `ForoService` gestiona hilos vinculados a un libro y respuestas paginadas. Las respuestas usan `Pageable` para no cargar hilos largos completos. Propietario y administrador pueden editar o borrar.

**Perfiles y administración.** `UsuarioService` construye el perfil con reseñas, hilos y anotaciones; el email solo se incluye para el propio usuario o un administrador. El panel de administración consume los endpoints de usuarios, libros, reseñas, anotaciones y foros para mostrar métricas y moderar contenidos.

**Cliente SPA.** `frontend/js/app.js` contiene las vistas y la lógica de interacción. Se usan funciones de renderizado, delegación de eventos, `escapeHtml` para evitar inyección de HTML en los datos de la API y un enrutado por hash. Vite se usa solo para desarrollo y empaquetado; el resultado son tres recursos estáticos (`index.html`, CSS y JS) que Nginx sirve con fallback a `index.html`.

### 4.2. Seguridad

**Contraseñas.** Se usa `BCryptPasswordEncoder`. El hash se guarda en `password_hash` y nunca se expone en DTO ni en la API.

**JWT.**

- Firma **HS256 explícita** con una clave Base64 de al menos 32 bytes. La firma explícita evita que una clave de 384 o 512 bits haga que JJWT elija HS384/HS512 mientras Nimbus valida HS256.
- Emisor `librarium-api`, validado con `JwtValidators.createDefaultWithIssuer`.
- Caducidad configurable con `jwt.expiration` (24 horas por defecto).
- El `sub` es el nick y el claim `roles` contiene `ROLE_USER` o `ROLE_ADMIN`.
- La clave se lee de `JWT_SECRET`; no se versiona y debe permanecer estable entre reinicios.

**Autorización.**

- Las rutas públicas y autenticadas se declaran en `ConfiguracionSeguridad`.
- La autorización por rol se complementa con comprobaciones de propiedad en los servicios: un usuario no puede editar ni borrar reseñas, anotaciones, hilos o respuestas ajenas.
- El registro siempre asigna `ROLE_USER`; el rol no se acepta desde el cliente.
- El email solo se devuelve al propietario o a un administrador.

**CSRF y decisión de almacenamiento.**

La primera versión usaba JWT en cookie `HttpOnly` con `CookieCsrfTokenRepository` y `.spa()`. Durante la revisión se detectó un fallo: el endpoint `/api/auth/csrf` devolvía el token **enmascarado** (XOR) en el JSON, mientras la cookie `XSRF-TOKEN` guardaba el token real. El frontend enviaba el token del JSON en `X-XSRF-TOKEN`; con `.spa()`, Spring valida las cabeceras con el handler plano, comparaba contra el UUID de la cookie y respondía **403** siempre. El reintento obtenía el mismo token enmascarado y entraba en un bucle de «clave de seguridad caducada».

La solución adoptada, alineada con el proyecto de referencia, es **stateless con Bearer y CSRF desactivado**:

- No hay cookies de sesión ni credenciales ambientales; el navegador no adjunta el token automáticamente.
- El token viaja en una cabecera explícita, por lo que un sitio externo no puede reutilizarlo sin conocerlo.
- El cliente lo guarda en `localStorage`, lo que simplifica el flujo y elimina el intercambio CSRF.

El compromiso es que un XSS podría leer el token. Las mitigaciones actuales son:

- CSP estricta en `frontend/nginx.conf` (`default-src 'self'`, `script-src 'self'`, `object-src 'none'`, `frame-ancestors 'none'`).
- Ausencia de scripts de terceros y de `eval`.
- Caducidad de 24 horas y cierre de sesión local.
- Escape de HTML en las vistas.

Como mejora futura se propone volver a cookie `HttpOnly` + CSRF bien sincronizado o usar access tokens de corta duración con refresh rotatorio. La decisión se documenta de forma explícita para que no se interprete como un olvido.

**Otros controles.**

- CORS restringido por `CORS_ALLOWED_ORIGINS`; se permite `Authorization` y no se permiten credenciales.
- Validación de entrada con Jakarta Bean Validation y mensajes en español.
- Errores de seguridad en JSON, sin trazas internas.
- Secretos en `.env` (ignorado por Git) y permisos restringidos en el servidor.
- HTTPS en producción y cabeceras `X-Content-Type-Options`, `Referrer-Policy`, `Permissions-Policy` y CSP en Nginx.
- `fail2ban` sobre `/api/auth/` en el host de la API (infraestructura del servidor).

**Gestión Zero-Leaks de secretos y usuarios iniciales.**

La configuración sigue el principio de **no hardcodear secretos ni credenciales**:

- `application.properties` usa `${JWT_SECRET}`, `${JWT_EXPIRATION}`, `${DB_URL}`, `${DB_USERNAME}` y `${DB_PASSWORD}`; solo la URL local de MySQL tiene un valor por defecto no sensible. Los nombres antiguos `LIBRARIUM_*` y `SPRING_DATASOURCE_*` se aceptan como compatibilidad temporal.
- `.env.example` contiene únicamente marcadores ficticios (`CAMBIAR_POR_...`) y la lista completa de variables. `.env` está ignorado por Git; `.gitignore` bloquea además certificados (`*.pem`, `*.key`, `*.p12`, `*.jks`), logs, `tmp/` y `.cache/`.
- `JPA_SHOW_SQL` es `false` por defecto para no filtrar SQL en los logs de producción; se puede activar en desarrollo.
- `DatosIniciales` crea el administrador y el usuario de demostración solo si están definidas `APP_INIT_ADMIN_*` y `APP_INIT_USER_*`. Si falta un valor, omite esa cuenta y avisa; si el nick o el email ya existen, no sobrescribe rol, contraseña ni perfil. La contraseña se cifra con BCrypt, debe tener al menos 7 caracteres y nunca se imprime.
- No se versionan correos reales, contraseñas, tokens ni claves. La rotación de `JWT_SECRET` invalida las sesiones y debe hacerse de forma coordinada.

### 4.3. Pruebas unitarias y de integración

La suite se ejecuta con `./mvnw test` sobre H2 en modo MySQL. Resultado de la última ejecución (30/11/2026): **31 pruebas, 0 fallos, 0 errores, 0 omitidas**.

| Código | Qué se prueba | Resultado esperado | Resultado obtenido |
|---|---|---|---|
| P01 | Registro, login y acceso a `/api/usuarios/me` con Bearer (`AutenticacionIntegracionTest`) | 201, 200 con token y 200 con el perfil | Correcto |
| P02 | Acceso a `/api/usuarios/me` sin token | 401 | Correcto |
| P03 | `GET /api/resenas` sin token | 200 (contenido público) | Correcto |
| P04 | Login con nick y contraseña y devolución del rol (`AutenticacionControllerTest`) | Token y `ROLE_USER` | Correcto |
| P05 | Búsqueda de usuario por nick (`UsuarioDetallesService`) | Usuario encontrado | Correcto |
| P06 | Listado y búsqueda de usuarios (`UsuarioControllerTest`) | Lista y email solo para admin/propietario | Correcto |
| P07 | Perfil público y perfil propio (`UsuarioControllerTest`) | DTO con datos y actividad | Correcto |
| P08 | Actualización del perfil (`UsuarioControllerTest`) | Nick y biografía actualizados | Correcto |
| P09 | Servicio de libros (`LibroServiceTest`) | Listado y búsqueda coherentes | Correcto |
| P10 | Servicio de reseñas (`ResenaServiceTest`) | Reglas de creación/duplicado | Correcto |
| P11 | Servicio de usuarios (`UsuarioServiceTest`) | Búsqueda, perfil y actualización | Correcto |
| P12 | Carga del contexto Spring (`LibrrariumApplicationTests`) | Contexto sin errores | Correcto |
| P13 | Preflight CORS con `Origin` y `Authorization` | 200 y cabeceras CORS | Correcto |
| P14 | `ManejoErrores` devuelve 401 con `timestamp/status/error/message/path` | JSON estándar | Correcto |
| P15 | `ManejoErrores` devuelve 403 con el mismo formato | JSON estándar | Correcto |
| P16 | `ManejoErrores` devuelve 404 con el mismo formato | JSON estándar | Correcto |
| P17 | `ManejoErrores` devuelve 400 con el mismo formato | JSON estándar | Correcto |
| P18 | `DatosIniciales` crea admin y usuario con roles correctos | Dos cuentas BCrypt | Correcto |
| P19 | `DatosIniciales` no sobrescribe una cuenta existente | Sin `save` | Correcto |
| P20 | `DatosIniciales` omite si faltan variables | Sin interacciones | Correcto |
| P21 | `DatosIniciales` omite una contraseña de menos de 7 caracteres | Sin interacciones | Correcto |

**Pruebas manuales y de interfaz:**

- `./mvnw test-compile` compila el backend sin errores.
- `npm run build` genera `frontend/dist` con Vite sin errores (5 módulos, JS de ~52 kB antes de gzip).
- La lógica de sesión y de peticiones se ha validado con la prueba de integración (registro, login, Bearer, 401 y reseñas públicas) y con la compilación del cliente. En este entorno no se ha podido ejecutar una prueba E2E en navegador; queda como mejora.
- No se ha incorporado una batería E2E con Selenium/Playwright. Las pruebas de formularios y vistas quedan pendientes de una ejecución manual guiada en la entrega final.

**Limitaciones de las pruebas:**

- H2 en modo MySQL no reproduce todas las diferencias de MySQL (por ejemplo, `ENUM` o `CHECK`).
- No hay pruebas de carga ni de concurrencia.
- La integración con Open Library no se simula en la suite; queda pendiente una prueba manual contra la API real en la entrega final.

### 4.4. Corrección de errores y optimización

- **«Clave de seguridad caducada»:** se reprodujo con un test de integración y se identificó la causa (token enmascarado en JSON frente a token real en cookie). Se sustituyó el flujo por Bearer + CSRF desactivado y se eliminaron el endpoint `/api/auth/csrf`, el DTO `CsrfRespuesta` y la lógica de reintento del cliente.
- **Firma JWT dependiente de la longitud de la clave:** se fijó HS256 explícitamente para que el token siempre sea validable por Nimbus.
- **Validación del emisor:** se añadió `JwtValidators.createDefaultWithIssuer` para rechazar tokens de otro emisor.
- **Esquema desalineado:** el script SQL usaba `fecha_creacion` en tres tablas, un `ENUM` distinto y `titulo_hilo` de 255 caracteres; las entidades esperaban `fecha_registro`, `CITA/ANALISIS/REFERENCIA` y 200. Se alinearon el script y el diagrama para que `ddl-auto=validate` funcione en una instalación nueva.
- **Reseñas públicas:** se permitió `GET /api/resenas` sin token para que la ficha del libro muestre reseñas a visitantes, coherente con la interfaz.
- **Build desactualizado:** se reconstruyó `frontend/dist` para que la marca LIBRARIUM y el flujo Bearer lleguen a cualquier publicación estática.
- **Portadas de Open Library:** se añadió un fallback al logotipo local cuando la imagen externa falla.
- **Rendimiento:** el catálogo y los listados se mantienen ligeros; las respuestas del foro se paginan; el frontend se sirve estático y cacheable; el backend usa consultas derivadas de Spring Data y `findTop50` para el directorio.

---

## 5. Documentación

### 5.1. Documentación técnica

- **Estructura del código:** `config`, `controller`, `dto`, `entity`, `exception`, `repository` y `service` en el backend; `frontend/` con `index.html`, `js/config.js`, `js/api.js`, `js/app.js`, `css/styles.css` y `nginx.conf`.
- **Dependencias:** Spring Boot 4.1.2, Spring Data JPA, Spring Security, OAuth2 Resource Server, JJWT 0.11.5, springdoc 2.8.9, MySQL Connector/J, Lombok, Actuator, H2 (pruebas), Vite 6 y Nginx 1.27.
- **Configuración:** `application.properties` documenta la URL de MySQL, la clave JWT, la caducidad, el puerto y los orígenes CORS. `.env.example` sirve de plantilla para Docker.
- **API:** Swagger UI (`/swagger-ui/index.html`) y OpenAPI (`/v3/api-docs`). El README enumera los endpoints y las reglas de autorización.
- **Convenciones:** código y mensajes en español; inyección por constructor; DTO como `record`; entidades con Lombok; controladores delgados y lógica en servicios; excepciones de negocio y manejador global.
- **Decisiones relevantes:** JWT stateless, HS256 explícito, caducidad configurable, CSRF desactivado y token en `localStorage`; se documentan ventajas y riesgos en el README y en el apartado 4.2.

### 5.2. Manual de usuario

1. **Registro:** pulsa «Entrar» y luego «Registrarme». Introduce un nick único (3-50 caracteres), un email válido y una contraseña de al menos 7 caracteres. Al crear la cuenta, vuelve a iniciar sesión.
2. **Inicio de sesión:** introduce nick y contraseña. La sesión se restaura al recargar mientras el token sea válido. El botón superior muestra el nick y permite cerrar sesión.
3. **Catálogo:** en «Libros» puedes buscar por título, autor o ISBN. Si la obra no está, usa «Buscar fuera» para consultar Open Library y «Añadir a la biblioteca» para importarla (requiere sesión).
4. **Ficha del libro:** consulta portada, sinopsis, autor, año y reseñas. Si has iniciado sesión, puedes publicar una reseña con puntuación y comentario; el propietario o un administrador pueden borrarla.
5. **Mi biblioteca:** el corazón de cada tarjeta guarda o quita el libro de tus lecturas. Los favoritos se guardan en el navegador.
6. **Notas:** crea una cita, análisis o referencia, selecciona el libro e indica capítulo y página si procede. Puedes editar o eliminar tus anotaciones.
7. **Comunidad:** crea un hilo vinculado a un libro, responde a otros lectores y consulta las respuestas. El propietario o un administrador pueden moderar.
8. **Mi perfil:** edita tu nick y biografía. El perfil público muestra tu actividad.
9. **Administración:** si tu cuenta tiene `ROLE_ADMIN`, aparece «Admin» en la navegación. Desde ahí puedes ver métricas, moderar reseñas/anotaciones/hilos/respuestas, consultar el directorio y revisar el catálogo.
10. **Sesión caducada:** si la API responde 401, el cliente borra el token, abre el login y avisa. Vuelve a iniciar sesión; no se queda en un bucle de errores.

### 5.3. Manual de instalación y configuración

**Requisitos previos:** JDK 25, Maven Wrapper (incluido), MySQL 8.4 (o Docker), Node.js 20+ y npm, y una clave JWT en Base64 de al menos 32 bytes.

**Base de datos local:**

```bash
mysql -u root -p < database/scriptLibrarium.sql
```

El script crea `librarium_db` y las ocho tablas. En desarrollo, Hibernate puede actualizar el esquema (`ddl-auto=update`); en producción se usa `validate` y el esquema debe existir.

**Variables de entorno:**

```bash
export JWT_SECRET="$(openssl rand -base64 48)"
export JWT_EXPIRATION=86400000
export DB_URL="jdbc:mysql://localhost:3308/librarium_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true"
export DB_USERNAME="librarium"
export DB_PASSWORD="tu_contrasena"
export CORS_ALLOWED_ORIGINS="http://localhost:5173,http://127.0.0.1:5173"
export JPA_SHOW_SQL=false
export JPA_DDL_AUTO=update
export APP_INIT_ADMIN_USERNAME="admin"
export APP_INIT_ADMIN_EMAIL="admin@example.invalid"
export APP_INIT_ADMIN_PASSWORD="CAMBIAR_POR_CONTRASENA_LARGA_Y_UNICA"
export APP_INIT_USER_USERNAME="lector"
export APP_INIT_USER_EMAIL="lector@example.invalid"
export APP_INIT_USER_PASSWORD="CAMBIAR_POR_CONTRASENA_LARGA_Y_UNICA"
```

Las variables `APP_INIT_*` son opcionales: si no se definen, `DatosIniciales` no crea usuarios. No copies estos valores a Git ni los reutilices en producción.

**Backend:**

```bash
./mvnw test
./mvnw spring-boot:run
```

La API queda en `http://localhost:8080`; Swagger en `http://localhost:8080/swagger-ui/index.html`; salud en `/actuator/health`.

Las comprobaciones HTTP están en `docs/comprobaciones.sh`. Requiere `curl`, `jq`, el backend arrancado y los usuarios iniciales configurados:

```bash
API_URL=http://localhost:8080 \
ADMIN_USERNAME="$APP_INIT_ADMIN_USERNAME" ADMIN_PASSWORD="$APP_INIT_ADMIN_PASSWORD" \
USER_USERNAME="$APP_INIT_USER_USERNAME" USER_PASSWORD="$APP_INIT_USER_PASSWORD" \
./docs/comprobaciones.sh
```

Si faltan `USER_*`, el script omite el caso 403; si el catálogo está vacío, también lo omite.

**Frontend:**

```bash
cd frontend
npm ci
npm run dev
```

Abre la URL que muestre Vite (normalmente `http://localhost:5173`). Para producción:

```bash
VITE_API_URL=https://librarium-api.emserv.ovh npm run build
```

**Docker Compose:**

```bash
cp .env.example .env
# edita .env con secretos reales
docker compose --env-file .env -f docker-compose.prod.yml up -d --build
```

El frontend se publica en `127.0.0.1:8082`, la API en `127.0.0.1:8081` y MySQL queda en la red interna. El proxy del servidor debe enrutar los dominios y permitir `GET`, `POST`, `PUT`, `PATCH`, `DELETE` y `OPTIONS`.

**Comprobaciones rápidas:**

```bash
curl -s http://localhost:8080/actuator/health
curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"lector","password":"contrasena"}'
curl -s http://localhost:8080/api/usuarios/me \
  -H "Authorization: Bearer <token>"
```

**Problemas frecuentes:**

- `401` en una ruta protegida: falta el token, ha caducado o la clave JWT cambió entre reinicios.
- `403` en una operación: el token es válido, pero la cuenta no es propietaria ni administradora.
- `405` en login/registro: el proxy no está entregando `POST` al backend o se está usando un frontend antiguo con URL relativa.
- `CORS error`: el origen del frontend no está en `CORS_ALLOWED_ORIGINS` o falta `Authorization` en las cabeceras permitidas.
- Error de validación de Hibernate en producción: el esquema no coincide con las entidades; revisa el script y aplica la migración correspondiente.

---

## 6. Mantenimiento y evolución

### 6.1. Posibles mejoras

- **Sesión:** refresh tokens con rotación, revocación o lista de denylist para reducir el impacto de un token robado; alternativa de cookie `HttpOnly` + CSRF bien sincronizado.
- **Cuentas:** verificación de email, recuperación de contraseña, cambio de contraseña y eliminación/exportación de cuenta conforme al RGPD.
- **Privacidad:** control por anotación (privada, solo seguidores, pública) y opción de ocultar la actividad del perfil.
- **Catálogo:** caché de Open Library, paginación del catálogo, deduplicación por ISBN y edición de metadatos.
- **Comunidad:** notificaciones, menciones, reacciones, búsqueda de hilos y normas de moderación.
- **Calidad:** pruebas E2E con Playwright, pruebas de contrato de la API, pruebas de carga y auditoría de accesibilidad WCAG.
- **Operación:** migraciones con Flyway, métricas y trazas, alertas, copias de seguridad verificadas y rotación de secretos.
- **Rendimiento:** índices adicionales según consultas reales, paginación en reseñas y perfiles, y compresión/caché de recursos estáticos.

### 6.2. Actualizaciones futuras

- **Cliente móvil:** una app Android (Kotlin) o híbrida (Flutter/React Native) que consuma la misma API REST documentada; el desacoplamiento actual lo permite sin cambiar el backend.
- **Cliente de administración:** una consola específica para moderación y métricas, separada de la SPA pública.
- **PWA:** instalación en móvil, caché del catálogo y lectura sin conexión de las últimas fichas consultadas.
- **Recomendaciones:** sugerencias por autores, géneros o lecturas previas, siempre explicables y sin publicidad.
- **Clubes de lectura:** grupos privados, calendario de lecturas y debates programados.
- **Integraciones:** importación/exportación de estanterías, soporte OAuth y notificaciones por correo.
- **Escalabilidad:** separar la API en servicios si el crecimiento lo justifica, añadir réplicas de lectura y CDN para portadas.

---

## 7. Conclusiones

### 7.1. Evaluación del proyecto

LIBRARIUM cubre el ciclo completo de una aplicación web real: modelo de datos, API REST, seguridad, cliente SPA, integración externa, pruebas, contenedores y documentación. El resultado es una base funcional y comprensible, con una separación clara de responsabilidades y una API que puede ser consumida por otros clientes.

Los puntos fuertes son la arquitectura desacoplada, la documentación OpenAPI, la autorización por rol y propiedad, la validación centralizada de errores y la experiencia de usuario coherente. La suite de 31 pruebas y el build del frontend permiten detectar regresiones básicas.

Las limitaciones principales son la ausencia de verificación de email y recuperación de contraseña, la falta de revocación de tokens, el almacenamiento del JWT en `localStorage`, la ausencia de migraciones versionadas y la falta de pruebas E2E y de una auditoría formal de accesibilidad. Todas ellas están identificadas y priorizadas en el apartado 6.

### 7.2. Cumplimiento de objetivos y requisitos

| Objetivo / requisito | ¿Cumplido? | Observaciones |
|---|---|---|
| Modelo relacional de ocho tablas con PK, FK y restricciones | Sí | `database/scriptLibrarium.sql`, `database/librarium.mmd` y entidades JPA alineados. |
| API REST con Spring Boot y capas separadas | Sí | Controladores, servicios, repositorios, DTO y excepciones. |
| Validación y errores HTTP coherentes | Sí | `ManejoErrores` y DTO con Jakarta Validation. |
| Seguridad con JWT, BCrypt y roles | Sí | HS256, emisor validado, `ROLE_USER`/`ROLE_ADMIN`, propiedad de recursos. |
| Documentación OpenAPI/Swagger | Sí | `/swagger-ui/index.html` y `/v3/api-docs`. |
| SPA responsive sin framework | Sí | HTML/CSS/JS, Vite, Nginx; breakpoints 980/620. |
| Integración con Open Library | Sí | Búsqueda e importación; fallback de portadas. |
| Docker y despliegue separado | Sí | `Dockerfile`, `frontend/Dockerfile`, `docker-compose.prod.yml`. |
| Pruebas automatizadas | Parcial | 31 pruebas backend; faltan E2E y pruebas de carga. |
| Verificación de email / recuperación de contraseña | No | Pendiente en la hoja de ruta. |
| Revocación de JWT / refresh tokens | No | Pendiente; se documenta el riesgo. |
| Eliminación/exportación de cuenta (RGPD) | Parcial | El usuario puede borrar contenido; la cuenta completa requiere solicitud. |
| Migraciones versionadas | No | Se usa `ddl-auto=update`/`validate`; Flyway está propuesto. |
| Auditoría de accesibilidad | Parcial | Buenas prácticas aplicadas; falta auditoría WCAG formal. |

### 7.3. Lecciones aprendidas y recomendaciones

- **La seguridad hay que probarla como la usa el navegador.** El fallo de CSRF no se veía en una revisión superficial: el endpoint devolvía un token válido en apariencia, pero el formato era incompatible con la validación de la cabecera. Un test de integración con cookies y cabeceras reales lo detectó.
- **La configuración importa tanto como el código.** La caducidad, la clave, el emisor y el algoritmo deben estar alineados entre emisión y validación; fijar HS256 evita sorpresas según la longitud de la clave.
- **El contrato debe ser explícito.** Documentar que el JWT viaja en `Authorization`, que CSRF está desactivado y por qué, evita que futuras personas mantengan dos flujos incompatibles.
- **El script de base de datos y las entidades deben evolucionar juntos.** Un `ddl-auto=validate` estricto en producción detecta discrepancias que en desarrollo quedan ocultas.
- **Las pruebas pequeñas dan mucha confianza.** Un registro, un login y una llamada autenticada cubren el camino crítico y habrían evitado el bucle de «clave caducada».
- **La documentación es parte del producto.** README, Swagger, `.env.example`, `admin.md` y esta memoria reducen el coste de instalación y de mantenimiento.

---

## 8. Declaración de uso de IA generativa

| Herramienta | Uso | Parte del proyecto | Revisión / adaptación realizada |
|---|---|---|---|
| DeepSeek Harness (agente integrado en IntelliJ IDEA mediante `dsh-idea`) | Análisis del repositorio, diagnóstico del flujo CSRF, propuesta y aplicación de cambios, generación de pruebas y redacción de documentación técnica. | Seguridad y autenticación, branding LIBRARIUM, `docs/memoria.md`, README y pruebas. | El autor revisó cada cambio, ejecutó `./mvnw test` (31 pruebas) y `npm run build`, y contrastó el comportamiento con las pruebas de integración de la API. Las decisiones de producto y la redacción final fueron validadas por el autor. |

No se han usado generadores de imágenes para el logotipo: se reutiliza el recurso SVG incluido en el repositorio. Las herramientas de IA se emplearon como asistencia; la responsabilidad sobre el código, los datos y la documentación es del autor.

---

## 9. Bibliografía y referencias

- Spring Boot. *Spring Boot Reference Documentation*. <https://docs.spring.io/spring-boot/> (consulta: 30/11/2026).
- Spring Security. *Spring Security Reference*. <https://docs.spring.io/spring-security/reference/> (consulta: 30/11/2026).
- Spring Data JPA. *Spring Data JPA Reference Documentation*. <https://docs.spring.io/spring-data/jpa/reference/> (consulta: 30/11/2026).
- Oracle. *MySQL 8.4 Reference Manual*. <https://dev.mysql.com/doc/refman/8.4/en/> (consulta: 30/11/2026).
- Open Library. *Open Library API Documentation*. <https://openlibrary.org/developers/api> (consulta: 30/11/2026).
- Vite. *Vite Guide*. <https://vite.dev/guide/> (consulta: 30/11/2026).
- Nginx. *nginx Documentation*. <https://nginx.org/en/docs/> (consulta: 30/11/2026).
- MDN Web Docs. *CORS*. <https://developer.mozilla.org/es/docs/Web/HTTP/CORS> (consulta: 30/11/2026).
- MDN Web Docs. *Fetch API*. <https://developer.mozilla.org/es/docs/Web/API/Fetch_API> (consulta: 30/11/2026).
- OWASP. *OWASP Top Ten*. <https://owasp.org/www-project-top-ten/> (consulta: 30/11/2026).
- OWASP. *JSON Web Token for Java Cheat Sheet*. <https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_for_Java_Cheat_Sheet.html> (consulta: 30/11/2026).
- IETF. *RFC 7519: JSON Web Token (JWT)*. <https://www.rfc-editor.org/rfc/rfc7519> (consulta: 30/11/2026).
- Agencia Española de Protección de Datos. *RGPD y protección de datos*. <https://www.aepd.es/> (consulta: 30/11/2026).
- JUnit 5. *JUnit 5 User Guide*. <https://junit.org/junit5/docs/current/user-guide/> (consulta: 30/11/2026).
- Mockito. *Mockito Documentation*. <https://site.mockito.org/> (consulta: 30/11/2026).
- Docker. *Docker Compose Documentation*. <https://docs.docker.com/compose/> (consulta: 30/11/2026).
- OpenAPI Initiative. *OpenAPI Specification*. <https://spec.openapis.org/oas/latest.html> (consulta: 30/11/2026).
