--
-- PostgreSQL database dump
--

\restrict X0sdt3MUDO2yzlnE6zGKiUR3xWSOaLJUe5rei52wyqdHC5ottodzGw9FBVGMu1Z

-- Dumped from database version 13.23 (Debian 13.23-1.pgdg13+1)
-- Dumped by pg_dump version 13.23 (Debian 13.23-1.pgdg13+1)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: categorias; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.categorias (
    id bigint NOT NULL,
    color character varying(20) NOT NULL,
    nombre character varying(255) NOT NULL,
    usuario_id bigint NOT NULL
);


ALTER TABLE public.categorias OWNER TO mads;

--
-- Name: categorias_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.categorias_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.categorias_id_seq OWNER TO mads;

--
-- Name: categorias_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.categorias_id_seq OWNED BY public.categorias.id;


--
-- Name: comentarios; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.comentarios (
    id bigint NOT NULL,
    texto character varying(500) NOT NULL,
    fecha_creacion timestamp without time zone NOT NULL,
    tarea_id bigint NOT NULL,
    usuario_id bigint NOT NULL
);


ALTER TABLE public.comentarios OWNER TO mads;

--
-- Name: comentarios_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.comentarios_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.comentarios_id_seq OWNER TO mads;

--
-- Name: comentarios_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.comentarios_id_seq OWNED BY public.comentarios.id;


--
-- Name: configuraciones_pomodoro; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.configuraciones_pomodoro (
    id bigint NOT NULL,
    usuario_id bigint NOT NULL,
    minutos_trabajo integer NOT NULL,
    minutos_descanso integer NOT NULL,
    minutos_descanso_largo integer NOT NULL,
    pomodoros_hasta_descanso_largo integer NOT NULL
);


ALTER TABLE public.configuraciones_pomodoro OWNER TO mads;

--
-- Name: configuraciones_pomodoro_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.configuraciones_pomodoro_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.configuraciones_pomodoro_id_seq OWNER TO mads;

--
-- Name: configuraciones_pomodoro_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.configuraciones_pomodoro_id_seq OWNED BY public.configuraciones_pomodoro.id;


--
-- Name: cuentas_externas; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.cuentas_externas (
    id bigint NOT NULL,
    email character varying(255),
    provider character varying(255) NOT NULL,
    provider_user_id character varying(255) NOT NULL,
    usuario_id bigint NOT NULL
);


ALTER TABLE public.cuentas_externas OWNER TO mads;

--
-- Name: cuentas_externas_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.cuentas_externas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.cuentas_externas_id_seq OWNER TO mads;

--
-- Name: cuentas_externas_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.cuentas_externas_id_seq OWNED BY public.cuentas_externas.id;


--
-- Name: equipo_usuario; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.equipo_usuario (
    fk_equipo bigint NOT NULL,
    fk_usuario bigint NOT NULL,
    id bigint NOT NULL,
    rol character varying(20) DEFAULT 'MIEMBRO'::character varying NOT NULL
);


ALTER TABLE public.equipo_usuario OWNER TO mads;

--
-- Name: equipo_usuario_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.equipo_usuario_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.equipo_usuario_id_seq OWNER TO mads;

--
-- Name: equipo_usuario_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.equipo_usuario_id_seq OWNED BY public.equipo_usuario.id;


--
-- Name: equipos; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.equipos (
    id bigint NOT NULL,
    nombre character varying(255) NOT NULL,
    imagen character varying(255),
    creador_id bigint
);


ALTER TABLE public.equipos OWNER TO mads;

--
-- Name: equipos_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.equipos_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.equipos_id_seq OWNER TO mads;

--
-- Name: equipos_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.equipos_id_seq OWNED BY public.equipos.id;


--
-- Name: historial; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.historial (
    id bigint NOT NULL,
    tipo character varying(30) NOT NULL,
    descripcion character varying(500) NOT NULL,
    fecha timestamp without time zone NOT NULL,
    tarea_id bigint NOT NULL
);


ALTER TABLE public.historial OWNER TO mads;

--
-- Name: historial_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.historial_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.historial_id_seq OWNER TO mads;

--
-- Name: historial_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.historial_id_seq OWNED BY public.historial.id;


--
-- Name: proyectos; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.proyectos (
    id bigint NOT NULL,
    nombre character varying(255) NOT NULL
);


ALTER TABLE public.proyectos OWNER TO mads;

--
-- Name: proyectos_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.proyectos_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.proyectos_id_seq OWNER TO mads;

--
-- Name: proyectos_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.proyectos_id_seq OWNED BY public.proyectos.id;


