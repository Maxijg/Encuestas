import "./pregunta.css";
import { eligioOpcionQueAbreTexto } from "./validacion";

/**
 * Lista de opciones compartida por los 4 tipos de pregunta con opciones.
 * - multiple=false: radio (elegir una reemplaza la anterior).
 * - multiple=true: checkbox (se agregan/quitan).
 * Si se elige una opción con abreTexto, aparece el campo "¿Cuál?".
 * valor = { opciones: number[] (códigos), texto: string }.
 */
function OpcionesLista({ pregunta, valor, onCambio, multiple }) {
  const elegidas = valor?.opciones || [];
  const texto = valor?.texto || "";

  const alternar = (codigo) => {
    let nuevas;
    if (multiple) {
      nuevas = elegidas.includes(codigo) ? elegidas.filter((c) => c !== codigo) : [...elegidas, codigo];
    } else {
      nuevas = [codigo];
    }
    // Si ya no hay opción que abra texto, se descarta el "¿Cuál?".
    const sigueAbierto = eligioOpcionQueAbreTexto(pregunta, nuevas);
    onCambio({ opciones: nuevas, texto: sigueAbierto ? texto : "" });
  };

  return (
    <div>
      <ul className="opciones" role={multiple ? "group" : "radiogroup"}>
        {pregunta.opciones.map((opcion) => {
          const elegida = elegidas.includes(opcion.codigo);
          return (
            <li key={opcion.codigo}>
              <button
                type="button"
                className={`opcion ${elegida ? "elegida" : ""}`}
                role={multiple ? "checkbox" : "radio"}
                aria-checked={elegida}
                onClick={() => alternar(opcion.codigo)}
              >
                <span className={`bullet ${multiple ? "cuadrado" : ""} ${elegida ? "seleccionado" : ""}`} />
                <span>{opcion.texto}</span>
              </button>
            </li>
          );
        })}
      </ul>
      {eligioOpcionQueAbreTexto(pregunta, elegidas) && (
        <input
          className="texto-respuesta una-linea cual"
          value={texto}
          autoFocus
          placeholder="¿Cuál?"
          maxLength={pregunta.reglas?.maxLargoOtro || 200}
          onChange={(e) => onCambio({ opciones: elegidas, texto: e.target.value })}
        />
      )}
    </div>
  );
}

export default OpcionesLista;
