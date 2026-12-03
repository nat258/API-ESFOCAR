-- Consultas de solo lectura para revisar el esquema real antes de ejecutar la migración.

SELECT
    table_schema,
    table_name,
    column_name,
    data_type,
    is_nullable,
    column_default
FROM information_schema.columns
WHERE table_schema = 'public'
  AND table_name IN (
      'ensayos',
      'ensayo_preguntas',
      'intentos',
      'respuestas',
      'preguntas',
      'alternativas',
      'categorias'
  )
ORDER BY table_name, ordinal_position;

SELECT
    tc.table_name,
    tc.constraint_name,
    tc.constraint_type,
    kcu.column_name,
    kcu.ordinal_position,
    cc.check_clause
FROM information_schema.table_constraints tc
LEFT JOIN information_schema.key_column_usage kcu
  ON kcu.constraint_schema = tc.constraint_schema
 AND kcu.constraint_name = tc.constraint_name
 AND kcu.table_name = tc.table_name
LEFT JOIN information_schema.check_constraints cc
  ON cc.constraint_schema = tc.constraint_schema
 AND cc.constraint_name = tc.constraint_name
WHERE tc.table_schema = 'public'
  AND tc.table_name IN (
      'ensayos',
      'ensayo_preguntas',
      'intentos',
      'respuestas'
  )
ORDER BY tc.table_name, tc.constraint_type, tc.constraint_name, kcu.ordinal_position;

SELECT
    schemaname,
    viewname,
    definition
FROM pg_views
WHERE schemaname = 'public'
  AND viewname IN (
      'vw_resultados_ensayos',
      'vw_progreso_estudiantes',
      'vw_evolucion_academica',
      'vw_rendimiento_categorias'
  )
ORDER BY viewname;
