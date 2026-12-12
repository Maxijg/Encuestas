// Presets de reglas para preguntas abiertas: completan las reglas de un click.
// Se pueden ajustar después a mano (p.ej. cambiar el rango de edad).

export const PRESETS = {
  edad: {
    etiqueta: "Edad",
    reglas: { formato: "entero", min: 0, max: 120, mensajeError: "Ingresá la edad en años (un número entero)" },
  },
  dni: {
    etiqueta: "DNI",
    reglas: {
      formato: "entero",
      min: 1000000,
      max: 99999999,
      mensajeError: "Ingresá el DNI sin puntos (7 u 8 dígitos)",
    },
  },
  email: { etiqueta: "Email", reglas: { formato: "email" } },
  telefono: {
    etiqueta: "Teléfono",
    reglas: { formato: "regex", patron: "\\+?[0-9 ()-]{8,20}", mensajeError: "Ingresá un teléfono válido" },
  },
};

export const FORMATOS = [
  { valor: "texto", etiqueta: "Texto libre" },
  { valor: "entero", etiqueta: "Número entero" },
  { valor: "decimal", etiqueta: "Número decimal" },
  { valor: "email", etiqueta: "Email" },
  { valor: "regex", etiqueta: "Expresión regular" },
];
