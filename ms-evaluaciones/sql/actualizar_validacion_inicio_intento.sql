-- Actualiza la función adjunta al trigger existente; no crea ni modifica tablas.
-- Ejecutar manualmente en Neon después de revisar el esquema y el entorno.
-- No reactiva usuarios ni modifica filas de usuarios.

BEGIN;

DO $$
BEGIN
    IF to_regclass('public.intentos') IS NULL
       OR to_regclass('public.usuarios') IS NULL
       OR to_regclass('public.roles') IS NULL
       OR to_regprocedure('public.validar_inicio_intento()') IS NULL
       OR NOT EXISTS (
            SELECT 1
            FROM pg_trigger
            WHERE tgrelid = to_regclass('public.intentos')
              AND tgname = 'trg_validar_inicio_intento'
              AND tgfoid = to_regprocedure('public.validar_inicio_intento()')
              AND tgenabled IN ('O', 'A')
              AND NOT tgisinternal
       ) THEN
        RAISE EXCEPTION
            'No se encontró el esquema o el trigger trg_validar_inicio_intento esperado; no se aplicó la actualización';
    END IF;
END
$$;

CREATE OR REPLACE FUNCTION public.validar_inicio_intento()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_rol text;
    v_activo boolean;
BEGIN
    SELECT UPPER(BTRIM(r.nombre)), u.activo
    INTO v_rol, v_activo
    FROM public.usuarios AS u
    LEFT JOIN public.roles AS r ON r.id_rol = u.id_rol
    WHERE u.id_usuario = NEW.id_usuario;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'El usuario no existe'
            USING ERRCODE = 'P0001';
    END IF;

    IF v_activo IS NOT TRUE THEN
        RAISE EXCEPTION 'El usuario no está activo'
            USING ERRCODE = 'P0001';
    END IF;

    IF v_rol IS NULL OR v_rol NOT IN (
        'ESTUDIANTE',
        'PROFESOR',
        'ADMINISTRADOR'
    ) THEN
        RAISE EXCEPTION 'El rol no está autorizado para iniciar evaluaciones'
            USING ERRCODE = 'P0001';
    END IF;

    RETURN NEW;
END;
$$;

COMMIT;
