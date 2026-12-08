package org.serializadores;

import org.jetbrains.annotations.NotNull;
import org.modelo.Encuesta;


import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

public class CreadorDeCSV {

    static public void crearPara(Encuesta unaEncuesta, String pathDeGuardado) {
        String cabezasDeColumnas = "Pregunta,Respuesta";

        ArrayList<String[]> preguntasYRespuestas = unaEncuesta.paresEnunciadoRespuesta();

        String filas = filasDelArchivoParaLasPreguntas(preguntasYRespuestas);

        String archivoCSV = cabezasDeColumnas + "\n" + filas;

        try {
            Files.writeString(Path.of(pathDeGuardado),archivoCSV);
        } catch (java.io.IOException e){
            throw new RuntimeException("fallo al crear el archivo");
        }

    }

    @NotNull
    private static String filasDelArchivoParaLasPreguntas(ArrayList<String[]> preguntasYRespuestas) {
        String filas = "";

        for (String[] par : preguntasYRespuestas){
            filas = filas + par[0] + "," +  par[1] + "\n";
        }
        return filas;
    }
}
