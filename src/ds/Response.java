package ds;

import java.io.Serializable;
import java.util.ArrayList;

public record Response(boolean succes, String message, Utilisateur utilisateur,
                       ArrayList<Salle> salles, ArrayList<Reservation> reservations) implements Serializable {
    public record Utilisateur(int id, String nom, String role) implements Serializable {
        public boolean admin() { return "ADMIN".equals(role); }
    }
    public record Salle(int id, String nom, String type, int capacite, boolean disponible) implements Serializable {
        @Override public String toString() { return nom; }
    }
    public record Reservation(int id, int idUtilisateur, String utilisateur, int idSalle, String salle,
                              String date, String debut, String fin, String motif, String statut) implements Serializable {
        public Object[] ligne() {
            return new Object[]{id, utilisateur, salle, date, debut, fin, motif, statut};
        }
    }
    public static Response ok(String message) { return new Response(true,message,null,null,null); }
    public static Response erreur(String message) { return new Response(false,message,null,null,null); }
}
