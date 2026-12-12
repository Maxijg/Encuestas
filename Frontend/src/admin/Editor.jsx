import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router";
import {
  accionEncuesta,
  actualizarEncuesta,
  cambiarFormatoExport,
  crearEncuesta,
  descargarCsv,
  ErrorApi,
  linkPublico,
  obtenerEncuesta,
} from "../api";
import { TIPOS } from "../validacion";
import EditorPregunta from "./EditorPregunta";

const FORMATOS_EXPORT = [
  { valor: "CODIGO", etiqueta: "Código", ejemplo: "P1 = 1" },
  { valor: "TEXTO", etiqueta: "Texto", ejemplo: "P1 = Masculino" },
  { valor: "AMBOS", etiqueta: "Ambos", ejemplo: "P1_cod = 1, P1_texto = Masculino" },
];

let contadorClaves = 0;
/** Clave local para que React identifique cada pregunta aunque todavía no tenga id. */
const nuevaClave = () => `p${++contadorClaves}`;

const preguntaVacia = () => ({
  clave: nuevaClave(),
  id: null,
  codigo: "",
  tipo: TIPOS.ABIERTA,
  enunciado: "",
  obligatoria: true,
  opciones: [],
  reglas: {},
});

/** Quita reglas vacías (null, "") antes de mandarlas al backend. */
function limpiarReglas(reglas = {}) {
  return Object.fromEntries(Object.entries(reglas).filter(([, v]) => v !== null && v !== undefined && v !== ""));
}

function aCuerpo(borrador) {
  return {
    titulo: borrador.titulo,
    descripcion: borrador.descripcion,
    formatoExport: borrador.formatoExport,
    preguntas: borrador.preguntas.map((p) => ({
      id: p.id,
      codigo: p.codigo,
      tipo: p.tipo,
      enunciado: p.enunciado,
      obligatoria: p.obligatoria,
      opciones: p.opciones,
      reglas: limpiarReglas(p.reglas),
    })),
  };
}

/**
 * /admin/encuestas/nueva y /admin/encuestas/:id.
 * - Borrador: se edita todo.
 * - Publicada/cerrada: solo lectura (el esquema está congelado, ADR 007); se puede cambiar
 *   el formato del CSV, copiar el link, cerrar/reabrir o duplicar para hacer cambios.
 */
