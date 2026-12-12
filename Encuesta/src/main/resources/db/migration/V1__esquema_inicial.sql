-- Esquema inicial de encuestas.
-- Decisiones (ver docs/decisiones.md):
--   * envios = el formulario completo de una persona; respuestas = una fila por pregunta respondida.
--   * opciones y reglas de cada pregunta en jsonb (siempre se leen junto con la pregunta).
--   * respuestas con columnas tipadas (opciones_elegidas int[], numero numeric) para que el
--     dashboard futuro pueda agregar en SQL sin parsear texto.
--   * No se guarda nada que identifique a quien responde (ni IP ni user-agent).

CREATE TABLE encuestas (
    id              uuid PRIMARY KEY,
    slug            text        NOT NULL UNIQUE,
    titulo          text        NOT NULL,
    descripcion     text        NOT NULL DEFAULT '',
    estado          text        NOT NULL CHECK (estado IN ('BORRADOR', 'PUBLICADA', 'CERRADA')),
    formato_export  text        NOT NULL DEFAULT 'CODIGO' CHECK (formato_export IN ('CODIGO', 'TEXTO', 'AMBOS')),
    creada_en       timestamptz NOT NULL DEFAULT now(),
    publicada_en    timestamptz,
    creada_por      text
);

CREATE TABLE preguntas (
    id           uuid PRIMARY KEY,
    encuesta_id  uuid    NOT NULL REFERENCES encuestas (id) ON DELETE CASCADE,
    posicion     int     NOT NULL,
    codigo       text    NOT NULL,
    tipo         text    NOT NULL CHECK (tipo IN ('Abierta', 'Cerrada', 'Semi-Cerrada', 'Multiple', 'Semi-Multiple')),
    enunciado    text    NOT NULL,
    -- [{"codigo": 1, "texto": "Masculino", "abreTexto": false}, ...]
    opciones     jsonb   NOT NULL DEFAULT '[]',
    obligatoria  boolean NOT NULL DEFAULT true,
    -- {"formato": "entero", "min": 0, "max": 150, ...}
    reglas       jsonb   NOT NULL DEFAULT '{}',
    -- Diferibles para poder reordenar/reescribir preguntas dentro de una transacción.
    CONSTRAINT preguntas_posicion_unica UNIQUE (encuesta_id, posicion) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT preguntas_codigo_unico UNIQUE (encuesta_id, codigo) DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE envios (
    id               uuid PRIMARY KEY,
    encuesta_id      uuid        NOT NULL REFERENCES encuestas (id) ON DELETE CASCADE,
    enviado_en       timestamptz NOT NULL DEFAULT now(),
    -- UUID generado por el navegador: evita duplicados por doble click o reintentos.
    idempotency_key  uuid        NOT NULL UNIQUE
);

CREATE INDEX envios_por_encuesta ON envios (encuesta_id, enviado_en);

CREATE TABLE respuestas (
    envio_id           uuid NOT NULL REFERENCES envios (id) ON DELETE CASCADE,
    pregunta_id        uuid NOT NULL REFERENCES preguntas (id),
    -- Códigos de las opciones elegidas (vacío en preguntas abiertas).
    opciones_elegidas  int[] NOT NULL DEFAULT '{}',
    -- Respuesta abierta, o el "¿Cuál?" de una opción que abre texto.
    texto              text,
    -- Valor numérico de una abierta con formato entero/decimal (para promedios, rangos, etc.).
    numero             numeric,
    PRIMARY KEY (envio_id, pregunta_id)
);

CREATE INDEX respuestas_por_pregunta ON respuestas (pregunta_id);
