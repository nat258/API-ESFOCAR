-- Migración manual para evaluaciones y trivia diaria.
-- Revisar primero sql/inspeccionar_esquema.sql y respaldar Neon.
-- Este archivo no se ejecuta desde la aplicación.

BEGIN;

DO $$
DECLARE
    columnas_pk text[];
    columnas_uq text[];
BEGIN
    IF to_regclass('public.ensayos') IS NULL
       OR to_regclass('public.ensayo_preguntas') IS NULL
       OR to_regclass('public.intentos') IS NULL
       OR to_regclass('public.respuestas') IS NULL THEN
        RAISE EXCEPTION 'Faltan tablas requeridas; no se aplicó la migración';
    END IF;

    SELECT array_agg(a.attname::text ORDER BY a.attname::text)
    INTO columnas_pk
    FROM pg_constraint c
    CROSS JOIN LATERAL unnest(c.conkey) AS pk(attnum)
    JOIN pg_attribute a
      ON a.attrelid = c.conrelid
     AND a.attnum = pk.attnum
    WHERE c.conrelid = 'public.ensayo_preguntas'::regclass
      AND c.contype = 'p';

    IF columnas_pk IS DISTINCT FROM ARRAY['id_ensayo', 'id_pregunta']::text[] THEN
        RAISE EXCEPTION
            'La PK real de ensayo_preguntas no coincide con (id_ensayo, id_pregunta); revisar antes de migrar';
    END IF;

    SELECT array_agg(a.attname::text ORDER BY key.ordinality)
    INTO columnas_uq
    FROM pg_constraint c
    CROSS JOIN LATERAL unnest(c.conkey) WITH ORDINALITY AS key(attnum, ordinality)
    JOIN pg_attribute a
      ON a.attrelid = c.conrelid
     AND a.attnum = key.attnum
    WHERE c.conrelid = 'public.respuestas'::regclass
      AND c.conname = 'uq_respuesta_intento'
      AND c.contype = 'u';

    IF columnas_uq IS DISTINCT FROM ARRAY['id_intento', 'id_pregunta']::text[] THEN
        RAISE EXCEPTION
            'No existe la restricción uq_respuesta_intento esperada; revisar el esquema antes de migrar';
    END IF;
END
$$;

ALTER TABLE public.ensayos
    ADD COLUMN IF NOT EXISTS tipo_evaluacion varchar(20);

UPDATE public.ensayos
SET tipo_evaluacion = 'SIMULACRO'
WHERE tipo_evaluacion IS NULL;

ALTER TABLE public.ensayos
    ALTER COLUMN tipo_evaluacion SET DEFAULT 'SIMULACRO',
    ALTER COLUMN tipo_evaluacion SET NOT NULL,
    ALTER COLUMN id_usuario_creador DROP NOT NULL,
    ADD COLUMN IF NOT EXISTS fecha_trivia date;

ALTER TABLE public.ensayos
    DROP CONSTRAINT IF EXISTS chk_duracion_ensayo,
    ADD CONSTRAINT chk_duracion_ensayo
        CHECK (
            (tipo_evaluacion = 'SIMULACRO'
                AND (duracion_minutos IS NULL OR duracion_minutos > 0))
            OR (tipo_evaluacion = 'TRIVIA' AND duracion_minutos = 0)
        );

ALTER TABLE public.intentos
    ADD COLUMN IF NOT EXISTS fecha_trivia date;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM public.ensayos
        WHERE tipo_evaluacion = 'SIMULACRO'
          AND id_usuario_creador IS NULL
    ) THEN
        RAISE EXCEPTION
            'Hay simulacros existentes sin id_usuario_creador; corregirlos antes de migrar';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conrelid = 'public.ensayos'::regclass
          AND conname = 'ck_ensayos_tipo_evaluacion'
    ) THEN
        ALTER TABLE public.ensayos
            ADD CONSTRAINT ck_ensayos_tipo_evaluacion
            CHECK (tipo_evaluacion IN ('SIMULACRO', 'TRIVIA'));
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conrelid = 'public.ensayos'::regclass
          AND conname = 'ck_ensayos_creador_por_tipo'
    ) THEN
        ALTER TABLE public.ensayos
            ADD CONSTRAINT ck_ensayos_creador_por_tipo
            CHECK (
                (tipo_evaluacion = 'SIMULACRO' AND id_usuario_creador IS NOT NULL)
                OR (tipo_evaluacion = 'TRIVIA' AND id_usuario_creador IS NULL)
            );
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conrelid = 'public.ensayos'::regclass
          AND conname = 'ck_ensayos_fecha_trivia'
    ) THEN
        ALTER TABLE public.ensayos
            ADD CONSTRAINT ck_ensayos_fecha_trivia
            CHECK (
                (tipo_evaluacion = 'SIMULACRO' AND fecha_trivia IS NULL)
                OR (
                    tipo_evaluacion = 'TRIVIA'
                    AND fecha_trivia IS NOT NULL
                    AND id_usuario_creador IS NULL
                )
            );
    END IF;
END
$$;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM public.intentos i
        JOIN public.ensayos e ON e.id_ensayo = i.id_ensayo
        WHERE (e.tipo_evaluacion = 'TRIVIA'
                   AND i.fecha_trivia IS DISTINCT FROM e.fecha_trivia)
           OR (e.tipo_evaluacion = 'SIMULACRO' AND i.fecha_trivia IS NOT NULL)
    ) THEN
        RAISE EXCEPTION
            'Hay intentos con fecha_trivia incompatible con su ensayo; corregirlos antes de migrar';
    END IF;
END
$$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_ensayos_trivia_fecha
    ON public.ensayos (fecha_trivia)
    WHERE tipo_evaluacion = 'TRIVIA';

CREATE UNIQUE INDEX IF NOT EXISTS uq_intentos_trivia_usuario_fecha
    ON public.intentos (id_usuario, fecha_trivia)
    WHERE fecha_trivia IS NOT NULL;

CREATE OR REPLACE FUNCTION public.validar_fecha_trivia_intento()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    tipo_ensayo varchar(20);
    fecha_ensayo date;
BEGIN
    SELECT e.tipo_evaluacion, e.fecha_trivia
    INTO tipo_ensayo, fecha_ensayo
    FROM public.ensayos e
    WHERE e.id_ensayo = NEW.id_ensayo;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'El ensayo asociado al intento no existe'
            USING ERRCODE = '23503';
    END IF;

    IF (tipo_ensayo = 'TRIVIA'
            AND NEW.fecha_trivia IS DISTINCT FROM fecha_ensayo)
       OR (tipo_ensayo = 'SIMULACRO' AND NEW.fecha_trivia IS NOT NULL) THEN
        RAISE EXCEPTION 'fecha_trivia no coincide con el tipo y fecha del ensayo'
            USING ERRCODE = '23514';
    END IF;

    RETURN NEW;
END
$$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_trigger
        WHERE tgrelid = 'public.intentos'::regclass
          AND tgname = 'trg_validar_fecha_trivia_intento'
          AND NOT tgisinternal
    ) THEN
        CREATE TRIGGER trg_validar_fecha_trivia_intento
        BEFORE INSERT OR UPDATE OF id_ensayo, fecha_trivia
        ON public.intentos
        FOR EACH ROW
        EXECUTE FUNCTION public.validar_fecha_trivia_intento();
    END IF;
END
$$;

COMMIT;
