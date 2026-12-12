import OpcionesLista from "./opciones_lista";

/** Múltiple: varias opciones (checkboxes). */
function PreguntaMultiple({ pregunta, valor, onCambio }) {
  return <OpcionesLista pregunta={pregunta} valor={valor} onCambio={onCambio} multiple={true} />;
}

export default PreguntaMultiple;
