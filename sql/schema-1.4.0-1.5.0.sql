-- Esquema de datos para la versión 1.5.0
-- Añade la referencia al usuario que asignó la tarea.

ALTER TABLE public.tareas
    ADD COLUMN IF NOT EXISTS asignada_por_id bigint;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.table_constraints
        WHERE table_schema = 'public'
          AND table_name = 'tareas'
          AND constraint_name = 'fk_tareas_asignada_por'
    ) THEN
        ALTER TABLE public.tareas
            ADD CONSTRAINT fk_tareas_asignada_por
            FOREIGN KEY (asignada_por_id) REFERENCES public.usuarios(id);
    END IF;
END $$;
