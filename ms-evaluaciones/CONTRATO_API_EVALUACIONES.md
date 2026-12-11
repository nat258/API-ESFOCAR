# Contrato API - ms-evaluaciones

Base local: `http://localhost:8082`.

Todos los endpoints requieren `Authorization: Bearer <JWT>`. El servicio reenvía
el JWT a `GET /api/usuarios/perfil` de `ms-usuarios` y obtiene de esa respuesta
la identidad y el rol actuales; Android no envía `idUsuario`.

Los campos JSON de fecha/hora mantienen `OffsetDateTime` ISO-8601 con la zona
`America/Santiago`, sin alterar el instante almacenado. Si la fecha de término
es nula, se serializa como `null`.

Los valores numéricos de los ejemplos son ilustrativos y no representan
inserciones ni datos semilla. Los ensayos y preguntas se leen de Neon.

## Ensayos

### `GET /api/ensayos`

Lista ensayos publicados y activos de tipo `SIMULACRO`. Accesible para
ESTUDIANTE y ADMINISTRADOR con sesión válida.

Respuesta `200`:

```json
[
  {
    "idEnsayo": 1,
    "titulo": "Educación vial básica",
    "descripcion": "Descripción almacenada para el ensayo",
    "duracionMinutos": 15,
    "totalPreguntas": 5,
    "tipoEvaluacion": "SIMULACRO"
  }
]
```

### `GET /api/ensayos/{id}`

Devuelve los metadatos de un ensayo publicado/activo. No expone respuestas
correctas ni retroalimentación.

Respuesta `200`: un objeto con la misma estructura que un elemento del listado.
`duracionMinutos` es `Integer | null`: si un simulacro tiene duración `null`,
no expira; una trivia siempre tiene duración `0`.

### `POST /api/ensayos/{id}/intentos`

ESTUDIANTE y ADMINISTRADOR pueden iniciar un intento propio. Si el usuario ya
tiene un intento `EN_PROGRESO` para el simulacro, recupera ese mismo intento;
las solicitudes repetidas no crean duplicados. Si el intento activo alcanzó su
límites, se cierra automáticamente como `FINALIZADO` con `fechaTermino` igual
al límite y se crea uno nuevo. Si no existe uno en progreso, crea uno nuevo.

- `201 Created`: intento creado.
- `200 OK`: intento `EN_PROGRESO` recuperado mientras aún esté dentro del límite.
- `201 Created`: se creó un nuevo intento después de cerrar uno vencido.

El campo `expirado` indica si el intento alcanzó su límite. Los intentos vencidos
se cierran como `FINALIZADO` y no se devuelven como activos.

Respuesta `201`:

```json
{
  "idIntento": 100,
  "idEnsayo": 1,
  "titulo": "Educación vial básica",
  "tipoEvaluacion": "SIMULACRO",
  "fechaInicio": "2026-12-03T10:00:00-03:00",
  "fechaTermino": null,
  "estado": "EN_PROGRESO",
  "expirado": false
}
```

### `GET /api/ensayos/{id}/intento-en-progreso`

ESTUDIANTE y ADMINISTRADOR recuperan el intento `EN_PROGRESO` más reciente de
su propio usuario para ese simulacro; no requiere conocer `idIntento`.
Devuelve `404` si no existe un intento en progreso. En el flujo Iniciar /
Continuar, ese `404` es esperado y significa que la aplicación puede llamar al
POST de inicio. Si existe un intento vencido, el servidor lo cierra como
`FINALIZADO` antes de responder `404`; conserva sus respuestas y historial.

Respuesta `200`: mismo objeto y tipos que `POST /api/ensayos/{id}/intentos`.

## Intentos y respuestas

### `GET /api/intentos/{id}`

Devuelve el estado del intento propio y si venció el tiempo. Los intentos de
otros usuarios se responden como `404`.

### `GET /api/intentos/{id}/preguntas`

