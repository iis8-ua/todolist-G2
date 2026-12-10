--
-- PostgreSQL database dump
-- Actualizacion de esquema 1.3.0 -> 1.4.0
-- Categorias personalizadas por usuario para tareas
--

CREATE TABLE public.categorias (
    id bigint NOT NULL,
    nombre character varying(255) NOT NULL,
    color character varying(20) NOT NULL,
    usuario_id bigint NOT NULL
);

ALTER TABLE public.categorias OWNER TO mads;

CREATE SEQUENCE public.categorias_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER TABLE public.categorias_id_seq OWNER TO mads;
ALTER SEQUENCE public.categorias_id_seq OWNED BY public.categorias.id;
ALTER TABLE ONLY public.categorias ALTER COLUMN id SET DEFAULT nextval('public.categorias_id_seq'::regclass);

ALTER TABLE ONLY public.categorias
    ADD CONSTRAINT categorias_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.categorias
    ADD CONSTRAINT categorias_usuario_nombre_unique UNIQUE (usuario_id, nombre);

ALTER TABLE ONLY public.categorias
    ADD CONSTRAINT categorias_usuario_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id) ON DELETE CASCADE;

ALTER TABLE public.tareas
    ADD COLUMN IF NOT EXISTS categoria_id bigint;

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT tareas_categoria_fkey FOREIGN KEY (categoria_id) REFERENCES public.categorias(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS categorias_usuario_idx ON public.categorias (usuario_id);
CREATE INDEX IF NOT EXISTS tareas_categoria_idx ON public.tareas (categoria_id);
