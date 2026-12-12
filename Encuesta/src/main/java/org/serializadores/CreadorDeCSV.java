package org.serializadores;

import org.jetbrains.annotations.NotNull;
import org.modelo.Encuesta;


import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

public class CreadorDeCSV {

    static public void crearPara(Encuesta unaEncuesta, String pathDeGuardado) {

        ArrayList<String[]> preguntasYRespuestas = unaEncuesta.paresEnunciadoRespuesta();

        String cabezasDeColumnas = armarCabezasDeColumnaConLasPreguntas(preguntasYRespuestas);

        String filas = filasDelArchivoConLasRespuestas(preguntasYRespuestas);

        String archivoCSV = cabezasDeColumnas + "\n" + filas;

        try {
            Files.writeString(Path.of(pathDeGuardado),archivoCSV);
        } catch (java.io.IOException e){
            throw new RuntimeException("fallo al crear el archivo");
        }

    }

    private static String armarCabezasDeColumnaConLasPreguntas(ArrayList<String[]> preguntasYRespuestas) {
        StringBuilder cabezasColumnas = new StringBuilder();
        for (String[] par : preguntasYRespuestas){
            cabezasColumnas.append(par[0]).append(",");
        }
        return cabezasColumnas.toString();
    }

    @NotNull
    private static String filasDelArchivoConLasRespuestas(ArrayList<String[]> preguntasYRespuestas) {
        StringBuilder filas = new StringBuilder();

        for (String[] par : preguntasYRespuestas){
            filas.append(par[1]).append(",");
        }
        return filas.toString();
    }
}