Solo para intentos propios que siguen EN_PROGRESO y dentro del tiempo. Las
preguntas y alternativas se ordenan con sus campos `orden`. Incluye la
alternativa previamente elegida y, únicamente para las preguntas respondidas,
su corrección y retroalimentación. En preguntas pendientes, los campos de
corrección son `null`; nunca se revela su alternativa correcta. La ruta solo
devuelve datos del intento propio.

Respuesta `200`:

```json
[
  {
    "idPregunta": 10,
    "enunciado": "Enunciado almacenado en Neon",
    "orden": 1,
    "alternativas": [
      { "idAlternativa": 40, "texto": "Alternativa A", "orden": 1 },
      { "idAlternativa": 41, "texto": "Alternativa B", "orden": 2 },
      { "idAlternativa": 42, "texto": "Alternativa C", "orden": 3 },
      { "idAlternativa": 43, "texto": "Alternativa D", "orden": 4 }
    ],
    "idAlternativaSeleccionada": 41,
    "respondida": true,
    "esCorrecta": false,
    "idAlternativaCorrecta": 42,
    "textoAlternativaCorrecta": "Alternativa correcta almacenada en Neon",
    "retroalimentacion": "Retroalimentación almacenada en Neon"
  },
  {
    "idPregunta": 11,
    "enunciado": "Pregunta pendiente",
    "orden": 2,
    "alternativas": [
      { "idAlternativa": 44, "texto": "Alternativa A", "orden": 1 },
      { "idAlternativa": 45, "texto": "Alternativa B", "orden": 2 },
      { "idAlternativa": 46, "texto": "Alternativa C", "orden": 3 },
      { "idAlternativa": 47, "texto": "Alternativa D", "orden": 4 }
    ],
    "idAlternativaSeleccionada": null,
    "respondida": false,
    "esCorrecta": null,
    "idAlternativaCorrecta": null,
    "textoAlternativaCorrecta": null,
    "retroalimentacion": null
  }
]
```

Cada pregunta tiene estos tipos: `idPregunta: Integer`, `enunciado: String`,
`orden: Integer`, `alternativas: Array<AlternativaPublica>`,
`idAlternativaSeleccionada: Integer | null`, `respondida: Boolean`,
`esCorrecta: Boolean | null`, `idAlternativaCorrecta: Integer | null`,
`textoAlternativaCorrecta: String | null` y `retroalimentacion: String | null`.
Cada `AlternativaPublica` contiene `idAlternativa: Integer`, `texto: String` y
`orden: Integer`.

### `POST /api/intentos/{id}/respuestas`

Solo acepta intentos propios EN_PROGRESO. La respuesta se almacena una sola vez;
el intento se bloquea durante la operación y se reutiliza la restricción Neon
existente `uq_respuesta_intento` (`UNIQUE (id_intento, id_pregunta)`). El backend
calcula y retorna el resultado inmediatamente.

Solicitud:

```json
{
  "idPregunta": 10,
  "idAlternativa": 41
}
```

Respuesta `200` (correcta o incorrecta):

```json
{
  "idPregunta": 10,
  "idAlternativaSeleccionada": 41,
  "esCorrecta": false,
  "idAlternativaCorrecta": 42,
  "textoAlternativaCorrecta": "Alternativa correcta almacenada en Neon",
  "retroalimentacion": "Retroalimentación almacenada en Neon",
  "respondidas": 1,
  "totalPreguntas": 5
}
```

Una respuesta guardada no puede modificarse ni volver a enviarse.

### `POST /api/intentos/{id}/finalizar`

Finaliza el intento y fija `fechaTermino` desde el servidor. Puede usarse para
cerrar un ensayo cuyo tiempo ya expiró.

Respuesta `200`: el objeto de intento descrito anteriormente con estado
`FINALIZADO`.

### `POST /api/intentos/{id}/abandonar`

Marca el intento como `ABANDONADO` y fija `fechaTermino`. Respuesta `200` con
el objeto de intento actualizado.

### `GET /api/intentos/{id}/resultado`

