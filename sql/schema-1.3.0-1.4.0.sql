ALTER TABLE public.tareas
ADD COLUMN estado character varying(20) NOT NULL DEFAULT 'TODO';
