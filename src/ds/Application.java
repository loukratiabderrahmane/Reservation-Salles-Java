package ds;

import java.nio.file.Files;
import java.nio.file.Path;

public final class Application {
    static Path dossierProjet() {
        try {
            Path code = Path.of(Application.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            if (Files.isRegularFile(code)) return code.getParent();
            return Path.of("").toAbsolutePath();
        } catch (java.net.URISyntaxException e) {
            throw new IllegalStateException("Chemin du projet illisible.", e);
        }
    }

    public static void main(String[] args) throws Exception {
        String mode = args.length == 0 ? "client" : args[0];
        switch (mode) {
            case "init" -> DatabaseConnection.main(args);
            case "serveur" -> ReservationServer.main(args);
            case "client" -> InterfaceSwing.main(args);
            default -> throw new IllegalArgumentException("Usage : java -jar ReservationSalles.jar [init|serveur|client]");
        }
    }
}
