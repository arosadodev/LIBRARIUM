# LIBRARIUM — frontend

SPA estática con HTML5, CSS3 y JavaScript Vanilla. No necesita React ni otro framework. Vite se usa solo para desarrollo y para empaquetar los módulos en `dist/`.

```text
frontend/
├── index.html
├── js/
│   ├── config.js   URL base de la API
│   ├── api.js      cliente HTTP, token y errores
│   └── app.js      vistas, eventos y arranque
├── css/styles.css
├── nginx.conf
└── Dockerfile
```

## Desarrollo

```bash
npm install
npm run dev
```

`js/config.js` usa `http://localhost:8080` en desarrollo. En producción el frontend y la API tienen orígenes separados; el build recibe la URL pública con `VITE_API_URL` (por ejemplo `https://librarium-api.emserv.ovh`). Si no se define en el build, se usa ese dominio como valor de producción predeterminado.

```js
export const API_URL = import.meta.env?.VITE_API_URL
```

Para publicar como sitio estático:

```bash
VITE_API_URL=https://librarium-api.emserv.ovh npm run build
```

Sube la carpeta `dist/` a `https://librarium.emserv.ovh` o reconstruye la imagen Docker. En el despliegue Docker recomendado, configura `VITE_API_URL` en `.env` y usa Compose desde la raíz del proyecto. Si cambias el dominio de la API, actualiza también `connect-src` en `frontend/nginx.conf` y el origen permitido en `CORS_ALLOWED_ORIGINS`.

El frontend Docker escucha en el puerto 8080 del contenedor (publicado como `127.0.0.1:8082` por Compose). El proxy HTTPS debe enviar el dominio del frontend a ese puerto. La API se publica localmente en `127.0.0.1:8081`; no expongas directamente el puerto de MySQL.

El host `librarium-api.emserv.ovh` debe llegar al contenedor Spring Boot y aceptar `GET`, `POST`, `PUT`, `PATCH`, `DELETE` y `OPTIONS`. Si login o registro devuelven 405, el proxy está rechazando el método o la petición está llegando al servidor estático del frontend. Después de cambiar `VITE_API_URL`, reconstruye la imagen frontend: Vite incorpora esa URL durante el build.

## Autenticación y sesión

La API es stateless y usa **JWT Bearer**. La lógica HTTP está separada en `frontend/js/api.js`:

1. `POST /api/auth/login` devuelve `{ token, username, rol }`.
2. `js/api.js` guarda el token en `localStorage` bajo la clave `librarium_token` y lo envía en cada petición protegida: `Authorization: Bearer <token>`.
3. No se usan cookies de autenticación ni CSRF. El endpoint `/api/auth/csrf` ya no existe.
4. Al arrancar, si hay token, se llama a `/api/auth/session` para restaurar el usuario y el rol. Si la API responde `401`, `api.js` limpia el token, emite el evento `sesion-caducada` y `js/app.js` abre el modal de login con un aviso, sin bucles de reintento.
5. Un `403` no cierra la sesión: significa que el token es válido pero la cuenta no tiene permiso para esa operación.
6. El cierre de sesión es local: `api.js` descarta el token. La API no conserva sesión que revocar; un token copiado seguiría siendo válido hasta su caducidad (24 h por defecto).

El token está expuesto a un eventual XSS por estar en `localStorage`. Es una decisión consciente para mantener la paridad con el proyecto de referencia. La mitigación actual es la CSP estricta de `nginx.conf`, la ausencia de scripts de terceros y la caducidad configurable en el backend. Si se endurece en el futuro, la alternativa es cookie `HttpOnly` + CSRF o access tokens de corta duración con refresh rotatorio.

No abras `index.html` directamente con doble clic (`file://`). El navegador puede bloquear las peticiones a la API por seguridad. En local usa siempre `npm run dev` y abre la dirección que muestre Vite, normalmente `http://localhost:5173`.
