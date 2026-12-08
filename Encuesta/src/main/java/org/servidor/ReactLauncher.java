package org.servidor;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;

public class ReactLauncher {

    private final String frontendDir;

    public ReactLauncher(String frontendDir) {
        this.frontendDir = frontendDir;
    }

    public Process start() throws IOException {
        File dir = new File(frontendDir);
        if (!dir.exists()) {
            throw new IOException("No existe la carpeta del frontend: " + dir.getAbsolutePath());
        }

        String carpetaNode = encontrarCarpetaNode();

        ProcessBuilder pb = new ProcessBuilder(carpetaNode + "/npm", "run", "dev");
        pb.directory(dir);
        // npm llama internamente a node, así que su carpeta tiene que estar en el PATH
        pb.environment().put("PATH", carpetaNode + ":" + System.getenv("PATH"));
        pb.inheritIO();

        return pb.start();
    }

    /**
     * Prioridad:
     * 1. Variable de entorno NODE_BIN (ej: /home/user/.nvm/versions/node/v20.11.0/bin)
     * 2. Preguntarle a un shell de login interactivo (carga .bashrc, donde nvm se inicializa)
     */
    private String encontrarCarpetaNode() throws IOException {
        String manual = System.getenv("NODE_BIN");
        if (manual != null && !manual.isBlank()) {
            return manual;
        }

        ProcessBuilder pb = new ProcessBuilder("bash", "-lic", "dirname \"$(command -v npm)\"");
        pb.redirectErrorStream(false);
        Process p = pb.start();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String linea;
            String ultima = null;
            while ((linea = reader.readLine()) != null) {
                if (!linea.isBlank()) ultima = linea.trim();
            }
            if (ultima == null || ultima.equals(".")) {
                throw new IOException("No se encontró npm. Definí la variable NODE_BIN con la carpeta de npm.");
            }
            return ultima;
        }
    }
}
