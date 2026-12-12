import { useEffect, useState } from "react";
import { useParams } from "react-router";
import PreguntaAbierta from "./pregunta_abierta";
import PreguntaCerrada from "./pregunta_cerrada";
import PreguntaSemiCerrada from "./pregunta_semi_cerrada";
import PreguntaMultiple from "./pregunta_multiple";
import PreguntaSemiMultiple from "./pregunta_semi_multiple";
import FinEncuesta from "./fin_encuesta";
import { enviarRespuestas, ErrorApi, obtenerEncuestaPublica } from "./api";
import { TIPOS, validarRespuesta } from "./validacion";
import "./estiloEncuesta.css";

const COMPONENTES = {
  [TIPOS.ABIERTA]: PreguntaAbierta,
  [TIPOS.CERRADA]: PreguntaCerrada,
  [TIPOS.SEMI_CERRADA]: PreguntaSemiCerrada,
  [TIPOS.MULTIPLE]: PreguntaMultiple,
  [TIPOS.SEMI_MULTIPLE]: PreguntaSemiMultiple,
};

/** UUID para la idempotencia del envío (crypto.randomUUID solo existe en https/localhost). */
function nuevoUuid() {
  if (globalThis.crypto?.randomUUID) return crypto.randomUUID();
  return "10000000-1000-4000-8000-100000000000".replace(/[018]/g, (c) =>
    (c ^ (Math.random() * 16) >> (c / 4)).toString(16),
  );
}

const claveRespondida = (slug) => `respondida:${slug}`;

/**
 * Pantalla pública /e/:slug. Muestra una pregunta por vez, valida antes de avanzar y
 * manda todo junto al final en un único POST (con idempotencyKey para no duplicar).
 * Ver docs/arquitectura.md (flujo de respuesta).
 */
function ResponderEncuesta() {
  const { slug } = useParams();
  const [encuesta, setEncuesta] = useState(null);
  const [estado, setEstado] = useState("cargando"); // cargando | respondiendo | enviando | fin | no-disponible | ya-respondida | error-carga
  const [indice, setIndice] = useState(0);
  const [valores, setValores] = useState({}); // preguntaId → { opciones, texto }
  const [errores, setErrores] = useState({}); // preguntaId → [mensajes]
  const [errorEnvio, setErrorEnvio] = useState(null);
  const [idempotencyKey] = useState(nuevoUuid);
  const [honeypot, setHoneypot] = useState("");

  useEffect(() => {
    if (localStorage.getItem(claveRespondida(slug))) {
      setEstado("ya-respondida");
      return;
    }
    obtenerEncuestaPublica(slug)
      .then((datos) => {
        setEncuesta(datos);
        setEstado("respondiendo");
      })
      .catch((e) => setEstado(e instanceof ErrorApi && e.estado === 404 ? "no-disponible" : "error-carga"));
  }, [slug]);

  if (estado === "cargando") return <Marco><p className="mensaje">Cargando...</p></Marco>;
  if (estado === "no-disponible")
    return <Marco><h2 className="titulo-pregunta">Encuesta no disponible</h2><p className="mensaje">El link no existe o la encuesta ya cerró.</p></Marco>;
  if (estado === "ya-respondida")
    return <Marco><h2 className="titulo-pregunta">Ya respondiste esta encuesta</h2><p className="mensaje">¡Gracias por participar!</p></Marco>;
  if (estado === "error-carga")
    return <Marco><h2 className="titulo-pregunta">No se pudo cargar la encuesta</h2><p className="mensaje">Revisá tu conexión y recargá la página.</p></Marco>;
  if (estado === "fin") return <Marco><FinEncuesta /></Marco>;

  const preguntas = encuesta.preguntas;
  const pregunta = preguntas[indice];
  const Componente = COMPONENTES[pregunta.tipo];
  const esUltima = indice === preguntas.length - 1;
  const erroresActuales = errores[pregunta.id] || [];

  const cambiar = (valor) => {
    setValores((anteriores) => ({ ...anteriores, [pregunta.id]: valor }));
    setErrores((anteriores) => ({ ...anteriores, [pregunta.id]: [] }));
  };

  const enviar = async () => {
    setEstado("enviando");
    setErrorEnvio(null);
    const respuestas = preguntas
      .filter((p) => valores[p.id])
      .map((p) => ({ preguntaId: p.id, opciones: valores[p.id].opciones || [], texto: valores[p.id].texto || null }));
    try {
      await enviarRespuestas(slug, { idempotencyKey, respuestas, website: honeypot });
      localStorage.setItem(claveRespondida(slug), new Date().toISOString());
      setEstado("fin");
    } catch (e) {
      setEstado("respondiendo");
      if (e instanceof ErrorApi && e.estado === 400 && e.errores && typeof e.errores === "object") {
        // El backend encontró errores: se va a la primera pregunta con problemas.
        setErrores(e.errores);
        const primera = preguntas.findIndex((p) => e.errores[p.id]?.length);
        if (primera >= 0) setIndice(primera);
        setErrorEnvio("Revisá las respuestas marcadas.");
      } else if (e instanceof ErrorApi && e.estado === 404) {
        setEstado("no-disponible");
      } else if (e instanceof ErrorApi && e.estado === 429) {
        setErrorEnvio(e.message);
      } else {
        // Error de red: se puede reintentar; la idempotencyKey evita duplicados.
        setErrorEnvio("No se pudo enviar. Revisá tu conexión y probá de nuevo.");
      }
    }
  };

  const siguiente = () => {
    const problemas = validarRespuesta(pregunta, valores[pregunta.id]);
    if (problemas.length) {
      setErrores((anteriores) => ({ ...anteriores, [pregunta.id]: problemas }));
      return;
    }
    if (esUltima) enviar();
    else setIndice(indice + 1);
  };

  return (
    <Marco>
      {indice === 0 && encuesta.descripcion && <p className="descripcion">{encuesta.descripcion}</p>}
      <p className="progreso">
        Pregunta {indice + 1} de {preguntas.length}
      </p>
      <h2 className="titulo-pregunta">
        {pregunta.enunciado}
        {!pregunta.obligatoria && <span className="opcional"> (opcional)</span>}
      </h2>

      <Componente key={pregunta.id} pregunta={pregunta} valor={valores[pregunta.id]} onCambio={cambiar} onEnter={siguiente} />

      {erroresActuales.length > 0 && (
        <ul className="errores" role="alert">
          {erroresActuales.map((error) => <li key={error}>{error}</li>)}
        </ul>
      )}
      {errorEnvio && <p className="errores" role="alert">{errorEnvio}</p>}

      {/* Honeypot anti-bots: invisible para personas, los bots suelen completarlo. Ver ADR 010. */}
      <input
        className="honeypot"
        name="website"
        tabIndex={-1}
        autoComplete="off"
        aria-hidden="true"
        value={honeypot}
        onChange={(e) => setHoneypot(e.target.value)}
      />

      <div className="navegacion">
        {indice > 0 ? (
          <button type="button" className="btn-anterior" onClick={() => setIndice(indice - 1)} disabled={estado === "enviando"}>
            ← Anterior
          </button>
        ) : <span />}
        <button type="button" className="btn-siguiente" onClick={siguiente} disabled={estado === "enviando"}>
          {estado === "enviando" ? "Enviando..." : esUltima ? "Enviar" : "Siguiente"}
        </button>
      </div>
    </Marco>
  );
}

function Marco({ children }) {
  return (
    <div className="encuesta">
      <div className="recuadro">{children}</div>
    </div>
  );
}

export default ResponderEncuesta;
