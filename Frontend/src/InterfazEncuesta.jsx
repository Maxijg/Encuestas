import { useEffect, useState } from "react";
import PreguntaCerrada from "./pregunta_cerrada";
import PreguntaAbierta from "./pregunta_abierta";
import PreguntaSemiCerrada from "./pregunta_semi_cerrada";
import PreguntaMultiple from "./pregunta_multiple";

import FinEncuesta     from "./fin_encuesta";
import "./estiloEncuesta.css"

const API = import.meta.env.VITE_API_URL || "http://localhost:8080";

function App() {
 const [preguntas, setPreguntas] = useState(null);
 const [preguntaActualId, setIDPreguntaActual] = useState(0);
 const [respuestas, setRespuestas] = useState([]);
 
 const handleResponder = (unaRespuesta) => {
    const respuestasActualizadas = [...respuestas,{respuesta : unaRespuesta}];
    setRespuestas(respuestasActualizadas);
    setIDPreguntaActual(preguntaActualId + 1);
    if (preguntaActualId + 1 === preguntas.length) { 
        console.log("respuestas: " , respuestasActualizadas , "id: ", preguntaActualId)
        fetch("${API}/api/responder", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(respuestasActualizadas)
        });
    } 

};

 //Fechear la encuesta
    useEffect(() => {
    fetch("${API}/api/preguntas")
        .then(res => res.json())
        .then(data => {
            console.log("Datos recibidos:", data);
            setPreguntas(data);
        })
        .catch(err => console.error("Error:", err));
    }, []);
    
    if (!preguntas) return <h1>Cargando...</h1>;
    // seteamos pregunta actual
    const pregunta  =  preguntas[preguntaActualId];
    console.log(pregunta);
    if (preguntaActualId  === preguntas.length)
        return <h1>
                <FinEncuesta />
               </h1>
    return (
        
        <div className="encuesta">
            <div className="recuadro">
                <h2 className="titulo-pregunta">{pregunta.enunciadoDeUnaPregunta}</h2>
                    {pregunta.tipoDePregunta === "Cerrada"? (
                     <PreguntaCerrada pregunta={pregunta} onResponder={handleResponder} />
                    ):pregunta.tipoDePregunta === "Abierta" ? (
                    <PreguntaAbierta pregunta={pregunta} onResponder={handleResponder}/>
                    ):pregunta.tipoDePregunta === "Semi-Cerrada" ? (
                    <PreguntaSemiCerrada pregunta={pregunta} onResponder={handleResponder}/>        
                    ):pregunta.tipoDePregunta === "Multiple" && (
                    <PreguntaMultiple pregunta={pregunta} onResponder={handleResponder}/>   
                    )}
            </div>
        </div>

           
    )

    
}


export default App;