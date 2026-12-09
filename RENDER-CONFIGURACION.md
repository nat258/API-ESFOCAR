# Configuración de Render

Despliega cada microservicio como un Web Service independiente usando el runtime Docker y la rama del repositorio que contiene los Dockerfiles.

## Ajustes por servicio

| Servicio | Root Directory | Dockerfile Path | Health Check Path |
|---|---|---|---|
| `ms-usuarios` | `ms-usuarios` | `./Dockerfile` | `/actuator/health` |
| `ms-documentos` | `ms-documentos` | `./Dockerfile` | `/actuator/health` |
| `ms-evaluaciones` | `ms-evaluaciones` | `./Dockerfile` | `/actuator/health` |

Render proporciona `PORT` al contenedor. No se debe fijar manualmente: cada Dockerfile lo pasa a Spring Boot y las propiedades conservan los puertos locales como valores predeterminados.

## `ms-usuarios`

Configura estas variables en Render:

| Variable | Obligatoria | Valor que se debe proporcionar |
|---|---|---|
| `DB_URL` | Sí | URL JDBC PostgreSQL de Neon, con el formato `jdbc:postgresql://<host>:<port>/<database>?sslmode=require` |
| `DB_USER` | Sí | Usuario configurado para la base Neon |
| `DB_PASSWORD` | Sí | Contraseña de la base Neon |
| `JWT_SECRET` | Sí | Secreto Base64 para firmar JWT |
| `MS_USUARIOS_INTERNAL_TOKEN` | Sí | Token interno compartido por los tres servicios |
| `PORT` | La proporciona Render | No ingresar manualmente |

La URL pública de este servicio debe copiarse a `MS_USUARIOS_BASE_URL` en los otros dos servicios. No se inventa el dominio: Render lo asigna después de crear el servicio.

## `ms-documentos`

Configura estas variables en Render:

| Variable | Obligatoria | Valor que se debe proporcionar |
|---|---|---|
| `DB_URL` | Sí | URL JDBC PostgreSQL de Neon con SSL |
| `DB_USER` | Sí | Usuario configurado para la base Neon |
| `DB_PASSWORD` | Sí | Contraseña de la base Neon |
| `MS_USUARIOS_INTERNAL_TOKEN` | Sí | El mismo token interno usado por `ms-usuarios` |
| `MS_USUARIOS_BASE_URL` | Sí en Render | URL pública HTTPS asignada por Render a `ms-usuarios` |
| `SUPABASE_URL` | Sí | URL del proyecto Supabase |
| `SUPABASE_SECRET_KEY` | Sí | Clave de servidor para Supabase Storage |
| `PORT` | La proporciona Render | No ingresar manualmente |

El bucket se mantiene configurado como `documentos-esfocar`.

## `ms-evaluaciones`

Configura estas variables en Render:

| Variable | Obligatoria | Valor que se debe proporcionar |
|---|---|---|
| `DB_URL` | Sí | URL JDBC PostgreSQL de Neon con SSL |
| `DB_USER` | Sí | Usuario configurado para la base Neon |
| `DB_PASSWORD` | Sí | Contraseña de la base Neon |
| `MS_USUARIOS_INTERNAL_TOKEN` | Sí | El mismo token interno usado por `ms-usuarios` |
| `MS_USUARIOS_BASE_URL` | Sí en Render | URL pública HTTPS asignada por Render a `ms-usuarios` |
| `PORT` | La proporciona Render | No ingresar manualmente |

## Orden recomendado

1. Desplegar `ms-usuarios`.
2. Copiar la URL pública HTTPS que Render asigna.
3. Configurar esa URL como `MS_USUARIOS_BASE_URL` en `ms-documentos` y `ms-evaluaciones`.
4. Desplegar los otros dos servicios.
5. Comprobar `/actuator/health` en cada URL pública.

Los servicios Free deben comunicarse usando direcciones públicas HTTPS. No uses `localhost` ni direcciones privadas de Render para `MS_USUARIOS_BASE_URL`.

No agregues secretos a Git, Dockerfiles, Android ni a este documento. El plan Free puede suspender servicios inactivos y causar un arranque en frío.

## Notas de compatibilidad

- `DB_URL` debe ser una URL JDBC; una URL PostgreSQL sin el prefijo `jdbc:` no sirve como datasource Spring.
- No existe una variable `JWT_EXPIRATION_MS` en la configuración actual. La expiración se mantiene en `jwt.expiration`.
- `GET /api/conexion` conserva su respuesta actual para no cambiar el contrato que podría consumir Android. Su campo `baseDatos` divulga el nombre de la base; confirmar el uso en Android antes de cambiarlo.
