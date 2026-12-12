// Cliente de la API del backend. VITE_API_URL apunta al backend de cada entorno
// (localhost:8080 en dev; Render en preview/prod, cargado por contexto en Netlify).
import { cerrarSesion, sesionActual } from "./sesion";

export const API = import.meta.env.VITE_API_URL || "http://localhost:8080";

/** Error de la API con el código HTTP y el cuerpo { error, errores }. */
export class ErrorApi extends Error {
  constructor(estado, cuerpo) {
    super(cuerpo?.error || `Error ${estado}`);
    this.estado = estado;
    this.errores = cuerpo?.errores ?? null;
  }
}

async function pedir(ruta, { metodo = "GET", cuerpo, admin = false } = {}) {
  const headers = {};
  if (cuerpo !== undefined) headers["Content-Type"] = "application/json";
  if (admin) {
    const sesion = sesionActual();
    if (sesion) headers.Authorization = `Bearer ${sesion.token}`;
  }
  const respuesta = await fetch(`${API}${ruta}`, {
    method: metodo,
    headers,
    body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo),
  });
  if (admin && respuesta.status === 401) {
    // Sesión vencida o inválida: se limpia y se vuelve al login.
    cerrarSesion();
    window.location.assign("/admin/login");
  }
  return respuesta;
}

async function json(respuesta) {
  const texto = await respuesta.text();
  const cuerpo = texto ? JSON.parse(texto) : null;
  if (!respuesta.ok) throw new ErrorApi(respuesta.status, cuerpo);
  return cuerpo;
}

// ---------- Público ----------

export const obtenerEncuestaPublica = (slug) =>
  pedir(`/api/encuestas/${encodeURIComponent(slug)}`).then(json);

export const enviarRespuestas = (slug, envio) =>
  pedir(`/api/encuestas/${encodeURIComponent(slug)}/envios`, { metodo: "POST", cuerpo: envio }).then(json);

// ---------- Auth ----------

export const loginConGoogle = (credential) =>
  pedir("/api/auth/google", { metodo: "POST", cuerpo: { credential } }).then(json);

// ---------- Admin ----------

export const listarEncuestas = () => pedir("/api/admin/encuestas", { admin: true }).then(json);

export const obtenerEncuesta = (id) => pedir(`/api/admin/encuestas/${id}`, { admin: true }).then(json);

export const crearEncuesta = (datos) =>
  pedir("/api/admin/encuestas", { metodo: "POST", cuerpo: datos, admin: true }).then(json);

export const actualizarEncuesta = (id, datos) =>
  pedir(`/api/admin/encuestas/${id}`, { metodo: "PUT", cuerpo: datos, admin: true }).then(json);

/** accion: "publicar" | "cerrar" | "duplicar" */
export const accionEncuesta = (id, accion) =>
  pedir(`/api/admin/encuestas/${id}/${accion}`, { metodo: "POST", admin: true }).then(json);

export const cambiarFormatoExport = (id, formatoExport) =>
  pedir(`/api/admin/encuestas/${id}/formato-export`, {
    metodo: "PUT",
    cuerpo: { formatoExport },
    admin: true,
  }).then(json);

/** Descarga un archivo autenticado (no se puede con un <a href> porque necesita el header Bearer). */
async function descargar(respuesta, nombrePorDefecto) {
  if (!respuesta.ok) await json(respuesta); // lanza ErrorApi
  const disposicion = respuesta.headers.get("Content-Disposition") || "";
  const nombre = /filename="([^"]+)"/.exec(disposicion)?.[1] || nombrePorDefecto;
  const url = URL.createObjectURL(await respuesta.blob());
  const enlace = document.createElement("a");
  enlace.href = url;
  enlace.download = nombre;
  document.body.appendChild(enlace);
  enlace.click();
  enlace.remove();
  URL.revokeObjectURL(url);
}

export const descargarCsv = async (id) =>
  descargar(await pedir(`/api/admin/encuestas/${id}/respuestas.csv`, { admin: true }), "respuestas.csv");

export const descargarZip = async (encuestaIds) =>
  descargar(
    await pedir("/api/admin/exportaciones", { metodo: "POST", cuerpo: { encuestaIds }, admin: true }),
    "encuestas.zip",
  );

/** Link público para compartir una encuesta. */
export const linkPublico = (slug) => `${window.location.origin}/e/${slug}`;
