-- Migración propuesta. No ejecutar hasta revisar inspeccionar_integridad_usuarios.sql
-- y resolver cualquier duplicado o rol inválido existente.

BEGIN;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM public.usuarios
        GROUP BY run
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'Existen RUN duplicados; no se aplicó la migración';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM public.usuarios
        GROUP BY LOWER(BTRIM(correo))
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'Existen correos duplicados sin distinguir mayúsculas; no se aplicó la migración';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM public.roles
        WHERE nombre NOT IN (
            'ESTUDIANTE',
            'PROFESOR',
            'ADMINISTRADOR'
        )
    ) THEN
        RAISE EXCEPTION 'Existen roles no permitidos; no se aplicó la migración';
    END IF;
END
$$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_usuarios_run
    ON public.usuarios (run);

CREATE UNIQUE INDEX IF NOT EXISTS uq_usuarios_correo_normalizado
    ON public.usuarios ((LOWER(BTRIM(correo))));

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'ck_roles_nombre_permitido'
          AND conrelid = 'public.roles'::regclass
    ) THEN
        ALTER TABLE public.roles
            ADD CONSTRAINT ck_roles_nombre_permitido
            CHECK (
                nombre IN (
                    'ESTUDIANTE',
                    'PROFESOR',
                    'ADMINISTRADOR'
                )
            );
    END IF;
END
$$;

COMMIT;