Solo para intentos propios FINALIZADOS. Los puntajes se calculan en el backend
desde las alternativas y los puntajes de `ensayo_preguntas`.

Respuesta `200`:

```json
{
  "idIntento": 100,
  "idEnsayo": 1,
  "ensayo": "Educación vial básica",
  "tipoEvaluacion": "SIMULACRO",
  "estado": "FINALIZADO",
  "fechaInicio": "2026-12-03T10:00:00-03:00",
  "fechaTermino": "2026-12-03T10:05:00-03:00",
  "totalPreguntas": 5,
  "respondidas": 4,
  "correctas": 3,
  "incorrectas": 1,
  "sinResponder": 1,
  "puntajeTotal": 5,
  "puntajeObtenido": 3,
  "porcentaje": 60.00,
  "tiempoSegundos": 300
}
```

### `GET /api/intentos/{id}/revision`

Solo después de finalizar. Devuelve resultado y revisión de cada pregunta,
incluidas las no respondidas. La alternativa seleccionada puede ser `null`.
Al estar finalizado, la solución correcta y retroalimentación se incluyen para
todas las preguntas.

Respuesta `200`:

```json
{
  "resultado": {
    "idIntento": 100,
    "idEnsayo": 1,
    "ensayo": "Educación vial básica",
    "tipoEvaluacion": "SIMULACRO",
    "estado": "FINALIZADO",
    "fechaInicio": "2026-12-03T10:00:00-03:00",
    "fechaTermino": "2026-12-03T10:05:00-03:00",
    "totalPreguntas": 2,
    "respondidas": 1,
    "correctas": 0,
    "incorrectas": 1,
    "sinResponder": 1,
    "puntajeTotal": 2.00,
    "puntajeObtenido": 0.00,
    "porcentaje": 0.00,
    "tiempoSegundos": 300
  },
  "respuestas": [
    {
      "idPregunta": 10,
      "enunciado": "Pregunta respondida",
      "idAlternativaSeleccionada": 41,
      "textoAlternativaSeleccionada": "Mi respuesta",
      "idAlternativaCorrecta": 42,
      "textoAlternativaCorrecta": "Respuesta correcta",
      "esCorrecta": false,
      "retroalimentacion": "Explicación de la respuesta"
    },
    {
      "idPregunta": 11,
      "enunciado": "Pregunta no respondida",
      "idAlternativaSeleccionada": null,
      "textoAlternativaSeleccionada": null,
      "idAlternativaCorrecta": 47,
      "textoAlternativaCorrecta": "Respuesta correcta",
      "esCorrecta": false,
      "retroalimentacion": "Explicación de la respuesta"
    }
  ]
}
```

`resultado` usa los tipos de `Resultado` documentados en
`GET /api/intentos/{id}/resultado`: `idIntento: Integer`, `idEnsayo: Integer`,
`ensayo: String`, `tipoEvaluacion: String`, `estado: String`,
`fechaInicio: OffsetDateTime` ISO-8601, `fechaTermino: OffsetDateTime | null`,
`totalPreguntas: Long`, `respondidas: Long`, `correctas: Long`,
`incorrectas: Long`, `sinResponder: Long`, `puntajeTotal: BigDecimal`,
`puntajeObtenido: BigDecimal`, `porcentaje: BigDecimal` y
`tiempoSegundos: Long`. Las fechas se serializan como JSON string; números
enteros como JSON number entero y valores `BigDecimal` como JSON number. Cada
elemento de `respuestas` tiene `idPregunta: Integer`, `enunciado: String`,
`idAlternativaSeleccionada: Integer | null`,
`textoAlternativaSeleccionada: String | null`,
`idAlternativaCorrecta: Integer`, `textoAlternativaCorrecta: String`,
`esCorrecta: Boolean` y `retroalimentacion: String | null`.

## Trivia diaria

