--
-- PostgreSQL database dump
--

\restrict RiDbNQgDcnHzZvcrOs4D5x8aC2RQxrorJrYgp7ioQyNAPdmx5fLm4jNMUYBWYXX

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
-- Data for Name: categorias; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.categorias (id, color, nombre, usuario_id) FROM stdin;
1	#FFB74D	Universidad	5
\.


--
-- Data for Name: comentarios; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.comentarios (id, texto, fecha_creacion, tarea_id, usuario_id) FROM stdin;
3	Importante preparar la release antes junto con la imagen docker	2026-12-08 17:26:12.205	13	7
4	También acabar la documentación del proyecto antes de entregar	2026-12-08 17:26:27.96	13	7
\.


--
-- Data for Name: configuraciones_pomodoro; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.configuraciones_pomodoro (id, usuario_id, minutos_trabajo, minutos_descanso, minutos_descanso_largo, pomodoros_hasta_descanso_largo) FROM stdin;
1	5	1	1	2	2
\.


--
-- Data for Name: cuentas_externas; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.cuentas_externas (id, email, provider, provider_user_id, usuario_id) FROM stdin;
\.


--
-- Data for Name: equipo_usuario; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.equipo_usuario (fk_equipo, fk_usuario, id, rol) FROM stdin;
1	3	1	MIEMBRO
2	2	2	MIEMBRO
3	2	3	MIEMBRO
4	5	4	MIEMBRO
4	6	5	MIEMBRO
5	5	6	MIEMBRO
6	7	7	ADMIN
\.


--
-- Data for Name: equipos; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.equipos (id, nombre, imagen, creador_id) FROM stdin;
1	Equipo1	\N	\N
2	Equipo2	\N	\N
3	Equipo3	\N	\N
4	Proyecto P1	\N	\N
5	Proyecto P2	\N	\N
6	MADS	\N	7
\.


