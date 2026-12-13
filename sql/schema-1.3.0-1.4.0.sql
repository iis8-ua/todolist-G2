ALTER TABLE public.usuarios
    ADD COLUMN imagen character varying(255);

ALTER TABLE public.usuarios
    ADD COLUMN IF NOT EXISTS confirmado boolean NOT NULL DEFAULT true;

-- Horario configurable del usuario para el planificador
ALTER TABLE public.usuarios
    ADD COLUMN IF NOT EXISTS hora_inicio_jornada time without time zone;

ALTER TABLE public.usuarios
    ADD COLUMN IF NOT EXISTS hora_fin_jornada time without time zone;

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

CREATE TABLE public.comentarios (
    id bigint NOT NULL,
    texto character varying(500) NOT NULL,
    fecha_creacion timestamp without time zone NOT NULL,
    tarea_id bigint NOT NULL,
    usuario_id bigint NOT NULL
);

ALTER TABLE public.comentarios OWNER TO mads;

CREATE SEQUENCE public.comentarios_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER TABLE public.comentarios_id_seq OWNER TO mads;
ALTER SEQUENCE public.comentarios_id_seq OWNED BY public.comentarios.id;
ALTER TABLE ONLY public.comentarios ALTER COLUMN id SET DEFAULT nextval('public.comentarios_id_seq'::regclass);

ALTER TABLE ONLY public.comentarios
    ADD CONSTRAINT comentarios_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.comentarios
    ADD CONSTRAINT comentarios_tarea_fkey FOREIGN KEY (tarea_id) REFERENCES public.tareas(id) ON DELETE CASCADE;

ALTER TABLE ONLY public.comentarios
    ADD CONSTRAINT comentarios_usuario_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);

ALTER TABLE public.tareas
ADD COLUMN IF NOT EXISTS archivada boolean NOT NULL DEFAULT false;

ALTER TABLE public.tareas
ADD COLUMN IF NOT EXISTS fecha_limite timestamp without time zone;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'tareas'
          AND column_name = 'fecha_limite'
          AND data_type = 'date'
    ) THEN
        ALTER TABLE public.tareas
        ALTER COLUMN fecha_limite TYPE timestamp without time zone
        USING fecha_limite::timestamp;
    END IF;
END $$;

ALTER TABLE public.tareas
ADD COLUMN IF NOT EXISTS fecha_creacion timestamp without time zone NOT NULL DEFAULT now();

ALTER TABLE public.tareas
ADD COLUMN IF NOT EXISTS fecha_ultima_modificacion timestamp without time zone NOT NULL DEFAULT now();

CREATE TABLE public.historial (
    id bigint NOT NULL,
    tipo character varying(30) NOT NULL,
    descripcion character varying(500) NOT NULL,
    fecha timestamp without time zone NOT NULL,
    tarea_id bigint NOT NULL
);

ALTER TABLE public.historial OWNER TO mads;

CREATE SEQUENCE public.historial_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER TABLE public.historial_id_seq OWNER TO mads;
ALTER SEQUENCE public.historial_id_seq OWNED BY public.historial.id;
ALTER TABLE ONLY public.historial ALTER COLUMN id SET DEFAULT nextval('public.historial_id_seq'::regclass);

ALTER TABLE ONLY public.historial
    ADD CONSTRAINT historial_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.historial
    ADD CONSTRAINT historial_tarea_fkey FOREIGN KEY (tarea_id) REFERENCES public.tareas(id) ON DELETE CASCADE;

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

ALTER TABLE public.tareas
ADD COLUMN IF NOT EXISTS duracion_minutos integer;

ALTER TABLE public.tareas
ADD COLUMN IF NOT EXISTS destacada boolean NOT NULL DEFAULT false;

ALTER TABLE public.tareas
ADD COLUMN IF NOT EXISTS fecha_planificada timestamp without time zone;

CREATE TABLE IF NOT EXISTS public.sesiones_trabajo (
    id bigserial PRIMARY KEY,
    tarea_id bigint NOT NULL,
    usuario_id bigint NOT NULL,
    inicio timestamp without time zone NOT NULL,
    fin timestamp without time zone NOT NULL,
    duracion_minutos integer NOT NULL,
    tipo character varying(20) NOT NULL,
    CONSTRAINT sesiones_trabajo_tarea_fkey FOREIGN KEY (tarea_id) REFERENCES public.tareas(id) ON DELETE CASCADE,
    CONSTRAINT sesiones_trabajo_usuario_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS sesiones_trabajo_usuario_inicio_idx
    ON public.sesiones_trabajo (usuario_id, inicio);

CREATE INDEX IF NOT EXISTS sesiones_trabajo_tarea_idx
    ON public.sesiones_trabajo (tarea_id);

-- Login social (Google/GitHub): cuentas externas vinculadas

CREATE TABLE IF NOT EXISTS public.cuentas_externas (
    id bigint NOT NULL,
    usuario_id bigint NOT NULL,
    provider character varying(50) NOT NULL,
    provider_user_id character varying(255) NOT NULL,
    email character varying(255)
);

ALTER TABLE public.cuentas_externas OWNER TO mads;

CREATE SEQUENCE IF NOT EXISTS public.cuentas_externas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER TABLE public.cuentas_externas_id_seq OWNER TO mads;
ALTER SEQUENCE public.cuentas_externas_id_seq OWNED BY public.cuentas_externas.id;
ALTER TABLE ONLY public.cuentas_externas ALTER COLUMN id SET DEFAULT nextval('public.cuentas_externas_id_seq'::regclass);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'cuentas_externas_pkey') THEN
        ALTER TABLE ONLY public.cuentas_externas ADD CONSTRAINT cuentas_externas_pkey PRIMARY KEY (id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_cuenta_externa_provider_user') THEN
        ALTER TABLE ONLY public.cuentas_externas ADD CONSTRAINT uk_cuenta_externa_provider_user UNIQUE (provider, provider_user_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_cuenta_externa_usuario_provider') THEN
        ALTER TABLE ONLY public.cuentas_externas ADD CONSTRAINT uk_cuenta_externa_usuario_provider UNIQUE (usuario_id, provider);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'cuentas_externas_usuario_fkey') THEN
        ALTER TABLE ONLY public.cuentas_externas ADD CONSTRAINT cuentas_externas_usuario_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS public.configuraciones_pomodoro (
    id bigserial PRIMARY KEY,
    usuario_id bigint NOT NULL UNIQUE,
    minutos_trabajo integer NOT NULL,
    minutos_descanso integer NOT NULL,
    minutos_descanso_largo integer NOT NULL,
    pomodoros_hasta_descanso_largo integer NOT NULL,
    CONSTRAINT configuraciones_pomodoro_usuario_fkey
        FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id) ON DELETE CASCADE
);

