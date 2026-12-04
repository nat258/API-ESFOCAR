-- Actualiza la función adjunta al trigger existente; no crea ni modifica tablas.
-- Ejecutar manualmente en Neon después de revisar el esquema y el entorno.
-- No reactiva usuarios ni modifica filas de usuarios.

CREATE OR REPLACE FUNCTION public.validar_inicio_intento()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_rol text;
    v_activo boolean;
BEGIN
    SELECT UPPER(BTRIM(rol::text)), activo
    INTO v_rol, v_activo
    FROM public.usuarios
    WHERE id_usuario = NEW.id_usuario;

    IF v_activo IS DISTINCT FROM TRUE THEN
        RAISE EXCEPTION USING
            ERRCODE = 'P0001',
            MESSAGE = 'El usuario no se encuentra activo para realizar evaluaciones';
    END IF;

    IF v_rol IS NULL OR v_rol NOT IN ('ESTUDIANTE', 'ADMINISTRADOR') THEN
        RAISE EXCEPTION USING
            ERRCODE = 'P0001',
            MESSAGE = 'El rol del usuario no está autorizado para realizar evaluaciones';
    END IF;

    RETURN NEW;
END;
$$;
