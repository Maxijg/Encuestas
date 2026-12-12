import OpcionesLista from "./opciones_lista";

/** Semi-múltiple: varias opciones; alguna (p.ej. "Otra") pide "¿Cuál?". */
function PreguntaSemiMultiple({ pregunta, valor, onCambio }) {
  return <OpcionesLista pregunta={pregunta} valor={valor} onCambio={onCambio} multiple={true} />;
}

export default PreguntaSemiMultiple;
