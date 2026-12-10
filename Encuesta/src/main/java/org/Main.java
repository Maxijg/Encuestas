package org;

import io.javalin.Javalin;
import org.modelo.*;
import org.servidor.EncuestaServer;
import org.servidor.ReactLauncher;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.Map;


public class Main {

    private static final int FRONTEND_PORT = 5173;
    private static final String FRONTEND_DIR = "../Frontend"; // relative to backend/

    public static void main(String[] args) throws IOException, InterruptedException {

        int puerto = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        boolean produccion = "prod".equals(System.getenv("ENV"));



        // 1. Contruir encuesta
        Encuesta encuesta_1 = new Encuesta(new Pregunta[]{
                new PreguntaRespuestasCerradas("¿Cúal es su sexo (como figura en el DNI)?", new String[]{"M","F","X"}),
                new Pregunta("¿Cuál es su edad (en años cumplidos)?"),

        });

        // 2. Start the Javalin backend
        EncuestaServer server = new EncuestaServer(encuesta_1);
        Javalin app_encuesta = server.create();
        server.start(app_encuesta,puerto);

        // 3. Launch React frontend via ProcessBuilder
        if(produccion) {
            System.out.println("\n⚛  Starting React frontend...");
            ReactLauncher reactLauncher = new ReactLauncher(FRONTEND_DIR);
            Process procesoReact = reactLauncher.start();

            // 4. Print the local link
            Thread.sleep(2000); // give React a moment to boot
            System.out.println("\n🌐 Encuesta lista!");
            System.out.println("👉  Open: http://localhost:" + FRONTEND_PORT);

            Runtime.getRuntime().addShutdownHook(new Thread(procesoReact::destroy));
        }
        // Keep the JVM alive
        Runtime.getRuntime().addShutdownHook(new Thread(() ->
                System.out.println("\n👋 Shutting down...")
        ));



    }

}

