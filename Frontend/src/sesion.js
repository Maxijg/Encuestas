// Sesión del admin: el JWT que emite el backend después del login con Google.
// Se guarda en sessionStorage (se borra al cerrar la pestaña) y dura 8 horas.
// Ver docs/decisiones.md (ADR 003).

const CLAVE = "sesionAdmin";

/** { token, email, expira } o null si no hay sesión o ya venció. */
export function sesionActual() {
  try {
    const sesion = JSON.parse(sessionStorage.getItem(CLAVE));
    if (!sesion || new Date(sesion.expira) <= new Date()) return null;
    return sesion;
  } catch {
    return null;
  }
}

export function guardarSesion(sesion) {
  sessionStorage.setItem(CLAVE, JSON.stringify(sesion));
}

export function cerrarSesion() {
  sessionStorage.removeItem(CLAVE);
}
