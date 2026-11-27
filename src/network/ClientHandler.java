package network;

import model.Utilisateur;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ReservationServer server;
    private String utilisateurConnecte = "Anonyme";

    public ClientHandler(Socket socket, ReservationServer server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        String clientInfo = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
        try (Socket s = socket;
             ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(s.getInputStream())) {

            out.flush();

            while (true) {
                Object obj = in.readObject();
                if (!(obj instanceof Request)) {
                    out.writeObject(new Response(false, "Requête invalide.", null));
                    out.flush();
                    out.reset();
                    continue;
                }

                Request request = (Request) obj;
                Response response = server.traiterRequete(request, utilisateurConnecte);
                if (Request.LOGIN.equals(request.getAction()) && response.isSuccess()
                        && response.getData() instanceof Utilisateur) {
                    utilisateurConnecte = ((Utilisateur) response.getData()).getEmail();
                }

                out.writeObject(response);
                out.flush();
                out.reset();
            }
        } catch (EOFException e) {
            System.out.println("Client déconnecté : " + clientInfo);
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Erreur communication client (" + clientInfo + ") : " + e.getMessage());
        } finally {
            server.retirerClient(socket);
        }
    }
}
