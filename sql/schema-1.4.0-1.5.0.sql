ALTER TABLE public.tareas
    ADD COLUMN fecha_limite date;
ALTER TABLE public.usuarios
    ADD COLUMN confirmado boolean NOT NULL DEFAULT true;

CREATE TABLE public.verificaciones_cuenta (
    id bigint NOT NULL,
    token character varying(255) NOT NULL,
    usuario_id bigint NOT NULL,
    fecha_expiracion timestamp without time zone NOT NULL,
    usado boolean NOT NULL DEFAULT false
);

ALTER TABLE public.verificaciones_cuenta OWNER TO mads;

CREATE SEQUENCE public.verificaciones_cuenta_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER TABLE public.verificaciones_cuenta_id_seq OWNER TO mads;
ALTER SEQUENCE public.verificaciones_cuenta_id_seq OWNED BY public.verificaciones_cuenta.id;
ALTER TABLE ONLY public.verificaciones_cuenta ALTER COLUMN id SET DEFAULT nextval('public.verificaciones_cuenta_id_seq'::regclass);

ALTER TABLE ONLY public.verificaciones_cuenta
    ADD CONSTRAINT verificaciones_cuenta_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.verificaciones_cuenta
    ADD CONSTRAINT verificaciones_cuenta_token_uk UNIQUE (token);

ALTER TABLE ONLY public.verificaciones_cuenta
    ADD CONSTRAINT verificaciones_cuenta_usuario_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);
