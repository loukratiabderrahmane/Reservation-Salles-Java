package ds;

import ds.Response.Reservation;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.OffsetDateTime;
import java.util.*;

public final class Fichiers {
    public static synchronized void journal(Path fichier, String utilisateur, String operation, String resultat) throws IOException {
        String ligne=String.join(" | ",OffsetDateTime.now().toString(),utilisateur,operation,resultat);
        Files.writeString(fichier,ligne.replaceAll("[\\r\\n]"," ") + System.lineSeparator(),
                StandardCharsets.UTF_8,StandardOpenOption.CREATE,StandardOpenOption.APPEND);
    }
    private static String cellule(Object valeur) {
        String s=valeur.toString();
        if (s.matches("(?s)^[=+@\\-\\t\\r].*")) s="'"+s;
        return "\"" + s.replace("\"","\"\"") + "\"";
    }
    public static void exporter(Path fichier, List<Reservation> lignes) throws IOException {
        try (var out=Files.newBufferedWriter(fichier,StandardCharsets.UTF_8)) {
            out.write("\uFEFFid;utilisateur;salle;date;heureDebut;heureFin;motif;statut\r\n");
            for (Reservation r:lignes) {
                var ligne=new StringJoiner(";");
                for (Object valeur:r.ligne()) ligne.add(cellule(valeur));
                out.write(ligne+"\r\n");
            }
        }
    }
    public static void sauvegarder(Path fichier, List<Reservation> lignes) throws IOException {
        try (var out=new ObjectOutputStream(Files.newOutputStream(fichier))) { out.writeObject(new ArrayList<>(lignes)); }
    }
    public static ArrayList<Reservation> relire(Path fichier) throws IOException, ClassNotFoundException {
        try (var in=new ObjectInputStream(Files.newInputStream(fichier))) {
            in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                    "maxdepth=12;maxarray=100000;maxbytes=67108864;ds.Response$Reservation;java.util.ArrayList;java.lang.Object;java.lang.String;!*"));
            if (!(in.readObject() instanceof ArrayList<?> liste)) throw new IOException("Format de sauvegarde incorrect.");
            var lignes=new ArrayList<Reservation>();
            for (Object o:liste) {
                if (!(o instanceof Reservation r)) throw new IOException("Réservation illisible.");
                lignes.add(r);
            }
            return lignes;
        }
    }
}