La fecha se calcula en `America/Santiago`. La primera consulta o inicio del día
crea una fila de ensayo `TRIVIA` como no publicada, persiste esa fila, asigna
cinco preguntas activas con exactamente cuatro alternativas y exactamente una
correcta, persiste las relaciones y finalmente la publica. El proceso ocurre en
una única transacción y se serializa con un bloqueo de la fila de trivia; una
trivia no se puede iniciar antes de publicarse. La selección se persiste una vez
y es compartida por estudiantes. No se asigna un usuario creador a esa fila.
La duración es `0` y no aplica temporizador. Cada intento de trivia debe llevar
la misma `fecha_trivia` que el ensayo asociado; los intentos de simulacro deben
llevar `fecha_trivia: null`.

### `GET /api/trivia/hoy`

ESTUDIANTE y ADMINISTRADOR obtienen la trivia y su propio intento de hoy, si ya
existe. Puede crear la fila diaria compartida de trivia; no crea el intento del
usuario.

Respuesta `200`:

```json
{
  "fecha": "2026-12-03",
  "ensayo": {
    "idEnsayo": 200,
    "titulo": "Trivia diaria 2026-12-03",
    "descripcion": "Trivia diaria de cinco preguntas",
    "duracionMinutos": 0,
    "totalPreguntas": 5,
    "tipoEvaluacion": "TRIVIA"
  },
  "intento": null
}
```

### `POST /api/trivia/hoy/iniciar`

ESTUDIANTE y ADMINISTRADOR inician la trivia del día o recuperan su intento ya
existente.
Restricciones de unicidad en PostgreSQL protegen solicitudes simultáneas.

- `201 Created`: intento creado por primera vez.
- `200 OK`: intento existente recuperado, incluso si ya está finalizado.

Respuesta: objeto de intento descrito en la sección de ensayos.

Para responder, finalizar, revisar y consultar resultados de trivia se usan los
mismos endpoints `/api/intentos/{id}/...`.

## Historial y estadísticas

Todos los resultados se limitan al usuario autenticado; el historial incluye
intentos FINALIZADOS y ABANDONADOS, pero no EN_PROGRESO.

### `GET /api/resultados/historial`

Devuelve una lista de objetos con `idIntento`, `tipoEvaluacion`, `titulo`,
`fechaRealizacion`, `estado`, puntaje obtenido/total, porcentaje, correctas,
incorrectas, sin responder y tiempo utilizado.

Respuesta `200`:

```json
[
  {
    "idIntento": 100,
    "tipoEvaluacion": "SIMULACRO",
    "titulo": "Educación vial básica",
    "fechaRealizacion": "2026-12-03T10:05:00-03:00",
    "estado": "FINALIZADO",
    "puntajeObtenido": 3.00,
    "puntajeTotal": 5.00,
    "porcentaje": 60.00,
    "correctas": 3,
    "incorrectas": 1,
    "sinResponder": 1,
    "tiempoSegundos": 300
  }
]
```

Cada elemento: `idIntento: Integer`, `tipoEvaluacion: String` (`SIMULACRO` o
`TRIVIA`), `titulo: String`, `fechaRealizacion: OffsetDateTime` ISO-8601
(JSON string), `estado: String` (`FINALIZADO` o `ABANDONADO`),
`puntajeObtenido: BigDecimal`, `puntajeTotal: BigDecimal`,
`porcentaje: BigDecimal`, `correctas: Long`, `incorrectas: Long`,
`sinResponder: Long` y `tiempoSegundos: Long`. Las propiedades `BigDecimal` se
serializan como JSON number; las propiedades `Long` e `Integer` como JSON
number entero. Los instantes se mantienen y serializan con el offset de
`America/Santiago` (por ejemplo, `-03:00` o `-04:00` según la fecha).

### `GET /api/resultados/progreso`

Respuesta `200`:

```json
{
  "promedioGeneral": 72.50,
  "mejorResultado": 90.00,
  "ultimoResultado": 60.00,
  "evaluacionesFinalizadas": 2,
  "evaluacionesAbandonadas": 1
}
```

