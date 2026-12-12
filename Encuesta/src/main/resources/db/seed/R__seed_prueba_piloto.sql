-- Seeder de la encuesta "Prueba piloto" (SOLO dev y preview; nunca prod).
--
-- Fuente: docs/modelos/prueba_piloto.csv (modelo armado por los dueños del negocio).
-- Es una migración "repeatable" de Flyway: se vuelve a aplicar cada vez que cambia este archivo.
-- Por eso usa ids fijos y upserts: correrlo N veces deja siempre el mismo resultado.
--
-- Notas:
--   * P4: la planilla dice "24 provincias" sin códigos; se usan las 23 provincias + CABA en orden
--     alfabético. PENDIENTE confirmar la codificación con el negocio.
--   * Se corrigieron tipeos del original: "¿Cúal" -> "¿Cuál", "idiología" -> "ideología".
--   * En P5 "Otro" (5) abre texto y "Ninguna" (6) va después: por eso abreTexto es por opción.

INSERT INTO encuestas (id, slug, titulo, descripcion, estado, formato_export, creada_en, publicada_en, creada_por)
VALUES ('00000000-0000-4000-8000-000000000001', 'piloto', 'Prueba piloto',
        'Encuesta de ejemplo cargada por el seeder (solo dev/preview).',
        'PUBLICADA', 'CODIGO', now(), now(), 'seeder')
ON CONFLICT (id) DO UPDATE SET
    slug = EXCLUDED.slug,
    titulo = EXCLUDED.titulo,
    descripcion = EXCLUDED.descripcion,
    estado = EXCLUDED.estado,
    formato_export = EXCLUDED.formato_export;

INSERT INTO preguntas (id, encuesta_id, posicion, codigo, tipo, enunciado, opciones, obligatoria, reglas)
VALUES
    ('00000000-0000-4000-8000-000000000101', '00000000-0000-4000-8000-000000000001', 1, 'P1', 'Cerrada',
     '¿Cuál es su sexo (como figura en el DNI)?',
     '[{"codigo":1,"texto":"Masculino","abreTexto":false},
       {"codigo":2,"texto":"Femenino","abreTexto":false},
       {"codigo":3,"texto":"X","abreTexto":false}]',
     true, '{}'),

    ('00000000-0000-4000-8000-000000000102', '00000000-0000-4000-8000-000000000001', 2, 'P2', 'Abierta',
     '¿Cuál es su edad (en años cumplidos)?',
     '[]',
     true, '{"formato":"entero","min":0,"max":150,"mensajeError":"Ingresá tu edad en años (un número entre 0 y 150)"}'),

    ('00000000-0000-4000-8000-000000000103', '00000000-0000-4000-8000-000000000001', 3, 'P3', 'Cerrada',
     '¿Cuál es su máximo nivel educativo?',
     '[{"codigo":1,"texto":"Primario incompleto o menos","abreTexto":false},
       {"codigo":2,"texto":"Primario completo","abreTexto":false},
       {"codigo":3,"texto":"Secundario incompleto","abreTexto":false},
       {"codigo":4,"texto":"Secundario completo","abreTexto":false},
       {"codigo":5,"texto":"Universitario/terciario incompleto","abreTexto":false},
       {"codigo":6,"texto":"Universitario/terciario completo","abreTexto":false},
       {"codigo":7,"texto":"Posgrado o más","abreTexto":false}]',
     true, '{}'),

    ('00000000-0000-4000-8000-000000000104', '00000000-0000-4000-8000-000000000001', 4, 'P4', 'Cerrada',
     '¿En qué provincia vive?',
     '[{"codigo":1,"texto":"Buenos Aires","abreTexto":false},
       {"codigo":2,"texto":"Catamarca","abreTexto":false},
       {"codigo":3,"texto":"Chaco","abreTexto":false},
       {"codigo":4,"texto":"Chubut","abreTexto":false},
       {"codigo":5,"texto":"Ciudad Autónoma de Buenos Aires","abreTexto":false},
       {"codigo":6,"texto":"Córdoba","abreTexto":false},
       {"codigo":7,"texto":"Corrientes","abreTexto":false},
       {"codigo":8,"texto":"Entre Ríos","abreTexto":false},
       {"codigo":9,"texto":"Formosa","abreTexto":false},
       {"codigo":10,"texto":"Jujuy","abreTexto":false},
       {"codigo":11,"texto":"La Pampa","abreTexto":false},
       {"codigo":12,"texto":"La Rioja","abreTexto":false},
       {"codigo":13,"texto":"Mendoza","abreTexto":false},
       {"codigo":14,"texto":"Misiones","abreTexto":false},
       {"codigo":15,"texto":"Neuquén","abreTexto":false},
       {"codigo":16,"texto":"Río Negro","abreTexto":false},
       {"codigo":17,"texto":"Salta","abreTexto":false},
       {"codigo":18,"texto":"San Juan","abreTexto":false},
       {"codigo":19,"texto":"San Luis","abreTexto":false},
       {"codigo":20,"texto":"Santa Cruz","abreTexto":false},
       {"codigo":21,"texto":"Santa Fe","abreTexto":false},
       {"codigo":22,"texto":"Santiago del Estero","abreTexto":false},
       {"codigo":23,"texto":"Tierra del Fuego","abreTexto":false},
       {"codigo":24,"texto":"Tucumán","abreTexto":false}]',
     true, '{}'),

    ('00000000-0000-4000-8000-000000000105', '00000000-0000-4000-8000-000000000001', 5, 'P5', 'Semi-Cerrada',
     '¿Qué ideología política lo representa?',
     '[{"codigo":1,"texto":"Peronismo","abreTexto":false},
       {"codigo":2,"texto":"Radicalismo","abreTexto":false},
       {"codigo":3,"texto":"Izquierda","abreTexto":false},
       {"codigo":4,"texto":"Derecha","abreTexto":false},
       {"codigo":5,"texto":"Otro","abreTexto":true},
       {"codigo":6,"texto":"Ninguna","abreTexto":false}]',
     true, '{"maxLargoOtro":100}'),

    ('00000000-0000-4000-8000-000000000106', '00000000-0000-4000-8000-000000000001', 6, 'P6', 'Semi-Multiple',
     '¿Qué redes sociales usa?',
     '[{"codigo":1,"texto":"Facebook","abreTexto":false},
       {"codigo":2,"texto":"Instagram","abreTexto":false},
       {"codigo":3,"texto":"WhatsApp","abreTexto":false},
       {"codigo":4,"texto":"TikTok","abreTexto":false},
       {"codigo":5,"texto":"Otra","abreTexto":true}]',
     true, '{"minSelecciones":1,"maxLargoOtro":100}')
ON CONFLICT (id) DO UPDATE SET
    posicion = EXCLUDED.posicion,
    codigo = EXCLUDED.codigo,
    tipo = EXCLUDED.tipo,
    enunciado = EXCLUDED.enunciado,
    opciones = EXCLUDED.opciones,
    obligatoria = EXCLUDED.obligatoria,
    reglas = EXCLUDED.reglas;
