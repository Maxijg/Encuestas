import { useEffect, useState } from "react";
import "./pregunta.css"

function PreguntaCerrada({ pregunta , onResponder}) {
    const [respuesta , setRespuesta] = useState(null)
    
    return (
        <div>
            <ul className="opciones">
                {pregunta.respuestasCerradas.map((opcion) => (
                <li key={opcion} className="opcion" onClick={() => setRespuesta(opcion)}>
                    <div className={`bullet ${respuesta === opcion ? "seleccionado" : ""}`} />
                     <span>{opcion}</span>
                </li>
                 ))}
            </ul>
            
            <button className="btn-siguiente"
                onClick={() => onResponder(respuesta)}
            >
                Siguiente
            </button>
        
        </div>
    );
}

export default PreguntaCerrada;