function Editor() {
  const { id } = useParams();
  const navegar = useNavigate();
  const esNueva = !id;
  const [encuesta, setEncuesta] = useState(null); // la guardada (null si es nueva)
  const [borrador, setBorrador] = useState(
    esNueva ? { titulo: "", descripcion: "", formatoExport: null, preguntas: [preguntaVacia()] } : null,
  );
  const [errores, setErrores] = useState([]);
  const [aviso, setAviso] = useState(null);
  const [guardando, setGuardando] = useState(false);

  const cargarDesde = (datos) => {
    setEncuesta(datos);
    setBorrador({
      titulo: datos.titulo,
      descripcion: datos.descripcion,
      formatoExport: datos.formatoExport,
      preguntas: datos.preguntas.map((p) => ({ ...p, clave: nuevaClave(), reglas: p.reglas || {} })),
    });
  };

  useEffect(() => {
    if (esNueva) return;
    obtenerEncuesta(id)
      .then(cargarDesde)
      .catch((e) => setErrores([e.message]));
  }, [id, esNueva]);

  // Al pasar de /nueva a /:id React reutiliza este componente: hasta tener la encuesta, no se dibuja.
  if (!borrador || (!esNueva && !encuesta)) return <p>{errores[0] || "Cargando..."}</p>;

  const editable = esNueva || encuesta.estado === "BORRADOR";

  const mostrarError = (e) => {
    if (e instanceof ErrorApi) {
      const detalle = Array.isArray(e.errores) ? e.errores : [];
      setErrores([e.message, ...detalle]);
    } else {
      setErrores(["No se pudo conectar con el servidor"]);
    }
  };

  const ejecutar = async (accion) => {
    setErrores([]);
    setAviso(null);
    setGuardando(true);
    try {
      await accion();
    } catch (e) {
      mostrarError(e);
    } finally {
      setGuardando(false);
    }
  };

  const guardar = () =>
    ejecutar(async () => {
      if (!borrador.formatoExport) {
        throw new ErrorApi(400, { error: "Elegí qué guardar en el CSV para las preguntas de opciones" });
      }
      if (esNueva) {
        const creada = await crearEncuesta(aCuerpo(borrador));
        cargarDesde(creada);
        navegar(`/admin/encuestas/${creada.id}`, { replace: true });
      } else {
        cargarDesde(await actualizarEncuesta(id, aCuerpo(borrador)));
        setAviso("Guardado");
      }
    });

  const publicar = () =>
    ejecutar(async () => {
      if (editable) cargarDesde(await actualizarEncuesta(id, aCuerpo(borrador)));
      cargarDesde(await accionEncuesta(id, "publicar"));
      setAviso("¡Publicada! Ya podés compartir el link.");
    });

  const cambiarPregunta = (indice, pregunta) =>
    setBorrador({ ...borrador, preguntas: borrador.preguntas.map((p, i) => (i === indice ? pregunta : p)) });

  const moverPregunta = (indice, delta) => {
    const preguntas = [...borrador.preguntas];
    [preguntas[indice], preguntas[indice + delta]] = [preguntas[indice + delta], preguntas[indice]];
    setBorrador({ ...borrador, preguntas });
  };

  return (
    <section className="editor">
      <div className="encabezado">
        <h1>{esNueva ? "Nueva encuesta" : borrador.titulo || "Encuesta"}</h1>
        {encuesta && <span className={`estado ${encuesta.estado.toLowerCase()}`}>{encuesta.estado}</span>}
      </div>

      {encuesta && encuesta.estado !== "BORRADOR" && (
        <div className="panel">
          <p>
            Link público: <code>{linkPublico(encuesta.slug)}</code>{" "}
            <button type="button" className="enlace" onClick={() => ejecutar(async () => {
              await navigator.clipboard.writeText(linkPublico(encuesta.slug));
              setAviso("Link copiado");
            })}>Copiar</button>
          </p>
          <p>Respuestas recibidas: <strong>{encuesta.cantidadEnvios}</strong></p>
          <p className="ayuda">
            Una encuesta publicada no se puede editar, para que el CSV sea consistente. Para hacer cambios, duplicala.
          </p>
          <div className="acciones">
            <button type="button" className="boton secundario" onClick={() => ejecutar(() => descargarCsv(id))}>Descargar CSV</button>
            {encuesta.estado === "PUBLICADA" ? (
              <button type="button" className="boton secundario" disabled={guardando}
                onClick={() => ejecutar(async () => cargarDesde(await accionEncuesta(id, "cerrar")))}>Cerrar encuesta</button>
            ) : (
              <button type="button" className="boton secundario" disabled={guardando} onClick={publicar}>Reabrir</button>
            )}
            <button type="button" className="boton secundario" disabled={guardando}
              onClick={() => ejecutar(async () => navegar(`/admin/encuestas/${(await accionEncuesta(id, "duplicar")).id}`))}>
              Duplicar para editar
            </button>
          </div>
        </div>
      )}

      {aviso && <p className="aviso">{aviso}</p>}
      {errores.length > 0 && (
        <ul className="error" role="alert">
          {errores.map((e, i) => <li key={i}>{e}</li>)}
        </ul>
      )}

      <fieldset disabled={!editable || guardando} className="datos-generales">
        <label>
          Título
          <input value={borrador.titulo} onChange={(e) => setBorrador({ ...borrador, titulo: e.target.value })} />
        </label>
        <label>
          Descripción (opcional, se muestra al empezar)
          <textarea value={borrador.descripcion} onChange={(e) => setBorrador({ ...borrador, descripcion: e.target.value })} />
        </label>
      </fieldset>

      {/* El formato del CSV se puede cambiar siempre: solo afecta al export (ADR 006). */}
      <fieldset className="formato-export" disabled={guardando}>
        <legend>¿Qué guardar en el CSV para las preguntas de opciones?</legend>
        {FORMATOS_EXPORT.map((f) => (
          <label key={f.valor} className="check">
            <input
              type="radio"
              name="formatoExport"
              checked={borrador.formatoExport === f.valor}
              onChange={() => {
                setBorrador({ ...borrador, formatoExport: f.valor });
                if (!editable) ejecutar(async () => cargarDesde(await cambiarFormatoExport(id, f.valor)));
              }}
            />
            {f.etiqueta} <span className="ayuda">({f.ejemplo})</span>
          </label>
        ))}
      </fieldset>

      <fieldset disabled={!editable || guardando} className="preguntas">
        {borrador.preguntas.map((pregunta, i) => (
          <EditorPregunta
            key={pregunta.clave}
            pregunta={pregunta}
            posicion={i + 1}
            total={borrador.preguntas.length}
            onCambio={(p) => cambiarPregunta(i, p)}
            onMover={(delta) => moverPregunta(i, delta)}
            onBorrar={() => setBorrador({ ...borrador, preguntas: borrador.preguntas.filter((_, j) => j !== i) })}
          />
        ))}
        {editable && (
          <button type="button" className="boton secundario" onClick={() => setBorrador({ ...borrador, preguntas: [...borrador.preguntas, preguntaVacia()] })}>
            + Agregar pregunta
          </button>
        )}
      </fieldset>

      {editable && (
        <div className="acciones pie">
          <button type="button" className="boton secundario" onClick={guardar} disabled={guardando}>
            {esNueva ? "Crear borrador" : "Guardar borrador"}
          </button>
          {!esNueva && (
            <button type="button" className="boton" onClick={publicar} disabled={guardando}>Guardar y publicar</button>
          )}
        </div>
      )}
    </section>
  );
}

export default Editor;
