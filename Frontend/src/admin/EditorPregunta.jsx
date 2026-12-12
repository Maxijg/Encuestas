import { esDeOpciones, permiteTextoLibre, permiteVarias, TIPOS } from "../validacion";
import { FORMATOS, PRESETS } from "./presets";

const ETIQUETA_TIPO = {
  [TIPOS.ABIERTA]: "Abierta (texto o número)",
  [TIPOS.CERRADA]: "Cerrada (una opción)",
  [TIPOS.SEMI_CERRADA]: "Semi-cerrada (una opción + ¿Cuál?)",
  [TIPOS.MULTIPLE]: "Múltiple (varias opciones)",
  [TIPOS.SEMI_MULTIPLE]: "Semi-múltiple (varias + ¿Cuál?)",
};

/** Siguiente código libre para una opción nueva (máximo + 1). */
const siguienteCodigo = (opciones) => opciones.reduce((max, o) => Math.max(max, Number(o.codigo) || 0), 0) + 1;

/**
 * Edición de una pregunta dentro del editor de encuestas.
 * Props: pregunta (borrador local), posicion (1..n), onCambio(pregunta), onMover(-1|+1), onBorrar().
 */
function EditorPregunta({ pregunta, posicion, total, onCambio, onMover, onBorrar }) {
  const cambiar = (campos) => onCambio({ ...pregunta, ...campos });
  const cambiarRegla = (clave, valor) => cambiar({ reglas: { ...pregunta.reglas, [clave]: valor } });

  const cambiarTipo = (tipo) => {
    let opciones = pregunta.opciones;
    if (esDeOpciones(tipo) && opciones.length === 0) {
      opciones = [
        { codigo: 1, texto: "", abreTexto: false },
        { codigo: 2, texto: "", abreTexto: false },
      ];
    }
    if (!esDeOpciones(tipo)) opciones = [];
    // Solo los tipos "Semi" pueden tener opciones que abren texto.
    if (!permiteTextoLibre(tipo)) opciones = opciones.map((o) => ({ ...o, abreTexto: false }));
    cambiar({ tipo, opciones, reglas: {} });
  };

  const cambiarOpcion = (indice, campos) =>
    cambiar({ opciones: pregunta.opciones.map((o, i) => (i === indice ? { ...o, ...campos } : o)) });

  const agregarOpcion = (abreTexto = false) =>
    cambiar({
      opciones: [
        ...pregunta.opciones,
        { codigo: siguienteCodigo(pregunta.opciones), texto: abreTexto ? "Otro" : "", abreTexto },
      ],
    });

  const moverOpcion = (indice, delta) => {
    const opciones = [...pregunta.opciones];
    const destino = indice + delta;
    if (destino < 0 || destino >= opciones.length) return;
    [opciones[indice], opciones[destino]] = [opciones[destino], opciones[indice]];
    cambiar({ opciones });
  };

  const reglas = pregunta.reglas || {};

  return (
    <fieldset className="pregunta-editor">
      <legend>
        Pregunta {posicion}
        <span className="mover">
          <button type="button" className="enlace" disabled={posicion === 1} onClick={() => onMover(-1)} aria-label="Subir">↑</button>
          <button type="button" className="enlace" disabled={posicion === total} onClick={() => onMover(1)} aria-label="Bajar">↓</button>
          <button type="button" className="enlace peligro" onClick={onBorrar}>Borrar</button>
        </span>
      </legend>

      <div className="fila">
        <label className="corto">
          Código
          <input value={pregunta.codigo} placeholder={`P${posicion}`} onChange={(e) => cambiar({ codigo: e.target.value })} />
        </label>
        <label>
          Tipo
          <select value={pregunta.tipo} onChange={(e) => cambiarTipo(e.target.value)}>
            {Object.values(TIPOS).map((tipo) => (
              <option key={tipo} value={tipo}>{ETIQUETA_TIPO[tipo]}</option>
            ))}
          </select>
        </label>
        <label className="check">
          <input type="checkbox" checked={pregunta.obligatoria} onChange={(e) => cambiar({ obligatoria: e.target.checked })} />
          Obligatoria
        </label>
      </div>

      <label>
        Enunciado
        <input value={pregunta.enunciado} onChange={(e) => cambiar({ enunciado: e.target.value })} placeholder="¿...?" />
      </label>

      {esDeOpciones(pregunta.tipo) && (
        <div className="opciones-editor">
          <p className="ayuda">Opciones (el código es el que sale en el CSV)</p>
          {pregunta.opciones.map((opcion, i) => (
            <div className="fila opcion-editor" key={i}>
              <input
                className="codigo"
                type="number"
                aria-label="Código de la opción"
                value={opcion.codigo}
                onChange={(e) => cambiarOpcion(i, { codigo: e.target.value === "" ? "" : Number(e.target.value) })}
              />
              <input
                aria-label="Texto de la opción"
                value={opcion.texto}
                placeholder="Texto de la opción"
                onChange={(e) => cambiarOpcion(i, { texto: e.target.value })}
              />
              {permiteTextoLibre(pregunta.tipo) && (
                <label className="check" title="Al elegirla se pide un texto (¿Cuál?)">
                  <input type="checkbox" checked={opcion.abreTexto} onChange={(e) => cambiarOpcion(i, { abreTexto: e.target.checked })} />
                  Abre ¿Cuál?
                </label>
              )}
              <button type="button" className="enlace" onClick={() => moverOpcion(i, -1)} aria-label="Subir opción">↑</button>
              <button type="button" className="enlace" onClick={() => moverOpcion(i, 1)} aria-label="Bajar opción">↓</button>
              <button
                type="button"
                className="enlace peligro"
                onClick={() => cambiar({ opciones: pregunta.opciones.filter((_, j) => j !== i) })}
              >
                Quitar
              </button>
            </div>
          ))}
          <div className="fila">
            <button type="button" className="enlace" onClick={() => agregarOpcion(false)}>+ Opción</button>
            {permiteTextoLibre(pregunta.tipo) && (
              <button type="button" className="enlace" onClick={() => agregarOpcion(true)}>+ Opción "Otro: ¿Cuál?"</button>
            )}
          </div>
        </div>
      )}

      <details className="reglas" open={Object.keys(reglas).length > 0}>
        <summary>Reglas de validación</summary>

        {pregunta.tipo === TIPOS.ABIERTA && (
          <>
            <div className="fila presets">
              <span className="ayuda">Presets:</span>
              {Object.entries(PRESETS).map(([clave, preset]) => (
                <button key={clave} type="button" className="enlace" onClick={() => cambiar({ reglas: { ...preset.reglas } })}>
                  {preset.etiqueta}
                </button>
              ))}
              <button type="button" className="enlace" onClick={() => cambiar({ reglas: {} })}>Sin reglas</button>
            </div>
            <div className="fila">
              <label>
                Formato
                <select value={reglas.formato || "texto"} onChange={(e) => cambiarRegla("formato", e.target.value)}>
                  {FORMATOS.map((f) => <option key={f.valor} value={f.valor}>{f.etiqueta}</option>)}
                </select>
              </label>
              {(reglas.formato === "entero" || reglas.formato === "decimal") && (
                <>
                  <CampoNumero etiqueta="Mínimo" valor={reglas.min} onCambio={(v) => cambiarRegla("min", v)} />
                  <CampoNumero etiqueta="Máximo" valor={reglas.max} onCambio={(v) => cambiarRegla("max", v)} />
                </>
              )}
              <CampoNumero etiqueta="Largo mín." valor={reglas.minLargo} onCambio={(v) => cambiarRegla("minLargo", v)} />
              <CampoNumero etiqueta="Largo máx." valor={reglas.maxLargo} onCambio={(v) => cambiarRegla("maxLargo", v)} />
            </div>
            {reglas.formato === "regex" && (
              <label>
                Patrón (expresión regular, tiene que coincidir con toda la respuesta)
                <input value={reglas.patron || ""} onChange={(e) => cambiarRegla("patron", e.target.value)} />
              </label>
            )}
            <label>
              Mensaje de error (opcional, reemplaza a los automáticos)
              <input value={reglas.mensajeError || ""} onChange={(e) => cambiarRegla("mensajeError", e.target.value)} />
            </label>
          </>
        )}

        {permiteVarias(pregunta.tipo) && (
          <div className="fila">
            <CampoNumero etiqueta="Mínimo de selecciones" valor={reglas.minSelecciones} onCambio={(v) => cambiarRegla("minSelecciones", v)} />
            <CampoNumero etiqueta="Máximo de selecciones" valor={reglas.maxSelecciones} onCambio={(v) => cambiarRegla("maxSelecciones", v)} />
          </div>
        )}
        {permiteTextoLibre(pregunta.tipo) && (
          <div className="fila">
            <CampoNumero etiqueta="Largo máx. de ¿Cuál?" valor={reglas.maxLargoOtro} onCambio={(v) => cambiarRegla("maxLargoOtro", v)} />
          </div>
        )}
        {pregunta.tipo === TIPOS.CERRADA && <p className="ayuda">Las preguntas cerradas no tienen reglas extra.</p>}
      </details>
    </fieldset>
  );
}

function CampoNumero({ etiqueta, valor, onCambio }) {
  return (
    <label className="corto">
      {etiqueta}
      <input type="number" value={valor ?? ""} onChange={(e) => onCambio(e.target.value === "" ? null : Number(e.target.value))} />
    </label>
  );
}

export default EditorPregunta;