--
-- Name: sesiones_trabajo; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.sesiones_trabajo (
    id bigint NOT NULL,
    tarea_id bigint NOT NULL,
    usuario_id bigint NOT NULL,
    inicio timestamp without time zone NOT NULL,
    fin timestamp without time zone NOT NULL,
    duracion_minutos integer NOT NULL,
    tipo character varying(20) NOT NULL
);


ALTER TABLE public.sesiones_trabajo OWNER TO mads;

--
-- Name: sesiones_trabajo_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.sesiones_trabajo_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.sesiones_trabajo_id_seq OWNER TO mads;

--
-- Name: sesiones_trabajo_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.sesiones_trabajo_id_seq OWNED BY public.sesiones_trabajo.id;


--
-- Name: subtareas; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.subtareas (
    id bigint NOT NULL,
    completada boolean NOT NULL,
    titulo character varying(255) NOT NULL,
    tarea_id bigint NOT NULL
);


ALTER TABLE public.subtareas OWNER TO mads;

--
-- Name: subtareas_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.subtareas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.subtareas_id_seq OWNER TO mads;

--
-- Name: subtareas_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.subtareas_id_seq OWNED BY public.subtareas.id;


--
-- Name: tareas; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.tareas (
    id bigint NOT NULL,
    titulo character varying(255) NOT NULL,
    usuario_id bigint,
    prioridad integer,
    estado character varying(20) DEFAULT 'TODO'::character varying NOT NULL,
    color character varying(20),
    proyecto_id bigint,
    archivada boolean DEFAULT false NOT NULL,
    fecha_limite timestamp without time zone,
    fecha_creacion timestamp without time zone DEFAULT now() NOT NULL,
    fecha_ultima_modificacion timestamp without time zone DEFAULT now() NOT NULL,
    asignada_por_id bigint,
    duracion_minutos integer,
    destacada boolean DEFAULT false NOT NULL,
    fecha_planificada timestamp without time zone,
    categoria_id bigint,
    equipo_id bigint
);


ALTER TABLE public.tareas OWNER TO mads;

--
-- Name: tareas_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.tareas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.tareas_id_seq OWNER TO mads;

--
-- Name: tareas_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.tareas_id_seq OWNED BY public.tareas.id;


--
-- Name: usuarios; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.usuarios (
    id bigint NOT NULL,
    administrador boolean NOT NULL,
    bloqueado boolean NOT NULL,
    email character varying(255) NOT NULL,
    fecha_nacimiento date,
    nombre character varying(255),
    password character varying(255),
    imagen character varying(255),
    confirmado boolean DEFAULT true NOT NULL,
    hora_fin_jornada time without time zone,
    hora_inicio_jornada time without time zone
);


ALTER TABLE public.usuarios OWNER TO mads;

--
-- Name: usuarios_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.usuarios_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.usuarios_id_seq OWNER TO mads;

--
-- Name: usuarios_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.usuarios_id_seq OWNED BY public.usuarios.id;


--
-- Name: verificaciones_cuenta; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.verificaciones_cuenta (
    id bigint NOT NULL,
    token character varying(255) NOT NULL,
    usuario_id bigint NOT NULL,
    fecha_expiracion timestamp without time zone NOT NULL,
    usado boolean DEFAULT false NOT NULL
);


ALTER TABLE public.verificaciones_cuenta OWNER TO mads;

--
-- Name: verificaciones_cuenta_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.verificaciones_cuenta_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.verificaciones_cuenta_id_seq OWNER TO mads;

--
-- Name: verificaciones_cuenta_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.verificaciones_cuenta_id_seq OWNED BY public.verificaciones_cuenta.id;


--
-- Name: categorias id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.categorias ALTER COLUMN id SET DEFAULT nextval('public.categorias_id_seq'::regclass);


--
-- Name: comentarios id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.comentarios ALTER COLUMN id SET DEFAULT nextval('public.comentarios_id_seq'::regclass);


--
-- Name: configuraciones_pomodoro id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.configuraciones_pomodoro ALTER COLUMN id SET DEFAULT nextval('public.configuraciones_pomodoro_id_seq'::regclass);


--
-- Name: cuentas_externas id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.cuentas_externas ALTER COLUMN id SET DEFAULT nextval('public.cuentas_externas_id_seq'::regclass);


--
-- Name: equipo_usuario id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_usuario ALTER COLUMN id SET DEFAULT nextval('public.equipo_usuario_id_seq'::regclass);


