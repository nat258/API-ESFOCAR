# API ESFOCAR

API REST desarrollada con Spring Boot para la aplicación móvil **ESFOCAR**, orientada a la gestión de usuarios, documentos y evaluaciones educativas.

El proyecto está organizado como tres microservicios independientes que comparten una base de datos PostgreSQL/Neon y se comunican mediante HTTP. El microservicio de usuarios centraliza la autenticación con Spring Security y JWT, mientras que los servicios de documentos y evaluaciones utilizan el token interno compartido para validar usuarios y roles.

## Tabla de contenidos

- [Características](#características)
- [Arquitectura](#arquitectura)
- [Microservicios](#microservicios)
- [Tecnologías](#tecnologías)
- [Requisitos](#requisitos)
- [Configuración](#configuración)
- [Ejecutar el proyecto](#ejecutar-el-proyecto)
- [Puertos y URLs](#puertos-y-urls)
- [Base de datos](#base-de-datos)
- [Contratos de API](#contratos-de-api)
- [Pruebas](#pruebas)
- [Estructura del repositorio](#estructura-del-repositorio)
- [Consideraciones de seguridad](#consideraciones-de-seguridad)
- [Contribuir](#contribuir)

## Características

- Registro e inicio de sesión de usuarios.
- Protección de endpoints mediante Spring Security y tokens JWT.
- Gestión de perfiles y permisos por rol.
- Administración y consulta de documentos.
- Evaluaciones tipo simulacro.
- Trivia diaria compartida por los usuarios.
- Registro de intentos, respuestas y resultados.
- Persistencia de datos en PostgreSQL/Neon.
- Almacenamiento de archivos en Supabase Storage.
- Comunicación entre microservicios mediante credenciales internas.

## Arquitectura

```text
Aplicación móvil ESFOCAR
            │
            ├──► ms-usuarios       :8080
            ├──► ms-documentos     :8081
            └──► ms-evaluaciones   :8082
                     │                 │
                     └────────┬────────┘
                              ▼
                    PostgreSQL / Neon
                              │
                              ▼
                     Supabase Storage
```

Cada microservicio es una aplicación Spring Boot independiente construida con Maven. Comparten el esquema de base de datos, pero se ejecutan en procesos y puertos separados.

El flujo general es:

1. El usuario se autentica en `ms-usuarios`.
2. El usuario recibe un JWT válido por una hora.
3. La aplicación envía ese JWT a los endpoints protegidos.
4. `ms-documentos` y `ms-evaluaciones` utilizan el servicio de usuarios para validar la identidad y obtener el rol.
5. La información se persiste en PostgreSQL y los archivos se almacenan en Supabase.

## Microservicios

### 1. ms-usuarios

Microservicio encargado de la identidad y la autenticación.

Responsabilidades principales:

- Registro de usuarios.
- Inicio de sesión.
- Generación de tokens JWT.
- Validación de credenciales.
- Gestión de perfiles.
- Control de acceso y roles.
- Validación interna solicitada por otros microservicios.

Tecnologías específicas:

- Spring Security.
- JJWT 0.12.6.
- Spring Data JPA.
- Bean Validation.
- PostgreSQL.

Puerto predeterminado: `8080`.

### 2. ms-documentos

Microservicio encargado de la administración de documentos.

Responsabilidades principales:

- Gestión de documentos relacionados con ESFOCAR.
- Persistencia de metadatos en PostgreSQL.
- Almacenamiento de archivos en Supabase Storage.
- Validación del usuario a través de `ms-usuarios`.
- Control de archivos y límites de carga.

Configuración destacada:

- Tamaño máximo por archivo: `10 MB`.
- Tamaño máximo de la solicitud: `11 MB`.
- Bucket de Supabase: `documentos-esfocar`.

Puerto predeterminado: `8081`.

### 3. ms-evaluaciones

Microservicio encargado de simulacros, preguntas, respuestas, intentos y estadísticas.

Responsabilidades principales:

- Consulta de evaluaciones activas y publicadas.
- Inicio y recuperación de intentos.
- Presentación de preguntas y alternativas.
- Registro de respuestas únicas.
- Finalización y abandono de intentos.
- Cálculo de resultados y puntajes.
- Consulta del historial y progreso.
- Estadísticas por categoría y evolución diaria.
- Gestión de la trivia diaria.

El contrato detallado se encuentra en [`ms-evaluaciones/CONTRATO_API_EVALUACIONES.md`](./ms-evaluaciones/CONTRATO_API_EVALUACIONES.md).

Puerto predeterminado: `8082`.

## Tecnologías

- Java 21.
- Spring Boot 4.2.0.
- Spring Web MVC.
- Spring Data JPA / Hibernate.
- Spring Security.
- Spring Validation.
- JWT con JJWT 0.12.6.
- PostgreSQL / Neon.
- PL/pgSQL.
- Supabase Storage.
- Maven Wrapper.
- Lombok.

## Requisitos

Antes de ejecutar el proyecto, necesitas:

- JDK 21 o superior.
- Maven, opcional si se usa el `mvnw` incluido.
- Una instancia de PostgreSQL o Neon.
- Acceso a una cuenta de Supabase para el servicio de documentos.
- PowerShell, Bash o terminal compatible.
- Git.

Comprueba la versión de Java:

```bash
java -version
```

## Configuración

Los tres microservicios utilizan variables de entorno. No deben almacenarse credenciales reales en los archivos `application.properties` ni en el repositorio.

### Variables comunes

| Variable | Descripción |
|---|---|
| `DB_URL` | URL JDBC de PostgreSQL/Neon |
| `DB_USER` | Usuario de la base de datos |
| `DB_PASSWORD` | Contraseña de la base de datos |
| `MS_USUARIOS_INTERNAL_TOKEN` | Credencial compartida entre microservicios |

### Variables exclusivas de ms-usuarios

| Variable | Descripción |
|---|---|
| `JWT_SECRET` | Clave secreta usada para firmar y verificar JWT |

La duración configurada del JWT es de `3600000` ms, es decir, una hora.

### Variables exclusivas de ms-documentos

| Variable | Descripción |
|---|---|
| `MS_USUARIOS_BASE_URL` | URL de usuarios; por defecto `http://localhost:8080` |
| `SUPABASE_URL` | URL del proyecto Supabase |
| `SUPABASE_SECRET_KEY` | Clave usada para acceder a Supabase Storage |

### Variables exclusivas de ms-evaluaciones

| Variable | Descripción |
|---|---|
| `MS_USUARIOS_BASE_URL` | URL de usuarios; por defecto `http://localhost:8080` |

### Ejemplo en Linux/macOS

```bash
export DB_URL='jdbc:postgresql://HOST:5432/BASE_DATOS?sslmode=require'
export DB_USER='usuario'
export DB_PASSWORD='contraseña'
export JWT_SECRET='clave-larga-y-segura'
export MS_USUARIOS_INTERNAL_TOKEN='token-interno-compartido'
export MS_USUARIOS_BASE_URL='http://localhost:8080'
export SUPABASE_URL='https://PROYECTO.supabase.co'
export SUPABASE_SECRET_KEY='clave-supabase'
```

### Ejemplo en PowerShell

```powershell
$env:DB_URL='jdbc:postgresql://HOST:5432/BASE_DATOS?sslmode=require'
$env:DB_USER='usuario'
$env:DB_PASSWORD='contraseña'
$env:JWT_SECRET='clave-larga-y-segura'
$env:MS_USUARIOS_INTERNAL_TOKEN='token-interno-compartido'
$env:MS_USUARIOS_BASE_URL='http://localhost:8080'
$env:SUPABASE_URL='https://PROYECTO.supabase.co'
$env:SUPABASE_SECRET_KEY='clave-supabase'
```

## Ejecutar el proyecto

Primero configura las variables de entorno y verifica que PostgreSQL y Supabase estén disponibles.

Los servicios deben iniciarse en este orden recomendado:

### 1. ms-usuarios

```bash
cd ms-usuarios
./mvnw spring-boot:run
```

En Windows:

```powershell
cd ms-usuarios
.\mvnw.cmd spring-boot:run
```

Disponible en: <http://localhost:8080>

### 2. ms-documentos

Abre otra terminal:

```bash
cd ms-documentos
./mvnw spring-boot:run
```

Disponible en: <http://localhost:8081>

### 3. ms-evaluaciones

Abre una tercera terminal:

```bash
cd ms-evaluaciones
./mvnw spring-boot:run
```

Disponible en: <http://localhost:8082>

También puedes generar los ejecutables JAR:

```bash
cd ms-usuarios && ./mvnw clean package
cd ../ms-documentos && ./mvnw clean package
cd ../ms-evaluaciones && ./mvnw clean package
```

Los archivos generados quedarán en las respectivas carpetas `target/`.

## Puertos y URLs

| Microservicio | Puerto | URL local |
|---|---:|---|
| ms-usuarios | 8080 | <http://localhost:8080> |
| ms-documentos | 8081 | <http://localhost:8081> |
| ms-evaluaciones | 8082 | <http://localhost:8082> |

## Base de datos

Todos los servicios comparten variables de conexión JDBC a PostgreSQL/Neon.

La configuración JPA actual usa:

```properties
spring.jpa.hibernate.ddl-auto=none
spring.jpa.open-in-view=false
```

Esto significa que Hibernate no crea ni modifica automáticamente las tablas. La estructura de la base de datos debe administrarse mediante migraciones o scripts SQL existentes.

Scripts disponibles en `ms-evaluaciones/sql`:

- `inspeccionar_esquema.sql`: consulta estructura y metadatos.
- `actualizar_validacion_inicio_intento.sql`: ajusta validaciones relacionadas con intentos.
- `migracion_trivia_diaria.sql`: contiene las modificaciones necesarias para la trivia diaria.

Antes de ejecutar scripts de migración, revisa el esquema real y realiza una copia de seguridad de la base de datos.

## Contratos de API

### Autenticación

Los endpoints protegidos esperan un encabezado como:

```http
Authorization: Bearer <JWT>
```

El token es emitido por `ms-usuarios` y tiene una duración de una hora.

### Evaluaciones

Consulta [`CONTRATO_API_EVALUACIONES.md`](./ms-evaluaciones/CONTRATO_API_EVALUACIONES.md) para consultar:

- Endpoints de ensayos y simulacros.
- Inicio, continuación y finalización de intentos.
- Envío de respuestas.
- Resultados e historial.
- Estadísticas por categoría y fecha.
- Trivia diaria.
- Ejemplos de respuestas.
- Códigos de error.
- Reglas de seguridad y persistencia.

Ejemplo de uso:

```bash
curl -X GET 'http://localhost:8082/api/ensayos' \
  -H 'Authorization: Bearer TU_JWT'
```

## Pruebas

Los tres microservicios incluyen directorios `src/test` y dependencias de pruebas de Spring Boot.

Ejecuta las pruebas de un microservicio:

```bash
cd ms-usuarios
./mvnw test
```

```bash
cd ms-documentos
./mvnw test
```

```bash
cd ms-evaluaciones
./mvnw test
```

Para limpiar archivos compilados y ejecutar la suite completa:

```bash
./mvnw clean test
```

## Estructura del repositorio

```text
API-ESFOCAR/
├── ms-usuarios/
│   ├── src/main/java/
│   ├── src/main/resources/
│   │   └── application.properties
│   ├── src/test/
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
├── ms-documentos/
│   ├── src/main/java/
│   ├── src/main/resources/
│   │   └── application.properties
│   ├── src/test/
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
└── ms-evaluaciones/
    ├── sql/
    ├── src/main/java/
    ├── src/main/resources/
    │   └── application.properties
    ├── src/test/
    ├── CONTRATO_API_EVALUACIONES.md
    └── pom.xml
```

## Consideraciones de seguridad

- Usa valores largos y aleatorios para `JWT_SECRET` y `MS_USUARIOS_INTERNAL_TOKEN`.
- Nunca publiques tokens, contraseñas o credenciales de Supabase.
- Usa secretos administrados por el entorno o la plataforma de despliegue.
- Desactiva logs SQL en producción si pueden revelar información sensible.
- Configura CORS únicamente para los dominios permitidos.
- Usa HTTPS en los entornos desplegados.
- Protege cada endpoint de acuerdo con su rol requerido.
- Realiza copias de seguridad antes de aplicar migraciones SQL.
- Limita la exposición de servicios internos cuando no sean necesarios desde Internet.

## Contribuir

1. Crea una rama a partir de `main`.
2. Realiza cambios pequeños y bien definidos.
3. Agrega o actualiza pruebas cuando sea necesario.
4. Ejecuta `./mvnw test` en los microservicios afectados.
5. Actualiza el contrato o el README si cambia una API o variable de entorno.
6. Crea un pull request con una descripción clara del cambio.

## Licencia

Este repositorio no incluye actualmente un archivo de licencia. Antes de reutilizar el código fuera del proyecto, debes confirmar las condiciones con el propietario del repositorio.