--
-- Data for Name: historial; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.historial (id, tipo, descripcion, fecha, tarea_id) FROM stdin;
10	CREACION	Tarea creada	2026-12-08 17:15:58.897	13
11	PRIORIDAD	Prioridad: Sin prioridad → ALTO	2026-12-08 17:16:12.8	13
12	ESTADO	Estado: TODO → IN_PROGRESS	2026-12-08 17:16:12.801	13
13	FECHA_LIMITE	Fecha límite: 09/12/2026 10:30 → 09/12/2026 10:30	2026-12-08 17:16:12.803	13
14	CREACION	Tarea creada	2026-12-08 17:16:48.685	14
15	PROYECTO	Proyecto: Sin proyecto → 'MADS'	2026-12-08 17:17:08.315	13
16	PROYECTO	Proyecto: Sin proyecto → 'MADS'	2026-12-08 17:17:25.563	14
17	PRIORIDAD	Prioridad: Sin prioridad → MEDIO	2026-12-08 17:17:54.987	14
18	FECHA_LIMITE	Fecha límite: 09/12/2026 18:00 → 09/12/2026 18:00	2026-12-08 17:17:54.99	14
19	CREACION	Tarea creada	2026-12-08 17:18:21.261	15
20	PROYECTO	Proyecto: Sin proyecto → 'Equipi'	2026-12-08 17:18:30.036	15
21	PROYECTO	Proyecto: 'Equipi' → 'Equipo'	2026-12-08 17:18:39.452	15
22	CREACION	Tarea creada	2026-12-08 17:19:07.778	16
23	PRIORIDAD	Prioridad: Sin prioridad → BAJO	2026-12-08 17:19:32.414	15
24	FECHA_LIMITE	Fecha límite: 09/12/2026 17:15 → 09/12/2026 17:15	2026-12-08 17:19:32.416	15
25	PRIORIDAD	Prioridad: Sin prioridad → BAJO	2026-12-08 17:19:47.416	16
26	FECHA_LIMITE	Fecha límite: 11/12/2026 17:20 → 11/12/2026 17:20	2026-12-08 17:19:47.417	16
27	PRIORIDAD	Prioridad: BAJO → ALTO	2026-12-08 17:19:57.427	15
28	FECHA_LIMITE	Fecha límite: 09/12/2026 17:15 → 09/12/2026 17:15	2026-12-08 17:19:57.429	15
29	CREACION	Tarea creada	2026-12-08 17:20:27.198	17
30	PROYECTO	Proyecto: Sin proyecto → 'Personal'	2026-12-08 17:20:35.572	17
31	PROYECTO	Proyecto: Sin proyecto → 'MADS'	2026-12-08 17:20:44.804	16
32	PRIORIDAD	Prioridad: Sin prioridad → CRITICO	2026-12-08 17:20:54.567	17
33	FECHA_LIMITE	Fecha límite: 17/12/2026 15:20 → 17/12/2026 15:20	2026-12-08 17:20:54.569	17
34	CREACION	Tarea creada	2026-12-08 17:21:22.155	18
35	PROYECTO	Proyecto: Sin proyecto → 'MADS'	2026-12-08 17:21:29.72	18
36	PRIORIDAD	Prioridad: Sin prioridad → MEDIO	2026-12-08 17:21:47.354	18
37	FECHA_LIMITE	Fecha límite: 10/12/2026 19:25 → 10/12/2026 19:25	2026-12-08 17:21:47.357	18
38	FECHA_LIMITE	Fecha límite: 10/12/2026 19:25 → 08/12/2026 23:59	2026-12-08 17:24:45.276	18
40	FECHA_LIMITE	Fecha límite: 16/12/2026 12:00 → 16/12/2026 12:00	2026-12-08 21:09:13.099	8
41	DURACION	Duración: Sin duración → 1 h 30 min	2026-12-08 21:09:13.15	8
42	ESTADO	Estado: TODO → IN_PROGRESS	2026-12-09 12:41:07.492	8
43	ESTADO	Estado: IN_PROGRESS → DONE	2026-12-09 12:43:07.512	8
44	ESTADO	Estado: DONE → TODO	2026-12-09 12:44:31.136	8
45	ESTADO	Estado: TODO → IN_PROGRESS	2026-12-09 13:02:36.192	8
46	ESTADO	Estado: IN_PROGRESS → TODO	2026-12-09 15:25:17.748	8
47	ESTADO	Estado: TODO → IN_PROGRESS	2026-12-09 15:27:47.311	8
48	ESTADO	Estado: IN_PROGRESS → DONE	2026-12-09 15:28:04.404	8
49	ESTADO	Estado: DONE → TODO	2026-12-10 10:19:18.625	8
50	ESTADO	Estado: TODO → IN_PROGRESS	2026-12-10 10:19:46.21	8
51	ESTADO	Estado: IN_PROGRESS → DONE	2026-12-10 10:23:21.801	8
52	ESTADO	Estado: DONE → TODO	2026-12-10 10:23:25.975	8
53	ESTADO	Estado: TODO → IN_PROGRESS	2026-12-10 15:56:31.058	9
54	ESTADO	Estado: TODO → IN_PROGRESS	2026-12-10 15:56:47.997	8
55	ESTADO	Estado: IN_PROGRESS → TODO	2026-12-10 15:57:01.001	8
56	ESTADO	Estado: IN_PROGRESS → TODO	2026-12-10 15:57:03.425	9
57	ESTADO	Estado: TODO → IN_PROGRESS	2026-12-10 16:14:21.516	8
58	ESTADO	Estado: IN_PROGRESS → DONE	2026-12-10 16:17:51.512	8
59	ESTADO	Estado: DONE → TODO	2026-12-10 16:17:57.496	8
63	DURACION	Duración: Sin duración → 1 h 30 min	2026-12-10 17:10:30.64	9
67	CREACION	Tarea creada	2026-12-10 17:30:58.34	24
68	CREACION	Tarea creada	2026-12-10 17:31:21.101	25
69	CREACION	Tarea creada	2026-12-10 17:31:29.281	26
70	CREACION	Tarea creada	2026-12-10 17:31:41.505	27
71	CREACION	Tarea creada	2026-12-10 17:31:52.274	28
72	CREACION	Tarea creada	2026-12-10 17:32:02.434	29
73	CREACION	Tarea creada	2026-12-10 17:32:14.691	30
74	DURACION	Duración: Sin duración → 1 h	2026-12-10 17:32:25.651	30
75	CREACION	Tarea creada	2026-12-10 17:32:40.127	31
76	ESTADO	Estado: TODO → DONE	2026-12-10 17:35:12.639	30
77	ESTADO	Estado: DONE → TODO	2026-12-10 17:35:25	30
78	DURACION	Duración: Sin duración → 30 min	2026-12-10 17:47:34.064	26
79	CREACION	Tarea creada	2026-12-11 14:32:35.074	32
80	CREACION	Tarea creada	2026-12-11 14:33:26.047	33
81	CREACION	Tarea creada	2026-12-11 14:33:47.301	34
82	CREACION	Tarea creada	2026-12-11 14:33:56.496	35
83	ESTADO	Estado: TODO → IN_PROGRESS	2026-12-11 16:13:02.62	24
84	FECHA_LIMITE	Fecha límite: 16/12/2026 12:00 → 16/12/2026 12:00	2026-12-11 16:19:55.017	8
85	COLOR	Color: Sin color → NARANJA	2026-12-11 16:20:02.409	8
86	FECHA_LIMITE	Fecha límite: 16/12/2026 12:00 → 16/12/2026 12:00	2026-12-11 16:20:02.41	8
87	ESTADO	Estado: TODO → IN_PROGRESS	2026-12-11 16:24:08.049	8
\.