--
-- Name: equipos id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipos ALTER COLUMN id SET DEFAULT nextval('public.equipos_id_seq'::regclass);


--
-- Name: historial id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.historial ALTER COLUMN id SET DEFAULT nextval('public.historial_id_seq'::regclass);


--
-- Name: proyectos id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.proyectos ALTER COLUMN id SET DEFAULT nextval('public.proyectos_id_seq'::regclass);


--
-- Name: sesiones_trabajo id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.sesiones_trabajo ALTER COLUMN id SET DEFAULT nextval('public.sesiones_trabajo_id_seq'::regclass);


--
-- Name: subtareas id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.subtareas ALTER COLUMN id SET DEFAULT nextval('public.subtareas_id_seq'::regclass);


--
-- Name: tareas id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas ALTER COLUMN id SET DEFAULT nextval('public.tareas_id_seq'::regclass);


--
-- Name: usuarios id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.usuarios ALTER COLUMN id SET DEFAULT nextval('public.usuarios_id_seq'::regclass);


--
-- Name: verificaciones_cuenta id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.verificaciones_cuenta ALTER COLUMN id SET DEFAULT nextval('public.verificaciones_cuenta_id_seq'::regclass);


--
-- Name: categorias categorias_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.categorias
    ADD CONSTRAINT categorias_pkey PRIMARY KEY (id);


--
-- Name: comentarios comentarios_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.comentarios
    ADD CONSTRAINT comentarios_pkey PRIMARY KEY (id);


--
-- Name: configuraciones_pomodoro configuraciones_pomodoro_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.configuraciones_pomodoro
    ADD CONSTRAINT configuraciones_pomodoro_pkey PRIMARY KEY (id);


--
-- Name: configuraciones_pomodoro configuraciones_pomodoro_usuario_id_key; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.configuraciones_pomodoro
    ADD CONSTRAINT configuraciones_pomodoro_usuario_id_key UNIQUE (usuario_id);


--
-- Name: cuentas_externas cuentas_externas_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.cuentas_externas
    ADD CONSTRAINT cuentas_externas_pkey PRIMARY KEY (id);


--
-- Name: equipo_usuario equipo_usuario_equipo_usuario_uk; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_usuario
    ADD CONSTRAINT equipo_usuario_equipo_usuario_uk UNIQUE (fk_equipo, fk_usuario);


--
-- Name: equipo_usuario equipo_usuario_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_usuario
    ADD CONSTRAINT equipo_usuario_pkey PRIMARY KEY (id);


--
-- Name: equipos equipos_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipos
    ADD CONSTRAINT equipos_pkey PRIMARY KEY (id);


--
-- Name: historial historial_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.historial
    ADD CONSTRAINT historial_pkey PRIMARY KEY (id);


--
-- Name: proyectos proyectos_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.proyectos
    ADD CONSTRAINT proyectos_pkey PRIMARY KEY (id);


--
-- Name: sesiones_trabajo sesiones_trabajo_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.sesiones_trabajo
    ADD CONSTRAINT sesiones_trabajo_pkey PRIMARY KEY (id);


--
-- Name: subtareas subtareas_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.subtareas
    ADD CONSTRAINT subtareas_pkey PRIMARY KEY (id);


--
-- Name: tareas tareas_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT tareas_pkey PRIMARY KEY (id);


--
-- Name: cuentas_externas uk_cuenta_externa_provider_user; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.cuentas_externas
    ADD CONSTRAINT uk_cuenta_externa_provider_user UNIQUE (provider, provider_user_id);


--
-- Name: cuentas_externas uk_cuenta_externa_usuario_provider; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.cuentas_externas
    ADD CONSTRAINT uk_cuenta_externa_usuario_provider UNIQUE (usuario_id, provider);


--
-- Name: usuarios usuarios_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.usuarios
    ADD CONSTRAINT usuarios_pkey PRIMARY KEY (id);


--
-- Name: verificaciones_cuenta verificaciones_cuenta_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.verificaciones_cuenta
    ADD CONSTRAINT verificaciones_cuenta_pkey PRIMARY KEY (id);


--
-- Name: verificaciones_cuenta verificaciones_cuenta_token_uk; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.verificaciones_cuenta
    ADD CONSTRAINT verificaciones_cuenta_token_uk UNIQUE (token);


--
-- Name: sesiones_trabajo_tarea_idx; Type: INDEX; Schema: public; Owner: mads
--

CREATE INDEX sesiones_trabajo_tarea_idx ON public.sesiones_trabajo USING btree (tarea_id);


--
-- Name: sesiones_trabajo_usuario_inicio_idx; Type: INDEX; Schema: public; Owner: mads
--

