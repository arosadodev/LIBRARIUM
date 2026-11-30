// Cliente HTTP centralizado de LIBRARIUM.
//
// Responsabilidades:
//  - guardar, leer y borrar el JWT de localStorage;
//  - inyectar Authorization: Bearer en las rutas protegidas;
//  - convertir errores HTTP en Error con mensaje y status;
//  - ante un 401, limpiar la sesión y avisar a la vista mediante el evento
//    "sesion-caducada" (la vista decide abrir el modal y mostrar el aviso).
import { API_URL, TOKEN_KEY } from './config.js'

const PUBLIC_AUTH_PATHS = new Set(['/api/auth/login', '/api/auth/register'])

export function storedToken() {
  try { return localStorage.getItem(TOKEN_KEY) } catch { return null }
}

export function saveToken(token) {
  try { localStorage.setItem(TOKEN_KEY, token) } catch {}
}

export function clearStoredToken() {
  try {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem('librarium_username')
    localStorage.removeItem('librarium_role')
    sessionStorage.removeItem(TOKEN_KEY)
    sessionStorage.removeItem('librarium_username')
    sessionStorage.removeItem('librarium_role')
  } catch {}
}

function notificarSesionCaducada(hadToken) {
  window.dispatchEvent(new CustomEvent('sesion-caducada', { detail: { hadToken } }))
}

export async function request(path, options = {}) {
  const method = (options.method || 'GET').toUpperCase()
  const isPublicAuth = PUBLIC_AUTH_PATHS.has(path)
  const token = isPublicAuth ? null : storedToken()
  const headers = {
    ...(options.body ? { 'Content-Type': 'application/json' } : {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...options.headers
  }

  let response
  try {
    response = await fetch(`${API_URL}${path}`, { ...options, method, headers })
  } catch {
    throw new Error('No se puede conectar con la API. Comprueba tu conexión e inténtalo de nuevo.')
  }

  const responseText = response.status === 204 ? '' : await response.text()
  let responseBody = null
  if (responseText.trim()) {
    try { responseBody = JSON.parse(responseText) } catch { responseBody = responseText }
  }

  // 401: el token no es válido o ha caducado. 403 no cierra la sesión: el
  // token es válido pero la cuenta no tiene permiso para esa operación.
  if (response.status === 401 && !isPublicAuth) {
    clearStoredToken()
    notificarSesionCaducada(Boolean(token))
  }

  if (!response.ok) {
    const bodyMessage = responseBody && typeof responseBody === 'object'
      ? responseBody.message || responseBody.error
      : typeof responseBody === 'string' && !/^\s*</.test(responseBody) ? responseBody : null
    const fallbackMessage = response.status === 405
      ? `El servidor rechazó ${method} ${path} (405). Comprueba que librarium-api.emserv.ovh apunta al contenedor Spring Boot y que el proxy permite este método HTTP.`
      : /^\s*</.test(responseText)
      ? `La API respondió con el estado ${response.status}, pero devolvió una página HTML. Comprueba que el backend y el frontend estén desplegados en sus versiones compatibles.`
      : `La API respondió con el estado ${response.status} y no devolvió un error JSON válido.`
    const requestError = new Error(bodyMessage || fallbackMessage)
    requestError.status = response.status
    throw requestError
  }

  return responseBody
}

export async function login(credentials) {
  const result = await request('/api/auth/login', {
    method: 'POST',
    body: JSON.stringify(credentials)
  })
  if (!result || typeof result !== 'object' || !result.token) {
    throw new Error('La API no devolvió un token de inicio de sesión válido. Comprueba que el backend y el frontend estén desplegados en versiones compatibles.')
  }
  saveToken(result.token)
  return result
}

export function logout() {
  // La API es stateless: cerrar sesión consiste en descartar el JWT local.
  clearStoredToken()
}

export async function currentSession() {
  return request('/api/auth/session')
}