--
-- Data for Name: proyectos; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.proyectos (id, nombre) FROM stdin;
1	MADS
2	Equipi
3	Equipo
4	Personal
\.


--
-- Data for Name: sesiones_trabajo; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.sesiones_trabajo (id, tarea_id, usuario_id, inicio, fin, duracion_minutos, tipo) FROM stdin;
2	8	5	2026-12-09 12:05:00	2026-12-09 12:06:00	1	TIEMPO_ESTIMADO
4	8	5	2026-12-09 12:42:00	2026-12-09 12:43:00	1	TIEMPO_ESTIMADO
5	8	5	2026-12-09 15:27:00	2026-12-09 15:28:00	1	TIEMPO_ESTIMADO
6	8	5	2026-12-10 10:23:00	2026-12-10 10:23:00	1	TIEMPO_ESTIMADO
7	8	5	2026-12-10 16:14:00	2026-12-10 16:15:00	1	POMODORO
8	8	5	2026-12-10 16:16:00	2026-12-10 16:17:00	1	POMODORO
\.


--
-- Data for Name: subtareas; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.subtareas (id, completada, titulo, tarea_id) FROM stdin;
\.


--
-- Data for Name: tareas; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.tareas (id, titulo, usuario_id, prioridad, estado, color, proyecto_id, archivada, fecha_limite, fecha_creacion, fecha_ultima_modificacion, asignada_por_id, duracion_minutos, destacada, fecha_planificada, categoria_id, equipo_id) FROM stdin;
1	Tarea1	4	\N	TODO	\N	\N	f	\N	2026-12-08 09:42:34.94769	2026-12-08 09:42:34.950949	\N	\N	f	\N	\N	\N
2	Tarea2	4	\N	TODO	\N	\N	f	\N	2026-12-08 09:42:34.94769	2026-12-08 09:42:34.950949	\N	\N	f	\N	\N	\N
3	Tarea3	4	\N	TODO	\N	\N	f	\N	2026-12-08 09:42:34.94769	2026-12-08 09:42:34.950949	\N	\N	f	\N	\N	\N
4	Tarea	3	\N	TODO	\N	\N	f	\N	2026-12-08 09:42:34.94769	2026-12-08 09:42:34.950949	\N	\N	f	\N	\N	\N
5	Tarea2	3	\N	TODO	\N	\N	f	\N	2026-12-08 09:42:34.94769	2026-12-08 09:42:34.950949	\N	\N	f	\N	\N	\N
6	Tarea	3	\N	TODO	\N	\N	f	\N	2026-12-08 09:42:34.94769	2026-12-08 09:42:34.950949	\N	\N	f	\N	\N	\N
7	Tarea	2	\N	TODO	\N	\N	f	\N	2026-12-08 09:42:34.94769	2026-12-08 09:42:34.950949	\N	\N	f	\N	\N	\N
13	Preparar entrega MADS	7	2	IN_PROGRESS	AZUL	1	f	2026-12-09 10:30:00	2026-12-08 17:15:58.892	2026-12-08 17:17:08.317	\N	90	f	\N	\N	\N
14	Revisar PR #57	7	1	TODO	VERDE	1	f	2026-12-09 18:00:00	2026-12-08 17:16:48.681	2026-12-08 17:17:54.992	\N	30	f	\N	\N	\N
35	Tarea4	5	\N	TODO	\N	\N	f	\N	2026-12-11 14:33:56.493	2026-12-11 15:51:00.507	\N	60	f	\N	\N	\N
15	Reunión de equipo	7	2	TODO	NARANJA	3	f	2026-12-09 17:15:00	2026-12-08 17:18:21.257	2026-12-08 17:19:57.431	\N	30	f	\N	\N	\N
16	Actualizar documentación	7	0	TODO	MORADO	1	f	2026-12-11 17:20:00	2026-12-08 17:19:07.775	2026-12-08 17:20:44.808	\N	60	f	\N	\N	\N
17	Corregir bug de fechas	7	3	TODO	ROJO	4	f	2026-12-17 15:20:00	2026-12-08 17:20:27.192	2026-12-08 17:20:54.57	\N	30	f	\N	\N	\N
18	Preparar presentación	7	1	TODO	AMARILLO	1	f	2026-12-08 23:59:00	2026-12-08 17:21:22.15	2026-12-08 17:24:45.277	\N	120	f	\N	\N	\N
9	Renovar DNI	5	\N	TODO	\N	\N	f	\N	2026-12-08 09:42:34.94769	2026-12-10 17:30:35.309	\N	90	f	\N	\N	\N
25	Colision A	5	\N	TODO	\N	\N	f	\N	2026-12-10 17:31:21.096	2026-12-10 17:32:59.334	\N	60	f	2026-12-10 18:32:00	\N	\N
27	Hueco	5	\N	TODO	\N	\N	f	\N	2026-12-10 17:31:41.502	2026-12-10 17:33:34.865	\N	30	f	2026-12-10 21:32:00	\N	\N
28	No Cabe	5	\N	TODO	\N	\N	f	\N	2026-12-10 17:31:52.271	2026-12-10 17:33:47.974	\N	1440	f	2026-12-10 18:32:00	\N	\N
29	Sesion	5	\N	TODO	\N	\N	f	\N	2026-12-10 17:32:02.429	2026-12-10 17:34:00.874	\N	1	f	2026-12-10 17:32:00	\N	\N
31	Resumen B	5	\N	TODO	\N	\N	f	\N	2026-12-10 17:32:40.124	2026-12-10 17:34:26.211	\N	30	f	2026-12-10 20:32:00	\N	\N
30	Resumen A	5	\N	TODO	\N	\N	f	\N	2026-12-10 17:32:14.688	2026-12-10 17:35:25.002	\N	60	f	2026-12-10 19:32:00	\N	\N
26	Colision B	5	\N	TODO	\N	\N	f	\N	2026-12-10 17:31:29.269	2026-12-10 17:47:34.066	\N	30	f	2026-12-10 19:02:00	\N	\N
34	Tarea3	5	\N	TODO	\N	\N	f	\N	2026-12-11 14:33:47.293	2026-12-11 15:56:27.751	\N	120	f	2026-12-12 15:00:00	\N	\N
32	Tarea	5	\N	TODO	\N	\N	f	\N	2026-12-11 14:32:35.06	2026-12-11 15:58:05.951	\N	60	f	2026-12-12 13:00:00	\N	\N
33	Tarea2	5	\N	TODO	\N	\N	f	\N	2026-12-11 14:33:26.043	2026-12-11 16:05:50.318	\N	60	f	2026-12-11 16:10:00	\N	\N
24	Vencida	5	\N	IN_PROGRESS	\N	\N	f	\N	2026-12-10 17:30:58.329	2026-12-11 16:13:02.634	\N	30	f	2026-12-10 15:32:00	\N	\N
8	Lavar coche	5	\N	IN_PROGRESS	NARANJA	\N	f	2026-12-16 12:00:00	2026-12-08 09:42:34.94769	2026-12-11 16:24:08.051	\N	90	f	\N	1	\N
\.