Los porcentajes se expresan de 0 a 100. Si no existen intentos finalizados, los
porcentajes devuelven `0.00`.

### `GET /api/resultados/categorias`

Lista `idCategoria`, `categoria`, `preguntasRespondidas`, `correctas`,
`incorrectas` y `porcentajeCorrectas`, calculados solo con intentos finalizados.

Respuesta `200`:

```json
[
  {
    "idCategoria": 4,
    "categoria": "Señalización vial",
    "preguntasRespondidas": 8,
    "correctas": 6,
    "incorrectas": 2,
    "porcentajeCorrectas": 75.00
  }
]
```

Cada elemento: `idCategoria: Integer`, `categoria: String`,
`preguntasRespondidas: Long`, `correctas: Long`, `incorrectas: Long` y
`porcentajeCorrectas: BigDecimal`.

### `GET /api/resultados/evolucion`

Lista agregados diarios con `fecha`, `evaluaciones` y
`porcentajePromedio`, calculados solo con intentos finalizados.

Respuesta `200`:

```json
[
  {
    "fecha": "2026-12-03",
    "evaluaciones": 2,
    "porcentajePromedio": 72.50
  }
]
```

Cada elemento: `fecha: LocalDate` (`YYYY-MM-DD`, JSON string),
`evaluaciones: Long` y `porcentajePromedio: BigDecimal`. La fecha diaria se
calcula en `America/Santiago`, independientemente de la zona de sesión de
PostgreSQL.

## Errores

El formato común es:

```json
{
  "timestamp": "2026-12-03T10:00:00-03:00",
  "estado": 409,
  "error": "Conflict",
  "mensaje": "La pregunta ya fue respondida en este intento"
}
```

| HTTP | Uso |
|---|---|
| 400 | JSON inválido, pregunta ajena al ensayo o alternativa ajena a la pregunta |
| 401 | JWT ausente/inválido o perfil sin usuario activo |
| 403 | Rol no permitido |
| 404 | Ensayo, pregunta o intento propio no encontrado |
| 409 | Respuesta duplicada, intento terminal o tiempo vencido |
| 503 | `ms-usuarios` no disponible o trivia sin cinco preguntas válidas |

## Variables de entorno

Necesarias para `ms-evaluaciones`:

- `DB_URL`
- `DB_USER`
- `DB_PASSWORD`
- `MS_USUARIOS_INTERNAL_TOKEN`
- `MS_USUARIOS_BASE_URL` (opcional; predeterminado `http://localhost:8080`)

No se copia `JWT_SECRET` a este servicio: valida el JWT reenviándolo a
`ms-usuarios`.

## Ejecución local en PowerShell

Con las variables de entorno configuradas y `ms-usuarios` iniciado:

```powershell
Set-Location C:\Users\natal\OneDrive\Desktop\esfocar-api\ms-documentos
.\mvnw.cmd -f ..\ms-evaluaciones\pom.xml spring-boot:run
```

El servicio escucha en `http://localhost:8082`.

## Persistencia y vistas

Las agregaciones de este contrato se consultan desde las tablas base indicadas
por el esquema compartido; el servicio no depende de las vistas para evitar
asumir columnas o semántica que no estén disponibles en el repositorio. Antes
de ejecutar la migración, revisar las definiciones reales con
`sql/inspeccionar_esquema.sql`. La aplicación fija
`spring.jpa.hibernate.ddl-auto=none` y nunca ejecuta el script automáticamente.
La migración manual reemplaza `chk_duracion_ensayo` para permitir duración
positiva o `null` en SIMULACRO y exigir duración `0` en TRIVIA; mantiene
obligatorio `id_usuario_creador` para SIMULACRO y nulo para TRIVIA. También
reutiliza `uq_respuesta_intento` y añade una validación de consistencia entre
`intentos.fecha_trivia` y el ensayo asociado. La migración no deshabilita ni
elimina los triggers existentes.
