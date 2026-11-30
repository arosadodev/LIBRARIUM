// Configuración del cliente web de LIBRARIUM.
// Vite inyecta import.meta.env; el acceso opcional permite previsualizar el
// módulo en entornos que no lo definen.
const viteApiUrl = import.meta.env?.VITE_API_URL
const isViteDevelopment = import.meta.env?.DEV

export const API_URL = (
  viteApiUrl || (isViteDevelopment || ['localhost', '127.0.0.1'].includes(window.location.hostname)
    ? 'http://localhost:8080'
    : 'https://librarium-api.emserv.ovh')
).replace(/\/$/, '')

export const TOKEN_KEY = 'librarium_token'
