#!/usr/bin/env bash
#
# Comprobaciones HTTP de LIBRARIUM con curl y jq.
#
# Requisitos:
#   - backend arrancado y accesible en API_URL;
#   - MySQL con el esquema y, preferiblemente, los usuarios iniciales creados
#     por DatosIniciales (APP_INIT_*);
#   - curl y jq instalados.
#
# Uso:
#   API_URL=http://localhost:8080 \
#   ADMIN_USERNAME=... ADMIN_PASSWORD=... \
#   USER_USERNAME=... USER_PASSWORD=... \
#   ./docs/comprobaciones.sh
#
# Si USER_* no se define, se omiten las comprobaciones de propiedad (403).
# Si el catálogo está vacío, también se omite el 403 con un aviso, porque no
# hay un libro sobre el que crear y limpiar una reseña de prueba.
#
# El script no contiene credenciales reales: todas se leen del entorno.

set -uo pipefail

API_URL="${API_URL:-http://localhost:8080}"
API_URL="${API_URL%/}"
ADMIN_USERNAME="${ADMIN_USERNAME:-${APP_INIT_ADMIN_USERNAME:-}}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-${APP_INIT_ADMIN_PASSWORD:-}}"
USER_USERNAME="${USER_USERNAME:-${APP_INIT_USER_USERNAME:-}}"
USER_PASSWORD="${USER_PASSWORD:-${APP_INIT_USER_PASSWORD:-}}"

if ! command -v curl >/dev/null 2>&1; then
    echo "ERROR: falta curl." >&2
    exit 2
fi
if ! command -v jq >/dev/null 2>&1; then
    echo "ERROR: falta jq." >&2
    exit 2
fi
if [[ -z "$ADMIN_USERNAME" || -z "$ADMIN_PASSWORD" ]]; then
    echo "ERROR: define ADMIN_USERNAME y ADMIN_PASSWORD (o APP_INIT_ADMIN_*)." >&2
    exit 2
fi

correctas=0
fallidas=0
omitidas=0
LAST_CODE=""
LAST_BODY=""

comprobar() { # descripcion esperado obtenido
    if [[ "$2" == "$3" ]]; then
        echo "  OK    $1 -> HTTP $3"
        correctas=$((correctas + 1))
    else
        echo "  FALLO $1 -> esperado HTTP $2, obtenido HTTP $3"
        fallidas=$((fallidas + 1))
    fi
}

comprobar_json() { # descripcion esperado jq
    if [[ "$2" == "$LAST_CODE" ]] && printf '%s' "$LAST_BODY" | jq -e "$3" >/dev/null 2>&1; then
        echo "  OK    $1 -> HTTP $LAST_CODE y JSON válido"
        correctas=$((correctas + 1))
    else
        echo "  FALLO $1 -> HTTP $LAST_CODE"
        printf '        %s\n' "$LAST_BODY" | head -c 300
        echo
        fallidas=$((fallidas + 1))
    fi
}

omitir() {
    echo "  OMITE $1"
    omitidas=$((omitidas + 1))
}

