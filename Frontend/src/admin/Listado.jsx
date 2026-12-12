import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router";
import { accionEncuesta, descargarCsv, descargarZip, ErrorApi, linkPublico, listarEncuestas } from "../api";

const ETIQUETA_ESTADO = { BORRADOR: "Borrador", PUBLICADA: "Publicada", CERRADA: "Cerrada" };

/**
 * /admin: listado de encuestas. Permite copiar el link, descargar el CSV de cada una,
 * publicar/cerrar/duplicar, y marcar varias para bajar un ZIP con un CSV por encuesta (ADR 014).
 */
function Listado() {
  const navegar = useNavigate();
  const [encuestas, setEncuestas] = useState(null);
  const [seleccion, setSeleccion] = useState([]);
  const [aviso, setAviso] = useState(null);
  const [error, setError] = useState(null);

  const cargar = () =>
    listarEncuestas()
      .then(setEncuestas)
      .catch((e) => setError(e.message));

  useEffect(() => {
    cargar();
  }, []);

  const ejecutar = async (accion) => {
    setError(null);
    setAviso(null);
    try {
      await accion();
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo conectar con el servidor");
    }
  };

  const copiarLink = (slug) =>
    ejecutar(async () => {
      await navigator.clipboard.writeText(linkPublico(slug));
      setAviso("Link copiado: " + linkPublico(slug));
    });

  const cambiarEstado = (id, accion) =>
    ejecutar(async () => {
      const resultado = await accionEncuesta(id, accion);
      if (accion === "duplicar") navegar(`/admin/encuestas/${resultado.id}`);
      else await cargar();
    });

  const alternar = (id) =>
    setSeleccion((actual) => (actual.includes(id) ? actual.filter((x) => x !== id) : [...actual, id]));

  if (!encuestas) return <p>{error || "Cargando..."}</p>;

  const todas = encuestas.length > 0 && seleccion.length === encuestas.length;

  return (
    <section>
      <div className="encabezado">
        <h1>Encuestas</h1>
        <div className="acciones">
          <button
            type="button"
            className="boton secundario"
            disabled={seleccion.length === 0}
            onClick={() => ejecutar(() => descargarZip(seleccion))}
          >
            Descargar seleccionadas (ZIP){seleccion.length ? ` · ${seleccion.length}` : ""}
          </button>
          <Link to="/admin/encuestas/nueva" className="boton">+ Nueva encuesta</Link>
        </div>
      </div>

      {aviso && <p className="aviso">{aviso}</p>}
      {error && <p className="error">{error}</p>}

      {encuestas.length === 0 ? (
        <p className="vacio">Todavía no hay encuestas. Creá la primera.</p>
      ) : (
        <table className="tabla">
          <thead>
            <tr>
              <th>
                <input
                  type="checkbox"
                  aria-label="Seleccionar todas"
                  checked={todas}
                  onChange={() => setSeleccion(todas ? [] : encuestas.map((e) => e.id))}
                />
              </th>
              <th>Título</th>
              <th>Estado</th>
              <th className="numero">Preguntas</th>
              <th className="numero">Respuestas</th>
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            {encuestas.map((e) => (
              <tr key={e.id}>
                <td>
                  <input
                    type="checkbox"
                    aria-label={`Seleccionar ${e.titulo}`}
                    checked={seleccion.includes(e.id)}
                    onChange={() => alternar(e.id)}
                  />
                </td>
                <td><Link to={`/admin/encuestas/${e.id}`}>{e.titulo}</Link></td>
                <td><span className={`estado ${e.estado.toLowerCase()}`}>{ETIQUETA_ESTADO[e.estado]}</span></td>
                <td className="numero">{e.cantidadPreguntas}</td>
                <td className="numero">{e.cantidadEnvios}</td>
                <td className="acciones-fila">
                  {e.estado === "PUBLICADA" && (
                    <button type="button" className="enlace" onClick={() => copiarLink(e.slug)}>Copiar link</button>
                  )}
                  <button type="button" className="enlace" onClick={() => ejecutar(() => descargarCsv(e.id))}>CSV</button>
                  {e.estado !== "PUBLICADA" && (
                    <button type="button" className="enlace" onClick={() => cambiarEstado(e.id, "publicar")}>
                      {e.estado === "CERRADA" ? "Reabrir" : "Publicar"}
                    </button>
                  )}
                  {e.estado === "PUBLICADA" && (
                    <button type="button" className="enlace" onClick={() => cambiarEstado(e.id, "cerrar")}>Cerrar</button>
                  )}
                  <button type="button" className="enlace" onClick={() => cambiarEstado(e.id, "duplicar")}>Duplicar</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}

export default Listado;
