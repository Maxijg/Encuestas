import OpcionesLista from "./opciones_lista";

/** Semi-cerrada: una sola opción; alguna (p.ej. "Otro") pide "¿Cuál?". */
function PreguntaSemiCerrada({ pregunta, valor, onCambio }) {
  return <OpcionesLista pregunta={pregunta} valor={valor} onCambio={onCambio} multiple={false} />;
}

export default PreguntaSemiCerrada;
