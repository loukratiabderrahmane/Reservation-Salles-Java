package ds;

import java.nio.file.*;
import java.sql.*;
import java.io.IOException;
import java.util.Properties;

public final class DatabaseConnection {
    private final String base;
    private final Properties configuration;

    private DatabaseConnection(Properties configuration) {
        this.configuration = configuration;
        String base = parametre("db.name");
        if (!base.matches("[A-Za-z0-9_]+")) throw new IllegalArgumentException("Nom de base invalide.");
        this.base = base;
    }
    public static DatabaseConnection principale() throws IOException {
        Properties configuration = new Properties();
        Path fichier = Application.dossierProjet().resolve("database.properties");
        try (var lecteur = Files.newBufferedReader(fichier)) {
            configuration.load(lecteur);
        }
        return new DatabaseConnection(configuration);
    }

    private String parametre(String cle) {
        String valeur = configuration.getProperty(cle);
        if (valeur == null) throw new IllegalArgumentException("Paramètre absent de database.properties : " + cle);
        return valeur;
    }

    private Connection connecter(String schema) throws SQLException {
        String serveur = System.getenv().getOrDefault("DS_DB_HOST", parametre("db.host"));
        String port = System.getenv().getOrDefault("DS_DB_PORT", parametre("db.port"));
        return DriverManager.getConnection("jdbc:mariadb://" + serveur + ":" + port + "/" + schema,
                System.getenv().getOrDefault("DS_DB_USER", parametre("db.user")),
                System.getenv().getOrDefault("DS_DB_PASSWORD", parametre("db.password")));
    }
    public Connection ouvrir() throws SQLException { return connecter(base); }

    public void initialiser() throws Exception {
        String script = Files.readString(Application.dossierProjet().resolve("sql/initialiser.sql")).replace("ReservationDB", base);
        try (Connection c = connecter(""); Statement s = c.createStatement()) {
            for (String instruction : script.split(";")) {
                if (!instruction.isBlank()) s.execute(instruction);
            }
        }
    }
    public static void main(String[] args) throws Exception {
        var db = principale();
        db.initialiser();
        System.out.println("Base prête : " + db.base);
    }
}