-- Categorias personalizadas por usuario para tareas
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

-- Subtareas para dividir el trabajo en pasos más pequeños
CREATE TABLE public.subtareas (
    id bigint NOT NULL,
    titulo character varying(255) NOT NULL,
    tarea_id bigint NOT NULL,
    completada boolean NOT NULL DEFAULT false
);

ALTER TABLE public.subtareas OWNER TO mads;

CREATE SEQUENCE public.subtareas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER TABLE public.subtareas_id_seq OWNER TO mads;
ALTER SEQUENCE public.subtareas_id_seq OWNED BY public.subtareas.id;
ALTER TABLE ONLY public.subtareas ALTER COLUMN id SET DEFAULT nextval('public.subtareas_id_seq'::regclass);

ALTER TABLE ONLY public.subtareas
    ADD CONSTRAINT subtareas_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.subtareas
    ADD CONSTRAINT subtareas_tarea_fkey FOREIGN KEY (tarea_id) REFERENCES public.tareas(id) ON DELETE CASCADE;

CREATE INDEX IF NOT EXISTS subtareas_tarea_idx ON public.subtareas (tarea_id);

-- Roles de equipo: cada membresía pasa a tener un rol ADMIN/MIEMBRO
ALTER TABLE public.equipo_usuario
ADD COLUMN IF NOT EXISTS id bigserial;

ALTER TABLE public.equipo_usuario
DROP CONSTRAINT IF EXISTS equipo_usuario_pkey;

ALTER TABLE public.equipo_usuario
ADD PRIMARY KEY (id);

ALTER TABLE public.equipo_usuario
DROP CONSTRAINT IF EXISTS equipo_usuario_equipo_usuario_uk;

ALTER TABLE public.equipo_usuario
ADD CONSTRAINT equipo_usuario_equipo_usuario_uk
UNIQUE (fk_equipo, fk_usuario);

ALTER TABLE public.equipo_usuario
ADD COLUMN IF NOT EXISTS rol character varying(20) NOT NULL DEFAULT 'MIEMBRO';

UPDATE public.equipo_usuario eu
SET rol = 'ADMIN'
FROM public.equipos e
WHERE eu.fk_equipo = e.id
  AND eu.fk_usuario = e.creador_id;

-- Proyectos: agrupación de tareas
CREATE TABLE public.proyectos (
    id bigint NOT NULL,
    nombre character varying(255) NOT NULL
);

ALTER TABLE public.proyectos OWNER TO mads;

CREATE SEQUENCE public.proyectos_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.proyectos_id_seq OWNER TO mads;
ALTER SEQUENCE public.proyectos_id_seq OWNED BY public.proyectos.id;
ALTER TABLE ONLY public.proyectos ALTER COLUMN id SET DEFAULT nextval('public.proyectos_id_seq'::regclass);

ALTER TABLE ONLY public.proyectos
    ADD CONSTRAINT proyectos_pkey PRIMARY KEY (id);

ALTER TABLE public.tareas
    ADD COLUMN IF NOT EXISTS proyecto_id bigint;

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT tareas_proyecto_fkey FOREIGN KEY (proyecto_id) REFERENCES public.proyectos(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS tareas_proyecto_idx ON public.tareas (proyecto_id);

-- Tareas de equipo: el equipo es el propietario y el usuario es el responsable actual

ALTER TABLE public.tareas
    ADD COLUMN IF NOT EXISTS equipo_id bigint;

ALTER TABLE public.tareas
    ALTER COLUMN usuario_id DROP NOT NULL;

ALTER TABLE public.tareas
    DROP CONSTRAINT IF EXISTS tareas_equipo_fkey;

ALTER TABLE public.tareas
    ADD CONSTRAINT tareas_equipo_fkey
    FOREIGN KEY (equipo_id) REFERENCES public.equipos(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS tareas_equipo_idx ON public.tareas (equipo_id);

