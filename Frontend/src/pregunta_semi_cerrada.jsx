import { useEffect, useState } from "react";
import "./pregunta.css"

function PreguntaSemiCerrada({ pregunta , onResponder}) {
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
            
            <textarea className="texto-respuesta"
                placeholder="Escribí tu respuesta..." 
                onChange={(e) => setRespuesta(e.target.value)}
            />
            
            <button className="btn-siguiente"
                onClick={() => onResponder(respuesta)}
            >
                Siguiente
            </button>
        
        </div>
    );
}

export default PreguntaSemiCerrada;