http() { # metodo ruta [token] [cuerpo]
    local metodo=$1 ruta=$2 token=${3:-} cuerpo=${4:-}
    local args=(-sS --max-time 15 -w $'\n%{http_code}' -X "$metodo" "$API_URL$ruta")
    [[ -n "$token" ]] && args+=(-H "Authorization: Bearer $token")
    [[ -n "$cuerpo" ]] && args+=(-H 'Content-Type: application/json' -d "$cuerpo")
    local salida
    salida=$(curl "${args[@]}")
    LAST_CODE=${salida##*$'\n'}
    LAST_BODY=${salida%$'\n'*}
}

login() { # username password -> imprime el token
    local usuario=$1 clave=$2 cuerpo
    cuerpo=$(jq -n --arg u "$usuario" --arg p "$clave" '{username:$u,password:$p}')
    http POST /api/auth/login "" "$cuerpo"
    if [[ "$LAST_CODE" != "200" ]]; then
        echo "No se pudo iniciar sesión con $usuario (HTTP $LAST_CODE)." >&2
        return 1
    fi
    printf '%s' "$LAST_BODY" | jq -r '.token // empty'
}

echo "== LIBRARIUM: comprobaciones en $API_URL =="

echo "== 1. Salud y login =="
http GET /actuator/health
if [[ "$LAST_CODE" != "200" ]]; then
    echo "  FALLO la API no responde en $API_URL (HTTP $LAST_CODE)"
    exit 1
fi
comprobar "salud de la API" 200 "$LAST_CODE"

if ! ADMIN_TOKEN=$(login "$ADMIN_USERNAME" "$ADMIN_PASSWORD"); then
    echo "ERROR: no se pudo obtener el token del administrador." >&2
    exit 1
fi
if [[ -z "$ADMIN_TOKEN" ]]; then
    echo "ERROR: el login no devolvió token." >&2
    exit 1
fi
echo "  OK    login del administrador"

http GET /api/auth/session "$ADMIN_TOKEN"
comprobar_json "sesión del administrador" 200 \
    '.username == "'"$ADMIN_USERNAME"'" and .rol == "ROLE_ADMIN"'

echo "== 2. 401 sin token y con token inválido =="
http GET /api/usuarios/me
comprobar_json "401 sin token" 401 \
    '.status == 401 and .error == "Unauthorized" and (.timestamp | type == "string") and (.message | length > 0) and .path == "/api/usuarios/me"'

http GET /api/usuarios/me "esto.no.es.un.jwt"
comprobar_json "401 con token inválido" 401 \
    '.status == 401 and .error == "Unauthorized"'

http GET /api/anotaciones
comprobar_json "401 en ruta protegida sin token" 401 \
    '.status == 401 and .error == "Unauthorized"'

echo "== 3. Validación 400 y recurso inexistente 404 =="
SUFIJO="$(date +%s)-$RANDOM"
CUERPO_CORTO=$(jq -n --arg u "check_$SUFIJO" --arg e "check_$SUFIJO@example.invalid" \
    --arg p "123456" '{username:$u,email:$e,password:$p}')
http POST /api/auth/register "" "$CUERPO_CORTO"
comprobar_json "400 por contraseña de 6 caracteres" 400 \
    '.status == 400 and .error == "Bad Request" and (.message | length > 0)'

http GET /api/libros/999999999
comprobar_json "404 de libro inexistente" 404 \
    '.status == 404 and .error == "Not Found"'

echo "== 4. Rutas públicas =="
http GET /api/libros
comprobar "catálogo público" 200 "$LAST_CODE"
LIBROS="$LAST_BODY"

http GET /api/resenas
comprobar "reseñas públicas" 200 "$LAST_CODE"

http GET "/api/usuarios/$ADMIN_USERNAME"
comprobar "perfil público" 200 "$LAST_CODE"

echo "== 5. 403 de propiedad =="
if [[ -z "$USER_USERNAME" || -z "$USER_PASSWORD" ]]; then
    omitir "403: define USER_USERNAME y USER_PASSWORD para probar la propiedad"
elif [[ "$USER_USERNAME" == "$ADMIN_USERNAME" ]]; then
    omitir "403: USER_USERNAME no puede ser el mismo que el administrador"
elif ! USER_TOKEN=$(login "$USER_USERNAME" "$USER_PASSWORD"); then
    omitir "403: no se pudo iniciar sesión con el usuario de prueba"
else
    http GET /api/auth/session "$USER_TOKEN"
    ROL_USUARIO=$(printf '%s' "$LAST_BODY" | jq -r '.rol // empty')
    if [[ "$ROL_USUARIO" == "ROLE_ADMIN" ]]; then
        omitir "403: el usuario de prueba también es administrador"
    else
        LIBRO_ID=$(printf '%s' "$LIBROS" | jq -r '.[0].id // empty' 2>/dev/null)
        if [[ -z "$LIBRO_ID" ]]; then
            omitir "403: el catálogo está vacío; no se puede crear una reseña de prueba"
        else
            CUERPO_RESENA=$(jq -n --argjson libroId "$LIBRO_ID" \
                --arg comentario "Comprobación automática $SUFIJO" \
                '{libroId:$libroId,puntuacion:5,comentario:$comentario}')
            http POST /api/resenas "$ADMIN_TOKEN" "$CUERPO_RESENA"
            if [[ "$LAST_CODE" == "200" ]]; then
                REVIEW_ID=$(printf '%s' "$LAST_BODY" | jq -r '.id // empty')
            else
                REVIEW_ID=""
            fi
            if [[ -z "$REVIEW_ID" ]]; then
                omitir "403: el administrador ya tiene una reseña en ese libro o no se pudo crear"
            else
                http DELETE "/api/resenas/$REVIEW_ID" "$USER_TOKEN"
                comprobar_json "403 al borrar una reseña ajena" 403 \
                    '.status == 403 and .error == "Forbidden"'

                http DELETE "/api/resenas/$REVIEW_ID" "$ADMIN_TOKEN"
                comprobar "limpieza de la reseña de prueba por el administrador" 204 "$LAST_CODE"
            fi
        fi
    fi
fi

echo
echo "== Resumen: $correctas correctas, $fallidas fallidas, $omitidas omitidas =="
if [[ "$fallidas" -gt 0 ]]; then
    exit 1
fi
