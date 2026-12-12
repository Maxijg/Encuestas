// Validación en el navegador: da feedback inmediato al que responde.
// ES UN ESPEJO de la validación del backend (org.modelo.* y ValidadorFormato.java), que es la
// que manda: si cambia una regla allá, hay que cambiarla acá. Ver docs/decisiones.md (ADR 009).

export const TIPOS = {
  ABIERTA: "Abierta",
  CERRADA: "Cerrada",
  SEMI_CERRADA: "Semi-Cerrada",
  MULTIPLE: "Multiple",
  SEMI_MULTIPLE: "Semi-Multiple",
};

const MAX_LARGO_TEXTO = 2000;
const MAX_LARGO_OTRO = 200;

export const esDeOpciones = (tipo) => tipo !== TIPOS.ABIERTA;
export const permiteVarias = (tipo) => tipo === TIPOS.MULTIPLE || tipo === TIPOS.SEMI_MULTIPLE;
export const permiteTextoLibre = (tipo) => tipo === TIPOS.SEMI_CERRADA || tipo === TIPOS.SEMI_MULTIPLE;

/** ¿Alguna de las opciones elegidas pide "¿Cuál?"? */
export function eligioOpcionQueAbreTexto(pregunta, opcionesElegidas) {
  return pregunta.opciones.some((o) => o.abreTexto && opcionesElegidas.includes(o.codigo));
}

/**
 * Errores de una respuesta. valor = { opciones: number[], texto: string } (puede faltar).
 * Devuelve una lista de mensajes; vacía = válida.
 */
export function validarRespuesta(pregunta, valor) {
  const reglas = pregunta.reglas || {};
  if (!esDeOpciones(pregunta.tipo)) {
    const texto = (valor?.texto || "").trim();
    if (!texto) return pregunta.obligatoria ? ["Esta pregunta es obligatoria"] : [];
    return validarTexto(texto, reglas);
  }

  const elegidas = valor?.opciones || [];
  const varias = permiteVarias(pregunta.tipo);
  if (elegidas.length === 0) {
    if (!pregunta.obligatoria) return [];
    return [varias ? "Elegí al menos una opción" : "Elegí una opción"];
  }
  const errores = [];
  if (!varias && elegidas.length > 1) errores.push("Elegí una sola opción");
  if (varias && reglas.minSelecciones != null && elegidas.length < reglas.minSelecciones)
    errores.push(`Elegí al menos ${reglas.minSelecciones} opciones`);
  if (varias && reglas.maxSelecciones != null && elegidas.length > reglas.maxSelecciones)
    errores.push(`Elegí como máximo ${reglas.maxSelecciones} opciones`);
  if (eligioOpcionQueAbreTexto(pregunta, elegidas)) {
    const texto = (valor?.texto || "").trim();
    const maximo = reglas.maxLargoOtro ?? MAX_LARGO_OTRO;
    if (!texto) errores.push("Completá el campo ¿Cuál?");
    else if (texto.length > maximo) errores.push(`¿Cuál? debe tener como máximo ${maximo} caracteres`);
  }
  return errores;
}

function validarTexto(texto, reglas) {
  const errores = [];
  const formato = reglas.formato || "texto";
  const maxLargo = reglas.maxLargo ?? MAX_LARGO_TEXTO;
  if (reglas.minLargo != null && texto.length < reglas.minLargo)
    errores.push(`Debe tener al menos ${reglas.minLargo} caracteres`);
  if (texto.length > maxLargo) errores.push(`Debe tener como máximo ${maxLargo} caracteres`);

  if (formato === "entero") {
    if (!/^-?\d+$/.test(texto)) errores.push("Ingresá un número entero, sin puntos ni letras");
    else validarRango(Number(texto), reglas, errores);
  } else if (formato === "decimal") {
    if (!/^-?\d+([.,]\d+)?$/.test(texto)) errores.push("Ingresá un número");
    else validarRango(Number(texto.replace(",", ".")), reglas, errores);
  } else if (formato === "email") {
    if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(texto)) errores.push("Ingresá un email válido");
  } else if (formato === "regex" && reglas.patron) {
    // Java usa matches() (toda la cadena): se ancla igual acá.
    if (!new RegExp(`^(?:${reglas.patron})$`).test(texto)) errores.push("El formato no es válido");
  }

  if (errores.length && reglas.mensajeError) return [reglas.mensajeError];
  return errores;
}

function validarRango(valor, reglas, errores) {
  if (reglas.min != null && valor < Number(reglas.min)) errores.push(`Debe ser mayor o igual a ${reglas.min}`);
  if (reglas.max != null && valor > Number(reglas.max)) errores.push(`Debe ser menor o igual a ${reglas.max}`);
}

/** Tipo de <input> conveniente según el formato (teclado numérico en el celular, etc.). */
export function tipoDeInput(reglas = {}) {
  if (reglas.formato === "entero" || reglas.formato === "decimal") return "text"; // inputMode decide el teclado
  if (reglas.formato === "email") return "email";
  return "text";
}

export function modoDeInput(reglas = {}) {
  if (reglas.formato === "entero") return "numeric";
  if (reglas.formato === "decimal") return "decimal";
  if (reglas.formato === "email") return "email";
  return undefined;
}
