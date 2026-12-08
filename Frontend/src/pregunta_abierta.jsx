import { useEffect, useState } from "react";
import "./pregunta.css"
function PreguntaAbierta({ pregunta , onResponder}) {
    const [respuesta , setRespuesta] = useState(null)
    return (
        <div>
            
            <div>
                <textarea className="texto-respuesta"
                placeholder="Escribí tu respuesta..." 
                onChange={(e) => setRespuesta(e.target.value)}
                />
            </div>           
            <button className="btn-siguiente"
                onClick={() => onResponder(respuesta)}
            >
                Siguiente
            </button>
        </div>
    );
}

export default PreguntaAbierta;