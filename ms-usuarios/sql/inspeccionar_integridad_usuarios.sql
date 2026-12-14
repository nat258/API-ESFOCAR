-- Consulta de solo lectura. Ejecutar en PostgreSQL antes de aplicar la migración.

SELECT
    tc.table_name,
    tc.constraint_name,
    tc.constraint_type,
    kcu.column_name,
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
  AND tc.table_name IN ('usuarios', 'roles')
ORDER BY tc.table_name, tc.constraint_type, tc.constraint_name;

SELECT
    indexname,
    indexdef
FROM pg_indexes
WHERE schemaname = 'public'
  AND tablename IN ('usuarios', 'roles')
ORDER BY tablename, indexname;

SELECT
    run,
    COUNT(*) AS registros
FROM public.usuarios
GROUP BY run
HAVING COUNT(*) > 1;

SELECT
    LOWER(BTRIM(correo)) AS correo_normalizado,
    COUNT(*) AS registros
FROM public.usuarios
GROUP BY LOWER(BTRIM(correo))
HAVING COUNT(*) > 1;

SELECT
    id_rol,
    nombre
FROM public.roles
WHERE nombre NOT IN (
    'ESTUDIANTE',
    'PROFESOR',
    'ADMINISTRADOR'
);
