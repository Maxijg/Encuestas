import OpcionesLista from "./opciones_lista";

/** Cerrada: se elige una sola opción. */
function PreguntaCerrada({ pregunta, valor, onCambio }) {
  return <OpcionesLista pregunta={pregunta} valor={valor} onCambio={onCambio} multiple={false} />;
}

export default PreguntaCerrada;