CREATE INDEX sesiones_trabajo_usuario_inicio_idx ON public.sesiones_trabajo USING btree (usuario_id, inicio);


--
-- Name: tareas_equipo_idx; Type: INDEX; Schema: public; Owner: mads
--

CREATE INDEX tareas_equipo_idx ON public.tareas USING btree (equipo_id);


--
-- Name: comentarios comentarios_tarea_fkey; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.comentarios
    ADD CONSTRAINT comentarios_tarea_fkey FOREIGN KEY (tarea_id) REFERENCES public.tareas(id) ON DELETE CASCADE;


--
-- Name: comentarios comentarios_usuario_fkey; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.comentarios
    ADD CONSTRAINT comentarios_usuario_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: configuraciones_pomodoro configuraciones_pomodoro_usuario_fkey; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.configuraciones_pomodoro
    ADD CONSTRAINT configuraciones_pomodoro_usuario_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id) ON DELETE CASCADE;


--
-- Name: cuentas_externas fk4xh52two6oa4sko21q237xryj; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.cuentas_externas
    ADD CONSTRAINT fk4xh52two6oa4sko21q237xryj FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: categorias fk7lnxm7e5lqkbw5qe0fy2pntl9; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.categorias
    ADD CONSTRAINT fk7lnxm7e5lqkbw5qe0fy2pntl9 FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: equipos fk_equipos_creador; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipos
    ADD CONSTRAINT fk_equipos_creador FOREIGN KEY (creador_id) REFERENCES public.usuarios(id);


--
-- Name: tareas fk_tareas_asignada_por; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT fk_tareas_asignada_por FOREIGN KEY (asignada_por_id) REFERENCES public.usuarios(id);


--
-- Name: tareas fkdmoaxl7yv4q6vkc9h32wvbddr; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT fkdmoaxl7yv4q6vkc9h32wvbddr FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: tareas fkft65ny3hi8vlpmybmhpndas8d; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT fkft65ny3hi8vlpmybmhpndas8d FOREIGN KEY (proyecto_id) REFERENCES public.proyectos(id);


--
-- Name: equipo_usuario fkk4y9gec15ccnirp3r7w29o66p; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_usuario
    ADD CONSTRAINT fkk4y9gec15ccnirp3r7w29o66p FOREIGN KEY (fk_equipo) REFERENCES public.equipos(id);


--
-- Name: subtareas fklcwneak7ckdpnub8lgxv2ehk7; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.subtareas
    ADD CONSTRAINT fklcwneak7ckdpnub8lgxv2ehk7 FOREIGN KEY (tarea_id) REFERENCES public.tareas(id);


--
-- Name: tareas fkljoqeqq09ndm6mo7m80ykfi85; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT fkljoqeqq09ndm6mo7m80ykfi85 FOREIGN KEY (categoria_id) REFERENCES public.categorias(id);


--
-- Name: equipo_usuario fksabsvjgvfuen6hmyg7gn7oq4v; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_usuario
    ADD CONSTRAINT fksabsvjgvfuen6hmyg7gn7oq4v FOREIGN KEY (fk_usuario) REFERENCES public.usuarios(id);


--
-- Name: historial historial_tarea_fkey; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.historial
    ADD CONSTRAINT historial_tarea_fkey FOREIGN KEY (tarea_id) REFERENCES public.tareas(id) ON DELETE CASCADE;


--
-- Name: sesiones_trabajo sesiones_trabajo_tarea_fkey; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.sesiones_trabajo
    ADD CONSTRAINT sesiones_trabajo_tarea_fkey FOREIGN KEY (tarea_id) REFERENCES public.tareas(id) ON DELETE CASCADE;


--
-- Name: sesiones_trabajo sesiones_trabajo_usuario_fkey; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.sesiones_trabajo
    ADD CONSTRAINT sesiones_trabajo_usuario_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id) ON DELETE CASCADE;


--
-- Name: tareas tareas_equipo_fkey; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT tareas_equipo_fkey FOREIGN KEY (equipo_id) REFERENCES public.equipos(id) ON DELETE SET NULL;


--
-- Name: verificaciones_cuenta verificaciones_cuenta_usuario_fkey; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.verificaciones_cuenta
    ADD CONSTRAINT verificaciones_cuenta_usuario_fkey FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- PostgreSQL database dump complete
--

\unrestrict X0sdt3MUDO2yzlnE6zGKiUR3xWSOaLJUe5rei52wyqdHC5ottodzGw9FBVGMu1Z

