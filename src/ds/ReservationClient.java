package ds;

import java.io.*;
import java.net.*;

public final class ReservationClient implements AutoCloseable {
    private final Socket socket=new Socket();
    private final ObjectOutputStream out;
    private final ObjectInputStream in;
    public ReservationClient(String hote, int port) throws IOException {
        try {
            socket.connect(new InetSocketAddress(hote,port),4000);
            socket.setSoTimeout(10000);
            out=new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in=new ObjectInputStream(socket.getInputStream());
            in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                    "maxdepth=12;maxarray=100000;ds.Response;ds.Response$*;java.util.ArrayList;java.lang.Object;java.lang.String;!*"));
        } catch (IOException e) { socket.close(); throw e; }
    }
    public synchronized Response envoyer(Request.Action action, String... arguments) throws IOException {
        try {
            out.reset(); out.writeObject(new Request(action,arguments)); out.flush();
            if (in.readObject() instanceof Response r) return r;
            throw new IOException("Réponse illisible.");
        } catch (ClassNotFoundException | IOException e) {
            socket.close();
            throw new IOException("Connexion au serveur perdue. Reconnectez-vous et vérifiez la liste avant de réessayer.",e);
        }
    }
    public boolean ferme() { return socket.isClosed(); }
    @Override public void close() throws IOException { socket.close(); }
}
