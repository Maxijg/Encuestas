package org.servidor;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;

/**
 * Solo para desarrollo local (ENV=dev): levanta `npm run dev` del front al hacer `./gradlew run`.
 * Main nunca lo usa en preview/prod. Se puede apagar con LAUNCH_FRONTEND=false.
 * Funciona en Windows (npm.cmd, separador ';') y en Linux/macOS.
 */
public class ReactLauncher {

    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase().contains("win");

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
        String npm = WINDOWS ? "npm.cmd" : "npm";
        String ejecutable = carpetaNode == null ? npm : carpetaNode + File.separator + npm;

        ProcessBuilder pb = new ProcessBuilder(ejecutable, "run", "dev");
        pb.directory(dir);
        if (carpetaNode != null) {
            // npm llama internamente a node, así que su carpeta tiene que estar en el PATH
            pb.environment().put("PATH", carpetaNode + File.pathSeparator + System.getenv("PATH"));
        }
        pb.inheritIO();
        return pb.start();
    }

    /**
     * Prioridad:
     * 1. Variable de entorno NODE_BIN (ej: /home/user/.nvm/versions/node/v20.11.0/bin)
     * 2. En Windows: null → se usa npm.cmd del PATH.
     * 3. En Linux/macOS: preguntarle a un shell de login (carga .bashrc, donde se inicializa nvm).
     */
    private String encontrarCarpetaNode() throws IOException {
        String manual = System.getenv("NODE_BIN");
        if (manual != null && !manual.isBlank()) {
            return manual;
        }
        if (WINDOWS) {
            return null;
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
