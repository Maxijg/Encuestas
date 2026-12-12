import "./pregunta.css";
import { modoDeInput, tipoDeInput } from "./validacion";

/**
 * Pregunta abierta. Si tiene formato numérico o email se usa un input de una línea
 * (con el teclado adecuado en el celular); si es texto libre, un textarea.
 * Props: pregunta, valor {texto}, onCambio(valor), onEnter().
 */
function PreguntaAbierta({ pregunta, valor, onCambio, onEnter }) {
  const reglas = pregunta.reglas || {};
  const unaLinea = reglas.formato && reglas.formato !== "texto";
  const texto = valor?.texto || "";

  if (unaLinea) {
    return (
      <input
        className="texto-respuesta una-linea"
        type={tipoDeInput(reglas)}
        inputMode={modoDeInput(reglas)}
        value={texto}
        autoFocus
        placeholder="Escribí tu respuesta..."
        onChange={(e) => onCambio({ opciones: [], texto: e.target.value })}
        onKeyDown={(e) => e.key === "Enter" && onEnter?.()}
      />
    );
  }
  return (
    <textarea
      className="texto-respuesta"
      value={texto}
      autoFocus
      placeholder="Escribí tu respuesta..."
      maxLength={reglas.maxLargo || 2000}
      onChange={(e) => onCambio({ opciones: [], texto: e.target.value })}
    />
  );
}

export default PreguntaAbierta;
