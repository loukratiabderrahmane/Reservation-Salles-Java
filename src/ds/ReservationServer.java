package ds;

import java.io.IOException;
import java.net.*;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class ReservationServer implements AutoCloseable {
    private final ServerSocket serveur;
    private final ReservationDAO dao;
    private final Path journal;
    private final Set<Socket> clients=ConcurrentHashMap.newKeySet();
    public ReservationServer(int port, DatabaseConnection db, Path journal) throws IOException {
        serveur=new ServerSocket(port);
        dao=new ReservationDAO(db);
        this.journal=journal;
    }
    public int port() { return serveur.getLocalPort(); }
    public void servir() throws IOException {
        while (!serveur.isClosed()) {
            try {
                Socket client=serveur.accept();
                clients.add(client);
                if (serveur.isClosed()) { clients.remove(client); client.close(); break; }
                var handler=new ClientHandler(client,dao,journal);
                new Thread(()->{
                    try { handler.run(); } finally { clients.remove(client); }
                },"client-"+client.getPort()).start();
            } catch (SocketException e) { if (!serveur.isClosed()) throw e; }
        }
    }
    @Override public void close() throws IOException {
        serveur.close();
        for (Socket client:clients) client.close();
    }
    public static void main(String[] args) throws Exception {
        var db=DatabaseConnection.principale();
        try (var c=db.ouvrir()) { c.createStatement().executeQuery("SELECT id FROM Reservation LIMIT 0").close(); }
        try (var serveur=new ReservationServer(5000,db,Path.of("logs.txt"))) {
            System.out.println("Serveur de réservation prêt sur le port 5000. Ctrl+C pour arrêter.");
            serveur.servir();
        }
    }
}
