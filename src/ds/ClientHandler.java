package ds;

import java.io.*;
import java.net.Socket;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.format.DateTimeParseException;
import ds.Response.Utilisateur;

public final class ClientHandler implements Runnable {
    private final Socket socket;
    private final ReservationDAO dao;
    private final Path log;
    private Utilisateur session;

    public ClientHandler(Socket socket, ReservationDAO dao, Path log) {
        this.socket=socket; this.dao=dao; this.log=log;
    }
    @Override public void run() {
        try (socket; var out=new ObjectOutputStream(socket.getOutputStream())) {
            out.flush();
            try (var in=new ObjectInputStream(socket.getInputStream())) {
                in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                        "maxdepth=8;maxarray=16;ds.Request;ds.Request$Action;java.lang.Enum;java.lang.String;!*"));
                while (in.readObject() instanceof Request req) {
                    Response rep;
                    try {
                        rep=traiter(req);
                    } catch (DateTimeParseException e) { rep=Response.erreur("Date ou heure invalide (AAAA-MM-JJ, HH:mm).");
                    } catch (NumberFormatException e) { rep=Response.erreur("Nombre entier attendu.");
                    } catch (IllegalArgumentException e) { rep=Response.erreur(e.getMessage());
                    } catch (SQLException e) {
                        String message=switch (e.getErrorCode()) {
                            case 1062 -> "Ce nom existe déjà.";
                            case 1451 -> "Cette salle est liée à des réservations. Désactivez-la pour conserver leur historique.";
                            default -> "Opération en base impossible.";
                        };
                        System.err.println("JDBC : "+e.getMessage());
                        rep=Response.erreur(message);
                    } catch (Exception e) { rep=Response.erreur("Requête invalide ou erreur du serveur."); }
                    String acteur=session!=null ? session.nom()+" #"+session.id() : "anonyme";
                    if (req.action()==Request.Action.LOGIN && req.arguments()!=null && req.arguments().length>0)
                        acteur=String.valueOf(req.arguments()[0]);
                    try { Fichiers.journal(log,acteur,String.valueOf(req.action()),(rep.succes()?"OK - ":"REFUS - ")+rep.message()); }
                    catch (IOException e) { System.err.println("Journal inaccessible : "+e.getMessage()); }
                    out.reset(); out.writeObject(rep); out.flush();
                }
            }
        } catch (EOFException | java.net.SocketException fin) {
            // La fermeture d'un client termine uniquement son thread.
        } catch (IOException | ClassNotFoundException e) { System.err.println("Session interrompue : "+e.getMessage()); }
    }
    private static int id(String s) {
        int n=Integer.parseInt(s);
        if (n<1) throw new IllegalArgumentException("Identifiant invalide.");
        return n;
    }
    private Response traiter(Request req) throws Exception {
        String[] a=req.arguments();
        if (req.action()==Request.Action.LOGIN) {
            session=null;
            session=dao.authentifier(a[0],a[1]);
            return new Response(true,"Connexion réussie.",session,null,null);
        }
        if (session==null) throw new IllegalArgumentException("Authentification nécessaire.");
        switch (req.action()) {
            case SALLES -> { return new Response(true,"Salles consultées.",null,dao.salles(),null); }
            case RESERVATIONS -> { return new Response(true,"Réservations consultées.",null,null,dao.reservations(session)); }
            case AJOUTER -> dao.enregistrer(session,0,id(a[0]),a[1],a[2],a[3],a[4]);
            case MODIFIER -> dao.enregistrer(session,id(a[0]),id(a[1]),a[2],a[3],a[4],a[5]);
            case ANNULER, SUPPRIMER -> dao.retirer(session,id(a[0]),req.action()==Request.Action.SUPPRIMER);
            case AJOUTER_SALLE, MODIFIER_SALLE, SUPPRIMER_SALLE -> {
                if (!session.admin()) throw new IllegalArgumentException("Droits administrateur requis.");
                if (req.action()==Request.Action.SUPPRIMER_SALLE) dao.supprimerSalle(id(a[0]));
                else {
                    int k=req.action()==Request.Action.AJOUTER_SALLE ? 0 : 1;
                    dao.enregistrerSalle(k==0?0:id(a[0]),a[k],a[k+1],Integer.parseInt(a[k+2]),Boolean.parseBoolean(a[k+3]));
                }
            }
            default -> throw new IllegalArgumentException("Opération inconnue.");
        }
        return Response.ok("Opération effectuée.");
    }
}
