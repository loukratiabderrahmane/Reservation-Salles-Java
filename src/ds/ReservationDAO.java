package ds;

import ds.Response.*;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.sql.*;
import java.time.*;
import java.util.*;

public final class ReservationDAO {
    private final DatabaseConnection db;
    public ReservationDAO(DatabaseConnection db) { this.db = db; }

    private static PreparedStatement preparer(Connection c, String sql, Object... valeurs) throws SQLException {
        PreparedStatement p = c.prepareStatement(sql);
        for (int i=0; i<valeurs.length; i++) p.setObject(i+1, valeurs[i]);
        return p;
    }
    public Utilisateur authentifier(String email, String mdp) throws Exception {
        try (Connection c=db.ouvrir(); PreparedStatement p=preparer(c,
                "SELECT id,nom,role,motDePasse FROM Utilisateur WHERE email=?",email.trim());
             ResultSet r=p.executeQuery()) {
            if (r.next()) {
                String[] parts=r.getString("motDePasse").split("[$]");
                var hex=HexFormat.of();
                var spec=new PBEKeySpec(mdp.toCharArray(),hex.parseHex(parts[0]),120000,256);
                byte[] empreinte=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
                spec.clearPassword();
                if (MessageDigest.isEqual(empreinte,hex.parseHex(parts[1])))
                    return new Utilisateur(r.getInt("id"),r.getString("nom"),r.getString("role"));
            }
            throw new IllegalArgumentException("Email ou mot de passe incorrect.");
        }
    }
    public ArrayList<Salle> salles() throws SQLException {
        var resultat=new ArrayList<Salle>();
        try (Connection c=db.ouvrir(); PreparedStatement p=preparer(c,"SELECT * FROM Salle ORDER BY nom");
             ResultSet r=p.executeQuery()) {
            while (r.next()) resultat.add(new Salle(r.getInt("id"),r.getString("nom"),r.getString("type"),
                    r.getInt("capacite"),r.getBoolean("disponible")));
        }
        return resultat;
    }
    public ArrayList<Reservation> reservations(Utilisateur u) throws SQLException {
        String sql="""
                SELECT r.*, u.nom AS utilisateur, s.nom AS salle FROM Reservation r
                JOIN Utilisateur u ON u.id=r.idUtilisateur JOIN Salle s ON s.id=r.idSalle
                WHERE (? OR r.idUtilisateur=?) ORDER BY r.date,r.heureDebut,r.id
                """;
        var resultat=new ArrayList<Reservation>();
        try (Connection c=db.ouvrir(); PreparedStatement p=preparer(c,sql,u.admin(),u.id()); ResultSet r=p.executeQuery()) {
            while (r.next()) resultat.add(new Reservation(r.getInt("id"),r.getInt("idUtilisateur"),r.getString("utilisateur"),
                    r.getInt("idSalle"),r.getString("salle"),r.getString("date"),r.getString("heureDebut").substring(0,5),
                    r.getString("heureFin").substring(0,5),r.getString("motif"),r.getString("statut")));
        }
        return resultat;
    }

    private static String texte(String valeur, int max) {
        valeur=valeur.strip();
        if (valeur.isEmpty() || valeur.length()>max)
            throw new IllegalArgumentException("Champ obligatoire, limité à " + max + " caractères.");
        return valeur;
    }
    private static LocalTime heure(String s) {
        if (!s.matches("[0-9]{2}:[0-9]{2}")) throw new IllegalArgumentException("Heure attendue au format HH:mm.");
        return LocalTime.parse(s);
    }

    // id=0 pour une création. Le verrou appartient à la transaction JDBC.
    public void enregistrer(Utilisateur u, int id, int salle, String jour, String h1, String h2, String raison) throws SQLException {
        LocalDate date=LocalDate.parse(jour);
        LocalTime debut=heure(h1), fin=heure(h2);
        String motif=texte(raison,240);
        if (!debut.isBefore(fin)) throw new IllegalArgumentException("La fin doit suivre le début.");
        try (Connection c=db.ouvrir()) {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try {
                try (PreparedStatement p=preparer(c,"SELECT disponible FROM Salle WHERE id=? FOR UPDATE",salle);
                     ResultSet r=p.executeQuery()) {
                    if (!r.next() || !r.getBoolean(1)) throw new IllegalArgumentException("Salle indisponible.");
                }
                if (id!=0) {
                    try (PreparedStatement p=preparer(c,"SELECT statut FROM Reservation WHERE id=? AND (? OR idUtilisateur=?) FOR UPDATE",id,u.admin(),u.id());
                         ResultSet r=p.executeQuery()) {
                        if (!r.next() || !"CONFIRMEE".equals(r.getString(1)))
                            throw new IllegalArgumentException("Réservation absente, annulée ou inaccessible.");
                    }
                }
                try (PreparedStatement p=preparer(c,"""
                        SELECT id FROM Reservation WHERE idSalle=? AND date=? AND statut='CONFIRMEE'
                        AND heureDebut < ? AND heureFin > ? AND id<>? LIMIT 1
                        """,salle,date,fin,debut,id); ResultSet r=p.executeQuery()) {
                    if (r.next()) throw new IllegalArgumentException("Salle indisponible sur ce créneau.");
                }
                if (id==0) {
                    try (PreparedStatement p=preparer(c,"INSERT INTO Reservation(idUtilisateur,idSalle,date,heureDebut,heureFin,motif) VALUES(?,?,?,?,?,?)",
                            u.id(),salle,date,debut,fin,motif)) { p.executeUpdate(); }
                } else {
                    try (PreparedStatement p=preparer(c,"UPDATE Reservation SET idSalle=?,date=?,heureDebut=?,heureFin=?,motif=? WHERE id=?",
                            salle,date,debut,fin,motif,id)) { p.executeUpdate(); }
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
    public void retirer(Utilisateur u, int id, boolean supprimer) throws SQLException {
        String sql=supprimer ? "DELETE FROM Reservation WHERE id=?" :
                "UPDATE Reservation SET statut='ANNULEE' WHERE id=? AND statut='CONFIRMEE'";
        try (Connection c=db.ouvrir(); PreparedStatement p=preparer(c,sql+" AND (? OR idUtilisateur=?)",id,u.admin(),u.id())) {
            if (p.executeUpdate()==0) throw new IllegalArgumentException("Réservation absente, déjà annulée ou inaccessible.");
        }
    }
    public void enregistrerSalle(int id, String nom, String type, int capacite, boolean disponible) throws SQLException {
        if (capacite<=0) throw new IllegalArgumentException("La capacité doit être positive.");
        nom=texte(nom,100); type=texte(type,80);
        try (Connection c=db.ouvrir(); PreparedStatement p=id==0 ?
                preparer(c,"INSERT INTO Salle(nom,type,capacite,disponible) VALUES(?,?,?,?)",nom,type,capacite,disponible) :
                preparer(c,"UPDATE Salle SET nom=?,type=?,capacite=?,disponible=? WHERE id=?",nom,type,capacite,disponible,id)) {
            if (p.executeUpdate()==0) throw new IllegalArgumentException("Salle introuvable.");
        }
    }
    public void supprimerSalle(int id) throws SQLException {
        try (Connection c=db.ouvrir(); PreparedStatement p=preparer(c,"DELETE FROM Salle WHERE id=?",id)) {
            if (p.executeUpdate()==0) throw new IllegalArgumentException("Salle introuvable.");
        }
    }
}