--
-- Data for Name: usuarios; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.usuarios (id, administrador, bloqueado, email, fecha_nacimiento, nombre, password, imagen, confirmado, hora_fin_jornada, hora_inicio_jornada) FROM stdin;
1	t	f	admin@ua.es	0005-02-01	Admin	admin	\N	t	\N	\N
2	f	f	user2@ua.es	\N	user2	user2	\N	t	\N	\N
3	f	f	user1@ua.es	\N	User	123	\N	t	\N	\N
4	f	f	user@ua.es	\N	user	123	\N	t	\N	\N
6	f	f	maria@ua	\N	María García	123	\N	t	\N	\N
7	f	f	israelizquierdojr@gmail.com	2005-12-05	Israel Izquierdo	Israel2005	\N	t	\N	\N
8	f	f	iis8@gcloud.ua.es	\N	Israel	Israel	\N	f	\N	\N
5	f	f	user@ua	\N	Usuario Ejemplo	123	\N	t	17:30:00	09:00:00
\.


--
-- Data for Name: verificaciones_cuenta; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.verificaciones_cuenta (id, token, usuario_id, fecha_expiracion, usado) FROM stdin;
1	fca1f623-d0e2-4ff7-a8d7-3f010401a377	7	2026-12-09 17:10:11.021	t
5	1967bb46-a421-470e-90c2-d2b1893769d3	8	2026-12-10 09:10:52.321	f
2	cb908b37-3ae8-4edf-8e0b-a0c863c6418f	8	2026-12-10 09:06:47.598	t
\.


--
-- Name: categorias_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.categorias_id_seq', 1, true);


--
-- Name: comentarios_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.comentarios_id_seq', 4, true);


--
-- Name: configuraciones_pomodoro_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.configuraciones_pomodoro_id_seq', 1, true);


--
-- Name: cuentas_externas_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.cuentas_externas_id_seq', 1, false);


--
-- Name: equipo_usuario_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.equipo_usuario_id_seq', 7, true);


--
-- Name: equipos_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.equipos_id_seq', 6, true);


--
-- Name: historial_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.historial_id_seq', 87, true);


--
-- Name: proyectos_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.proyectos_id_seq', 4, true);


--
-- Name: sesiones_trabajo_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.sesiones_trabajo_id_seq', 9, true);


--
-- Name: subtareas_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.subtareas_id_seq', 1, false);


--
-- Name: tareas_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.tareas_id_seq', 35, true);


--
-- Name: usuarios_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.usuarios_id_seq', 9, true);


--
-- Name: verificaciones_cuenta_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.verificaciones_cuenta_id_seq', 5, true);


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

\unrestrict RiDbNQgDcnHzZvcrOs4D5x8aC2RQxrorJrYgp7ioQyNAPdmx5fLm4jNMUYBWYXX

