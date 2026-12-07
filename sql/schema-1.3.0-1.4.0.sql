ALTER TABLE public.usuarios
    ADD COLUMN imagen character varying(255);

ALTER TABLE public.equipos
    ADD COLUMN imagen character varying(255);
ALTER TABLE public.tareas
ADD COLUMN estado character varying(20) NOT NULL DEFAULT 'TODO';

ALTER TABLE public.tareas
ADD COLUMN IF NOT EXISTS color character varying(20);

ALTER TABLE public.equipos
ADD COLUMN IF NOT EXISTS creador_id bigint;

ALTER TABLE public.equipos
DROP CONSTRAINT IF EXISTS fk_equipos_creador;

ALTER TABLE public.equipos
ADD CONSTRAINT fk_equipos_creador
FOREIGN KEY (creador_id) REFERENCES public.usuarios(id);
